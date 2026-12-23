package com.piboh.why1time.helper;

import android.media.AudioFormat;
import android.media.AudioRecord;
import android.media.MediaCodec;
import android.media.MediaCodecInfo;
import android.media.MediaFormat;
import android.os.SystemClock;

import java.nio.ByteBuffer;

/** AudioRecord + AAC-LC encoder. Non-blocking pump; the caller owns the MediaMuxer. */
final class AacEncoder {
    interface Sink {
        void onFormat(MediaFormat format);

        void onSample(ByteBuffer data, MediaCodec.BufferInfo info);
    }

    private final int sampleRate;
    private final int channels;
    private final AudioRecord record;
    private final MediaCodec codec;
    private final byte[] pcm = new byte[8192];
    // Surface input timestamps are based on the monotonic clock; start audio
    // near the same clock so the two muxer tracks stay aligned.
    private final long basePtsUs = SystemClock.uptimeMillis() * 1000L;
    private long bytesFed;
    private boolean inputEosRequested;
    private boolean inputEosQueued;
    private boolean outputEos;

    AacEncoder(int source, int sampleRate) throws Exception {
        this.sampleRate = sampleRate;
        int minStereo = AudioRecord.getMinBufferSize(
                sampleRate, AudioFormat.CHANNEL_IN_STEREO, AudioFormat.ENCODING_PCM_16BIT);
        AudioRecord rec = null;
        int ch = 2;
        if (minStereo > 0) {
            try {
                rec = open(source, sampleRate, 2, minStereo);
            } catch (Throwable t) {
                rec = null;
            }
        }
        if (rec == null) {
            ch = 1;
            int minMono = AudioRecord.getMinBufferSize(
                    sampleRate, AudioFormat.CHANNEL_IN_MONO, AudioFormat.ENCODING_PCM_16BIT);
            if (minMono <= 0) {
                throw new IllegalStateException("AudioRecord unavailable");
            }
            rec = open(source, sampleRate, 1, minMono);
        }
        this.channels = ch;
        this.record = rec;
        MediaFormat format = MediaFormat.createAudioFormat(
                MediaFormat.MIMETYPE_AUDIO_AAC, sampleRate, channels);
        format.setInteger(MediaFormat.KEY_AAC_PROFILE, MediaCodecInfo.CodecProfileLevel.AACObjectLC);
        format.setInteger(MediaFormat.KEY_BIT_RATE, 128000);
        format.setInteger(MediaFormat.KEY_MAX_INPUT_SIZE, 16384);
        codec = MediaCodec.createEncoderByType(MediaFormat.MIMETYPE_AUDIO_AAC);
        codec.configure(format, null, null, MediaCodec.CONFIGURE_FLAG_ENCODE);
        codec.start();
        record.startRecording();
    }

    private static AudioRecord open(int source, int sampleRate, int channels, int minBuf) {
        int mask = channels == 2
                ? AudioFormat.CHANNEL_IN_STEREO
                : AudioFormat.CHANNEL_IN_MONO;
        AudioFormat format = new AudioFormat.Builder()
                .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                .setSampleRate(sampleRate)
                .setChannelMask(mask)
                .build();
        AudioRecord rec = new AudioRecord.Builder()
                .setAudioSource(source)
                .setAudioFormat(format)
                .setBufferSizeInBytes(Math.max(minBuf * 2, sampleRate * channels))
                .build();
        if (rec.getState() != AudioRecord.STATE_INITIALIZED) {
            rec.release();
            throw new IllegalStateException("AudioRecord init failed for source " + source);
        }
        return rec;
    }

    int channels() {
        return channels;
    }

    boolean isOutputEos() {
        return outputEos;
    }

    void requestEos() {
        inputEosRequested = true;
    }

    void pump(Sink sink) {
        if (!inputEosRequested) {
            for (int round = 0; round < 4; round++) {
                int n = record.read(pcm, 0, pcm.length, AudioRecord.READ_NON_BLOCKING);
                if (n <= 0) {
                    break;
                }
                int idx = codec.dequeueInputBuffer(20_000L);
                if (idx >= 0) {
                    ByteBuffer input = codec.getInputBuffer(idx);
                    if (input != null) {
                        input.clear();
                        int len = Math.min(n, input.remaining());
                        input.put(pcm, 0, len);
                        codec.queueInputBuffer(idx, 0, len, currentPtsUs(), 0);
                        bytesFed += len;
                    } else {
                        codec.queueInputBuffer(idx, 0, 0, 0L, 0);
                    }
                }
            }
        } else if (!inputEosQueued) {
            int idx = codec.dequeueInputBuffer(20_000L);
            if (idx >= 0) {
                codec.queueInputBuffer(idx, 0, 0, currentPtsUs(), MediaCodec.BUFFER_FLAG_END_OF_STREAM);
                inputEosQueued = true;
            }
        }
        drain(sink);
    }

    private long currentPtsUs() {
        long bytesPerSecond = (long) sampleRate * channels * 2L;
        return basePtsUs + bytesFed * 1_000_000L / bytesPerSecond;
    }

    private void drain(Sink sink) {
        while (true) {
            MediaCodec.BufferInfo info = new MediaCodec.BufferInfo();
            int idx = codec.dequeueOutputBuffer(info, 0L);
            if (idx == MediaCodec.INFO_TRY_AGAIN_LATER) {
                return;
            }
            if (idx == MediaCodec.INFO_OUTPUT_FORMAT_CHANGED) {
                sink.onFormat(codec.getOutputFormat());
                continue;
            }
            if (idx < 0) {
                continue;
            }
            ByteBuffer out = codec.getOutputBuffer(idx);
            if (out != null && info.size > 0 && (info.flags & MediaCodec.BUFFER_FLAG_CODEC_CONFIG) == 0) {
                out.position(info.offset);
                out.limit(info.offset + info.size);
                ByteBuffer copy = ByteBuffer.allocate(info.size);
                copy.put(out);
                copy.flip();
                MediaCodec.BufferInfo copyInfo = new MediaCodec.BufferInfo();
                copyInfo.set(0, info.size, info.presentationTimeUs, info.flags);
                sink.onSample(copy, copyInfo);
            }
            boolean eos = (info.flags & MediaCodec.BUFFER_FLAG_END_OF_STREAM) != 0;
            codec.releaseOutputBuffer(idx, false);
            if (eos) {
                outputEos = true;
                return;
            }
        }
    }

    void close() {
        try {
            record.stop();
        } catch (Throwable ignored) {
        }
        try {
            record.release();
        } catch (Throwable ignored) {
        }
        try {
            codec.stop();
        } catch (Throwable ignored) {
        }
        try {
            codec.release();
        } catch (Throwable ignored) {
        }
    }
}
