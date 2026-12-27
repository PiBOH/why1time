package com.piboh.why1time.helper;

import android.hardware.display.VirtualDisplay;
import android.media.MediaCodec;
import android.media.MediaCodecInfo;
import android.media.MediaFormat;
import android.media.MediaMuxer;
import android.os.SystemClock;
import android.view.Surface;

import java.io.FileDescriptor;
import java.nio.ByteBuffer;
import java.util.ArrayList;
import java.util.List;

/** Screen video capture: secure virtual display -> H.264 (+ AAC) -> MP4 in the app's FD. */
final class VideoSession implements Runnable {
    interface Listener {
        void onStarted(boolean hasAudio);

        void onFinished(boolean ok, long durationMs, String error);
    }

    private static final int FPS = 30;

    private final int source;
    private final float scale;
    private final FileDescriptor fd;
    private final DisplayUtils.Spec display;
    private final Listener listener;
    private final long createdAt = SystemClock.elapsedRealtime();
    private volatile boolean stopRequested;
    private Thread thread;

    private MediaMuxer muxer;
    private int videoTrack = -1;
    private int audioTrack = -1;
    private boolean muxerStarted;
    private boolean haveVideoFormat;
    private boolean haveAudioFormat;
    private MediaFormat videoFormat;
    private MediaFormat audioFormat;
    private boolean audioEnabled;
    private AacEncoder audio;
    private long videoSamples;
    private long audioSamples;
    private final List<Pending> pending = new ArrayList<>();

    private static final class Pending {
        final boolean video;
        final ByteBuffer data;
        final MediaCodec.BufferInfo info;

        Pending(boolean video, ByteBuffer data, MediaCodec.BufferInfo info) {
            this.video = video;
            this.data = data;
            this.info = info;
        }
    }

    VideoSession(int source, float scale, FileDescriptor fd, DisplayUtils.Spec display, Listener listener) {
        this.source = source;
        this.scale = Math.max(0.25f, Math.min(1f, scale));
        this.fd = fd;
        this.display = display;
        this.listener = listener;
    }

    void start() {
        thread = new Thread(this, "why1time-video");
        thread.setDaemon(true);
        thread.start();
    }

    void requestStop() {
        stopRequested = true;
    }

