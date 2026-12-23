package com.piboh.why1time.helper;

import android.media.MediaCodec;
import android.media.MediaFormat;
import android.media.MediaMuxer;
import android.os.SystemClock;

import java.io.FileDescriptor;
import java.io.FileOutputStream;
import java.nio.ByteBuffer;

/** Audio-only capture: AudioRecord -> AAC-LC -> M4A in the app's FD. */
final class AudioSession implements Runnable {
    interface Listener {
        void onStarted();

        void onFinished(boolean ok, long durationMs, String error);
    }

    private final int source;
    private final FileDescriptor fd;
    private final Listener listener;
    private final long createdAt = SystemClock.elapsedRealtime();
    private volatile boolean stopRequested;
    private Thread thread;

    AudioSession(int source, FileDescriptor fd, Listener listener) {
        this.source = source;
        this.fd = fd;
        this.listener = listener;
    }

    void start() {
        thread = new Thread(this, "why1time-audio");
        thread.setDaemon(true);
        thread.start();
    }

    void requestStop() {
        stopRequested = true;
    }

    @Override
    public void run() {
        AacEncoder encoder = null;
        MediaMuxer muxer = null;
        final int[] trackRef = {-1};
        final boolean[] muxerStartedRef = {false};
        final long[] sampleCount = {0L};
        String error = null;
        boolean started = false;
        long startedAt = createdAt;
        try {
            final MediaMuxer m = new MediaMuxer(fd, MediaMuxer.OutputFormat.MUXER_OUTPUT_MPEG_4);
            muxer = m;
            encoder = new AacEncoder(source, 48000);
            AacEncoder.Sink sink = new AacEncoder.Sink() {
                @Override
                public void onFormat(MediaFormat format) {
                    if (!muxerStartedRef[0]) {
                        trackRef[0] = m.addTrack(format);
                        m.start();
                        muxerStartedRef[0] = true;
                    }
                }

                @Override
                public void onSample(ByteBuffer data, MediaCodec.BufferInfo info) {
                    if (muxerStartedRef[0]) {
                        m.writeSampleData(trackRef[0], data, info);
                        sampleCount[0]++;
                    }
                }
            };
            startedAt = SystemClock.elapsedRealtime();
            listener.onStarted();
            started = true;
            long eosDeadline = 0L;
            while (true) {
                encoder.pump(sink);
                if (stopRequested) {
                    encoder.requestEos();
                }
                if (encoder.isOutputEos()) {
                    break;
                }
                if (stopRequested) {
                    if (eosDeadline == 0L) {
                        eosDeadline = SystemClock.elapsedRealtime() + 8000L;
                    }
                    if (SystemClock.elapsedRealtime() > eosDeadline) {
                        error = "eos_timeout";
                        break;
                    }
                }
                SystemClock.sleep(5L);
            }
        } catch (Throwable t) {
            Logs.i("AUDIO_ERR " + t);
            error = t.getMessage() == null ? t.toString() : t.getMessage();
        } finally {
            if (encoder != null) {
                encoder.close();
            }
            if (muxer != null) {
                try {
                    if (muxerStartedRef[0]) {
                        muxer.stop();
                    }
                } catch (Throwable t) {
                    Logs.i("AUDIO_MUX_STOP_ERR " + t);
                    if (error == null) {
                        error = "muxer_stop";
                    }
                }
                try {
                    muxer.release();
                } catch (Throwable ignored) {
                }
            }
            closeFd(fd);
        }
        long duration = SystemClock.elapsedRealtime() - (started ? startedAt : createdAt);
        boolean ok = error == null && muxerStartedRef[0] && sampleCount[0] > 0;
        if (!ok && error == null) {
            error = muxerStartedRef[0] ? "empty" : "no_audio";
        }
        if (!started) {
            listener.onFinished(false, duration, error);
        } else {
            listener.onFinished(ok, duration, error);
        }
    }

    static void closeFd(FileDescriptor fd) {
        try {
            new FileOutputStream(fd).close();
        } catch (Throwable ignored) {
        }
    }
}
