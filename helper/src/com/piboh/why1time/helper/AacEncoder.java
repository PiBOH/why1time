package com.piboh.why1time.helper;

import android.media.MediaCodec;
import android.media.MediaCodecInfo;
import android.media.MediaFormat;
import android.os.SystemClock;

import java.nio.ByteBuffer;

/** PCM input + AAC-LC encoder. Non-blocking pump; the caller owns the MediaMuxer. */
final class AacEncoder {
    interface Sink {
        void onFormat(MediaFormat format);

        void onSample(ByteBuffer data, MediaCodec.BufferInfo info);
    }

    private final int sampleRate;
    private final int channels;
    private final AudioInput input;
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
        this.input = AudioInput.open(source, sampleRate);
        this.channels = input.channels();
        MediaFormat format = MediaFormat.createAudioFormat(
                MediaFormat.MIMETYPE_AUDIO_AAC, sampleRate, channels);
        format.setInteger(MediaFormat.KEY_AAC_PROFILE, MediaCodecInfo.CodecProfileLevel.AACObjectLC);
        format.setInteger(MediaFormat.KEY_BIT_RATE, 128000);
        format.setInteger(MediaFormat.KEY_MAX_INPUT_SIZE, 16384);
        codec = MediaCodec.createEncoderByType(MediaFormat.MIMETYPE_AUDIO_AAC);
        codec.configure(format, null, null, MediaCodec.CONFIGURE_FLAG_ENCODE);
        codec.start();
        Logs.i("AUDIO_ENCODER source=" + source + " ch=" + channels);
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
                int n = input.read(pcm);
                if (n <= 0) {
                    break;
                }
                int idx = codec.dequeueInputBuffer(20_000L);
                if (idx >= 0) {
                    ByteBuffer in = codec.getInputBuffer(idx);
                    if (in != null) {
                        in.clear();
                        int len = Math.min(n, in.remaining());
                        in.put(pcm, 0, len);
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
            input.close();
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