    @Override
    public void run() {
        MediaCodec codec = null;
        VirtualDisplay vd = null;
        Surface surface = null;
        String error = null;
        boolean started = false;
        boolean videoEos = false;
        boolean audioEos = false;
        long startedAt = createdAt;
        try {
            int width = even(Math.round(display.width * scale));
            int height = even(Math.round(display.height * scale));
            if (width < 16 || height < 16) {
                throw new IllegalStateException("bad video size");
            }
            int dpi = Math.max(72, Math.round(display.dpi * scale));
            int bitrate = Math.max(2_000_000, Math.min(16_000_000, width * height * FPS / 8));
            MediaFormat format = MediaFormat.createVideoFormat(MediaFormat.MIMETYPE_VIDEO_AVC, width, height);
            format.setInteger(MediaFormat.KEY_COLOR_FORMAT, MediaCodecInfo.CodecCapabilities.COLOR_FormatSurface);
            format.setInteger(MediaFormat.KEY_BIT_RATE, bitrate);
            format.setInteger(MediaFormat.KEY_FRAME_RATE, FPS);
            format.setInteger(MediaFormat.KEY_I_FRAME_INTERVAL, 1);
            codec = MediaCodec.createEncoderByType(MediaFormat.MIMETYPE_VIDEO_AVC);
            codec.configure(format, null, null, MediaCodec.CONFIGURE_FLAG_ENCODE);
            surface = codec.createInputSurface();
            codec.start();
            muxer = new MediaMuxer(fd, MediaMuxer.OutputFormat.MUXER_OUTPUT_MPEG_4);
            if (source != AudioInput.SOURCE_NONE) {
                try {
                    audio = new AacEncoder(source, 48000);
                    audioEnabled = true;
                } catch (Throwable t) {
                    Logs.i("VIDEO_AUDIO_UNAVAILABLE " + t);
                    audio = null;
                    audioEnabled = false;
                }
            }
            final AacEncoder.Sink audioSink = new AacEncoder.Sink() {
                @Override
                public void onFormat(MediaFormat f) {
                    if (!haveAudioFormat) {
                        audioFormat = f;
                        haveAudioFormat = true;
                        maybeStartMuxer();
                    }
                }

                @Override
                public void onSample(ByteBuffer data, MediaCodec.BufferInfo info) {
                    onEncoded(false, data, info);
                }
            };
            audioEos = !audioEnabled;
            vd = DisplayUtils.createSecureDisplay(surface, width, height, dpi, "why1time-video");
            if (vd == null) {
                throw new IllegalStateException("no virtual display");
            }
            startedAt = SystemClock.elapsedRealtime();
            listener.onStarted(audioEnabled);
            started = true;
            boolean eosSignaled = false;
            long eosDeadline = 0L;
            long waitStart = SystemClock.elapsedRealtime();
            while (true) {
                while (true) {
                    MediaCodec.BufferInfo info = new MediaCodec.BufferInfo();
                    int idx = codec.dequeueOutputBuffer(info, 0L);
                    if (idx == MediaCodec.INFO_TRY_AGAIN_LATER) {
                        break;
                    }
                    if (idx == MediaCodec.INFO_OUTPUT_FORMAT_CHANGED) {
                        videoFormat = codec.getOutputFormat();
                        haveVideoFormat = true;
                        maybeStartMuxer();
                        continue;
                    }
                    if (idx < 0) {
                        continue;
                    }
                    ByteBuffer out = codec.getOutputBuffer(idx);
                    if (out != null && info.size > 0
                            && (info.flags & MediaCodec.BUFFER_FLAG_CODEC_CONFIG) == 0) {
                        out.position(info.offset);
                        out.limit(info.offset + info.size);
                        ByteBuffer copy = ByteBuffer.allocate(info.size);
                        copy.put(out);
                        copy.flip();
                        MediaCodec.BufferInfo copyInfo = new MediaCodec.BufferInfo();
                        copyInfo.set(0, info.size, info.presentationTimeUs, info.flags);
                        videoSamples++;
                        onEncoded(true, copy, copyInfo);
                    }
                    boolean eos = (info.flags & MediaCodec.BUFFER_FLAG_END_OF_STREAM) != 0;
                    codec.releaseOutputBuffer(idx, false);
                    if (eos) {
                        videoEos = true;
                        break;
                    }
                }
                if (audio != null && !audioEos) {
                    audio.pump(audioSink);
                    if (stopRequested) {
                        audio.requestEos();
                    }
                    if (audio.isOutputEos()) {
                        audioEos = true;
                    }
                }
                // A silent source never emits a format: record video-only instead
                // of waiting forever for an audio track.
                if (audio != null && !haveAudioFormat
                        && SystemClock.elapsedRealtime() - waitStart > 1500L) {
                    Logs.i("VIDEO_AUDIO_DROP_NO_FORMAT");
                    dropAudio();
                    audioEos = true;
                    maybeStartMuxer();
                }
                if (stopRequested && !eosSignaled) {
                    try {
                        codec.signalEndOfInputStream();
                    } catch (Throwable t) {
                        Logs.i("EOS_SIGNAL_ERR " + t);
                    }
                    if (audio != null) {
                        audio.requestEos();
                    }
                    eosSignaled = true;
                    eosDeadline = SystemClock.elapsedRealtime() + 8000L;
                }
                if (videoEos && audioEos) {
                    break;
                }
                if (eosSignaled) {
                    if (audio != null && !audioEos && !haveAudioFormat) {
                        dropAudio();
                        audioEos = true;
                        maybeStartMuxer();
                    }
                    if (SystemClock.elapsedRealtime() > eosDeadline) {
                        error = "eos_timeout";
                        break;
                    }
                }
                SystemClock.sleep(5L);
            }
            if (!muxerStarted) {
                maybeStartMuxer();
            }
            if (!muxerStarted && error == null) {
                error = "no_video";
            }
        } catch (Throwable t) {
            Logs.i("VIDEO_ERR " + t);
            error = t.getMessage() == null ? t.toString() : t.getMessage();
        } finally {
            if (vd != null) {
                try {
                    vd.release();
                } catch (Throwable t) {
                    Logs.i("VD_RELEASE_ERR " + t);
                }
            }
            if (codec != null) {
                try {
                    codec.stop();
                } catch (Throwable ignored) {
                }
                try {
                    codec.release();
                } catch (Throwable ignored) {
                }
            }
            if (audio != null) {
                try {
                    audio.close();
                } catch (Throwable ignored) {
                }
            }
            if (muxer != null) {
                try {
                    if (muxerStarted) {
                        muxer.stop();
                    }
                } catch (Throwable t) {
                    Logs.i("VIDEO_MUX_STOP_ERR " + t);
                    if (error == null) {
                        error = "muxer_stop";
                    }
                }
                try {
                    muxer.release();
                } catch (Throwable ignored) {
                }
            }
            AudioSession.closeFd(fd);
        }
        long duration = SystemClock.elapsedRealtime() - (started ? startedAt : createdAt);
        boolean ok = error == null && muxerStarted && videoSamples > 0;
        if (!ok && error == null) {
            error = muxerStarted ? "empty" : "no_video";
        }
        if (!started) {
            listener.onFinished(false, 0L, error);
        } else {
            listener.onFinished(ok, duration, error);
        }
    }

    private void dropAudio() {
        audioEnabled = false;
        if (audio != null) {
            try {
                audio.close();
            } catch (Throwable ignored) {
            }
            audio = null;
        }
    }

    private void onEncoded(boolean video, ByteBuffer data, MediaCodec.BufferInfo info) {
        if (muxerStarted) {
            writeSample(video, data, info);
            return;
        }
        pending.add(new Pending(video, data, info));
        if (pending.size() > 512 && audioEnabled) {
            Logs.i("VIDEO_PENDING_CAP");
            haveAudioFormat = false;
            dropAudio();
            maybeStartMuxer();
        }
    }

    private void maybeStartMuxer() {
        if (muxerStarted || muxer == null || !haveVideoFormat) {
            return;
        }
        if (audioEnabled && !haveAudioFormat) {
            return;
        }
        try {
            videoTrack = muxer.addTrack(videoFormat);
            if (audioEnabled && haveAudioFormat) {
                audioTrack = muxer.addTrack(audioFormat);
            }
            muxer.start();
            muxerStarted = true;
            for (Pending p : pending) {
                writeSample(p.video, p.data, p.info);
            }
            pending.clear();
        } catch (Throwable t) {
            Logs.i("MUXER_START_ERR " + t);
        }
    }

    private void writeSample(boolean video, ByteBuffer data, MediaCodec.BufferInfo info) {
        try {
            int track = video ? videoTrack : audioTrack;
            if (track < 0) {
                return;
            }
            muxer.writeSampleData(track, data, info);
            if (!video) {
                audioSamples++;
            }
        } catch (Throwable t) {
            Logs.i("MUXER_WRITE_ERR " + t);
        }
    }

    private static int even(int value) {
        return value <= 2 ? 2 : value - (value & 1);
    }
}
