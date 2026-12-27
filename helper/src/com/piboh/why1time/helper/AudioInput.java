package com.piboh.why1time.helper;

import android.content.AttributionSource;
import android.content.Context;
import android.content.ContextWrapper;
import android.media.AudioAttributes;
import android.media.AudioFormat;
import android.media.AudioRecord;
import android.media.MediaRecorder;
import android.os.Process;
import android.os.SystemClock;

import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.Collections;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ArrayBlockingQueue;

/**
 * PCM capture input for the audio encoder: one AudioRecord, or the automatic
 * mix of system playback and call/VoIP audio, with microphone fallback.
 *
 * System playback is captured through a dynamic audio policy with a
 * LOOP_BACK_RENDER mix: the framework hands us the unattenuated playback
 * stream (effects and stream volume are not applied to the copy), so
 * recording works while the phone media volume stays at 0. The legacy
 * REMOTE_SUBMIX path with the "fixedVolume" tag is kept only as a fallback.
 */
abstract class AudioInput {
    static final int SOURCE_AUTO = -2;
    static final int SOURCE_NONE = -1;
    static final int THRESHOLD_RMS = 24;
    static final int CHUNK_MS = 10;

    private static final int ROUTE_FLAG_LOOP_BACK_RENDER = 3;
    private static final int RULE_MATCH_ATTRIBUTE_USAGE = 0x1;

    // Every public playback usage, including VOICE_COMMUNICATION so VoIP
    // playback is captured too. Usages 2 and 3 are dropped on retry when the
    // device denies CAPTURE_VOICE_COMMUNICATION_OUTPUT for the policy.
    private static final int[] PLAYBACK_USAGES = {
            AudioAttributes.USAGE_UNKNOWN,
            AudioAttributes.USAGE_MEDIA,
            AudioAttributes.USAGE_VOICE_COMMUNICATION,
            AudioAttributes.USAGE_VOICE_COMMUNICATION_SIGNALLING,
            AudioAttributes.USAGE_ALARM,
            AudioAttributes.USAGE_NOTIFICATION,
            AudioAttributes.USAGE_NOTIFICATION_RINGTONE,
            AudioAttributes.USAGE_NOTIFICATION_COMMUNICATION_REQUEST,
            AudioAttributes.USAGE_NOTIFICATION_COMMUNICATION_INSTANT,
            AudioAttributes.USAGE_NOTIFICATION_COMMUNICATION_DELAYED,
            AudioAttributes.USAGE_NOTIFICATION_EVENT,
            AudioAttributes.USAGE_ASSISTANCE_ACCESSIBILITY,
            AudioAttributes.USAGE_ASSISTANCE_NAVIGATION_GUIDANCE,
            AudioAttributes.USAGE_ASSISTANCE_SONIFICATION,
            AudioAttributes.USAGE_GAME,
            AudioAttributes.USAGE_ASSISTANT,
    };

    // AudioRecord -> AudioPolicy keeping the policy alive while the record lives.
    private static final Map<AudioRecord, Object> POLICIES =
            Collections.synchronizedMap(new IdentityHashMap<AudioRecord, Object>());

    abstract int channels();

    abstract int read(byte[] out);

    abstract void close();

    static AudioInput open(int source, int sampleRate) {
        if (source == SOURCE_AUTO) {
            AutoInput auto = new AutoInput(sampleRate);
            auto.start();
            return auto;
        }
        SingleInput single = SingleInput.tryOpen(source, sampleRate);
        if (single == null) {
            throw new IllegalStateException("AudioRecord unavailable for source " + source);
        }
        single.start();
        return single;
    }

    static int chunkBytes(int sampleRate, int channels) {
        return (sampleRate * CHUNK_MS / 1000) * channels * 2;
    }

    /** Builds an initialized AudioRecord; REMOTE_SUBMIX uses the audio policy mix. */
    static AudioRecord openRecord(int source, int sampleRate, int channels) throws Exception {
        int mask = channels == 2 ? AudioFormat.CHANNEL_IN_STEREO : AudioFormat.CHANNEL_IN_MONO;
        int minBuf = AudioRecord.getMinBufferSize(sampleRate, mask, AudioFormat.ENCODING_PCM_16BIT);
        if (minBuf <= 0) {
            throw new IllegalStateException("No AudioRecord buffer for source " + source);
        }
        AudioFormat format = new AudioFormat.Builder()
                .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                .setSampleRate(sampleRate)
                .setChannelMask(mask)
                .build();
        int bufferSize = Math.max(minBuf * 2, chunkBytes(sampleRate, channels) * 8);
        if (source == MediaRecorder.AudioSource.REMOTE_SUBMIX) {
            AudioRecord policy = openPolicySink(sampleRate, channels, true);
            if (policy == null) {
                policy = openPolicySink(sampleRate, channels, false);
            }
            if (policy != null) {
                return policy;
            }
            AudioRecord fixed = openFixedSubmix(format, bufferSize);
            if (fixed != null) {
                return fixed;
            }
        }
        AudioRecord.Builder builder = new AudioRecord.Builder()
                .setAudioSource(source)
                .setAudioFormat(format)
                .setBufferSizeInBytes(bufferSize);
        applyContext(builder);
        AudioRecord rec = builder.build();
        if (rec.getState() != AudioRecord.STATE_INITIALIZED) {
            rec.release();
            throw new IllegalStateException("AudioRecord init failed for source " + source);
        }
        return rec;
    }

    static void releaseRecord(AudioRecord rec) {
        if (rec == null) {
            return;
        }
        Object policy = POLICIES.remove(rec);
        try {
            rec.release();
        } catch (Throwable ignored) {
        }
        if (policy != null) {
            unregisterPolicy(policy);
        }
    }

    /**
     * Registers an AudioPolicy with one LOOP_BACK_RENDER playback mix and
     * creates the matching capture record. The mix copy bypasses stream
     * volume, so the captured audio is full scale even with media volume 0;
     * normal playback is unaffected.
     */
    private static AudioRecord openPolicySink(int sampleRate, int channels, boolean includeVoice) {
        AudioRecord rec = null;
        Object policy = null;
        try {
            Class<?> ruleCls = Class.forName("android.media.audiopolicy.AudioMixingRule");
            Class<?> ruleBuilderCls = Class.forName("android.media.audiopolicy.AudioMixingRule$Builder");
            Object ruleBuilder = ruleBuilderCls.getDeclaredConstructor().newInstance();
            Method addRule = ruleBuilderCls.getMethod("addRule", AudioAttributes.class, int.class);
            int added = 0;
            for (int usage : PLAYBACK_USAGES) {
                if (!includeVoice && (usage == AudioAttributes.USAGE_VOICE_COMMUNICATION
                        || usage == AudioAttributes.USAGE_VOICE_COMMUNICATION_SIGNALLING)) {
                    continue;
                }
                AudioAttributes attr = new AudioAttributes.Builder().setUsage(usage).build();
                addRule.invoke(ruleBuilder, attr, RULE_MATCH_ATTRIBUTE_USAGE);
                added++;
            }
            Object rule = ruleBuilderCls.getMethod("build").invoke(ruleBuilder);

            Class<?> mixCls = Class.forName("android.media.audiopolicy.AudioMix");
            Class<?> mixBuilderCls = Class.forName("android.media.audiopolicy.AudioMix$Builder");
            Object mixBuilder = mixBuilderCls.getDeclaredConstructor(ruleCls).newInstance(rule);
            AudioFormat mixFormat = new AudioFormat.Builder()
                    .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                    .setSampleRate(sampleRate)
                    .setChannelMask(channels == 2
                            ? AudioFormat.CHANNEL_OUT_STEREO : AudioFormat.CHANNEL_OUT_MONO)
                    .build();
            mixBuilderCls.getMethod("setFormat", AudioFormat.class).invoke(mixBuilder, mixFormat);
            mixBuilderCls.getMethod("setRouteFlags", int.class)
                    .invoke(mixBuilder, ROUTE_FLAG_LOOP_BACK_RENDER);
            Object mix = mixBuilderCls.getMethod("build").invoke(mixBuilder);

            Class<?> policyCls = Class.forName("android.media.audiopolicy.AudioPolicy");
            Class<?> policyBuilderCls = Class.forName("android.media.audiopolicy.AudioPolicy$Builder");
            Object policyBuilder = policyBuilderCls.getDeclaredConstructor(Context.class)
                    .newInstance((Context) null);
            policyBuilderCls.getMethod("addMix", mixCls).invoke(policyBuilder, mix);
            policy = policyBuilderCls.getMethod("build").invoke(policyBuilder);

            Method register = findDeclared(Class.forName("android.media.AudioManager"),
                    "registerAudioPolicyStatic");
            int status = (Integer) register.invoke(null, policy);
            if (status != 0) {
                Logs.i("POLICY_SINK_REG status=" + status + " voice=" + includeVoice);
                return null;
            }
            rec = (AudioRecord) policyCls.getMethod("createAudioRecordSink", mixCls)
                    .invoke(policy, mix);
            if (rec == null || rec.getState() != AudioRecord.STATE_INITIALIZED) {
                Logs.i("POLICY_SINK_ERR state voice=" + includeVoice);
                releaseRecord(rec);
                rec = null;
                unregisterPolicy(policy);
                return null;
            }
            POLICIES.put(rec, policy);
            Logs.i("POLICY_SINK on ch=" + channels + " usages=" + added);
            return rec;
        } catch (Throwable t) {
            Logs.i("POLICY_SINK_ERR " + t);
            if (rec != null) {
                releaseRecord(rec);
            } else if (policy != null) {
                unregisterPolicy(policy);
            }
            return null;
        }
    }

    private static void unregisterPolicy(Object policy) {
        try {
            Method unregister = findDeclared(Class.forName("android.media.AudioManager"),
                    "unregisterAudioPolicyAsyncStatic");
            unregister.invoke(null, policy);
        } catch (Throwable t) {
            Logs.i("POLICY_UNREGISTER_ERR " + t);
        }
    }

    private static Method findDeclared(Class<?> cls, String name) throws NoSuchMethodException {
        for (Method m : cls.getDeclaredMethods()) {
            if (m.getName().equals(name)) {
                m.setAccessible(true);
                return m;
            }
        }
        throw new NoSuchMethodException(cls.getName() + "." + name);
    }

    // Legacy fallback: AudioRecord treats the "fixedVolume" tag on REMOTE_SUBMIX
    // as a request to call forceRemoteSubmixFullVolume(). AudioService ignores
    // it while a legacy REMOTE_SUBMIX record is active on some builds, which
    // is why the audio policy sink above is tried first.
    private static AudioRecord openFixedSubmix(AudioFormat format, int bufferSize) {
        AudioRecord rec = null;
        try {
            AudioAttributes.Builder attrs = new AudioAttributes.Builder();
            Method setPreset = AudioAttributes.Builder.class
                    .getMethod("setInternalCapturePreset", int.class);
            setPreset.invoke(attrs, MediaRecorder.AudioSource.REMOTE_SUBMIX);
            Method addTag = AudioAttributes.Builder.class.getMethod("addTag", String.class);
            addTag.invoke(attrs, "fixedVolume");
            AudioAttributes attributes = attrs.build();
            AudioRecord.Builder builder = new AudioRecord.Builder()
                    .setAudioFormat(format)
                    .setBufferSizeInBytes(bufferSize);
            applyContext(builder);
            Method setAttributes = AudioRecord.Builder.class
                    .getMethod("setAudioAttributes", AudioAttributes.class);
            setAttributes.invoke(builder, attributes);
            rec = builder.build();
            if (rec.getState() == AudioRecord.STATE_INITIALIZED) {
                Logs.i("SUBMIX_FIXED_VOLUME on");
                return rec;
            }
            rec.release();
            rec = null;
        } catch (Throwable t) {
            Logs.i("SUBMIX_FIXED_VOLUME_ERR " + t);
            if (rec != null) {
                try {
                    rec.release();
                } catch (Throwable ignored) {
                }
            }
        }
        return null;
    }

    private static void applyContext(AudioRecord.Builder builder) {
        try {
            builder.setContext(new AudioContext());
        } catch (Throwable t) {
            Logs.i("AUDIO_CTX_ERR " + t);
        }
    }

    // True while a phone or VoIP call is active: the microphone is then mixed
    // with the captured remote side so both participants are recorded.
    private static Object audioService;
    private static Method audioServiceGetMode;

    private static boolean isInCall() {
        try {
            if (audioServiceGetMode == null) {
                Object binder = Class.forName("android.os.ServiceManager")
                        .getMethod("getService", String.class).invoke(null, "audio");
                Class<?> ias = Class.forName("android.media.IAudioService");
                audioService = ias.getMethod("asInterface", android.os.IBinder.class)
                        .invoke(null, binder);
                audioServiceGetMode = ias.getMethod("getMode");
            }
            int mode = (Integer) audioServiceGetMode.invoke(audioService);
            return mode == 2 || mode == 3;
        } catch (Throwable t) {
            return false;
        }
    }

    // UID 1000 records on behalf of the system package "android".
    private static final class AudioContext extends ContextWrapper {
        AudioContext() {
            super(null);
        }

        @Override
        public String getPackageName() {
            return "android";
        }

        @Override
        public String getOpPackageName() {
            return "android";
        }

        @Override
        public Context getApplicationContext() {
            return this;
        }

        @Override
        public String getAttributionTag() {
            return null;
        }

        @Override
        public AttributionSource getAttributionSource() {
            return new AttributionSource.Builder(Process.myUid())
                    .setPackageName("android")
                    .build();
        }

        // Hidden Context API called by AudioRecord's constructor; without it
        // ContextWrapper dereferences the null base context.
        public int getDeviceId() {
            return 0;
        }

        public String getAssociatedPackageName() {
            return "android";
        }
    }

    /** Single source, fed by a blocking reader thread. */
    static final class SingleInput extends AudioInput implements Runnable {
        private final AudioRecord record;
        private final int channels;
        private final int chunkBytes;
        private final ArrayBlockingQueue<byte[]> queue = new ArrayBlockingQueue<>(16);
        private volatile boolean closed;
        private Thread thread;

        private SingleInput(AudioRecord record, int sampleRate, int channels) {
            this.record = record;
            this.channels = channels;
            this.chunkBytes = chunkBytes(sampleRate, channels);
        }

        static SingleInput tryOpen(int source, int sampleRate) {
            for (int ch : new int[]{2, 1}) {
                AudioRecord rec = null;
                try {
                    rec = openRecord(source, sampleRate, ch);
                    rec.startRecording();
                    if (rec.getRecordingState() != AudioRecord.RECORDSTATE_RECORDING) {
                        throw new IllegalStateException("not recording");
                    }
                    return new SingleInput(rec, sampleRate, ch);
                } catch (Throwable t) {
                    Logs.i("AUDIO_OPEN_ERR source=" + source + " ch=" + ch + " " + t);
                    releaseRecord(rec);
                }
            }
            return null;
        }

        void start() {
            thread = new Thread(this, "why1time-audio-read");
            thread.setDaemon(true);
            thread.start();
        }

        @Override
        public void run() {
            byte[] buf = new byte[chunkBytes];
            while (!closed) {
                int off = 0;
                while (off < chunkBytes && !closed) {
                    int n = record.read(buf, off, chunkBytes - off, AudioRecord.READ_BLOCKING);
                    if (n <= 0) {
                        break;
                    }
                    off += n;
                }
                if (off <= 0) {
                    if (!closed) {
                        SystemClock.sleep(5L);
                    }
                    continue;
                }
                byte[] chunk = off == chunkBytes ? buf : java.util.Arrays.copyOf(buf, off);
                if (!queue.offer(chunk)) {
                    queue.poll();
                    queue.offer(chunk);
                }
                if (off == chunkBytes) {
                    buf = new byte[chunkBytes];
                }
            }
        }

        @Override
        int channels() {
            return channels;
        }

        @Override
        int read(byte[] out) {
            byte[] chunk = queue.poll();
            if (chunk == null) {
                return 0;
            }
            int n = Math.min(out.length, chunk.length);
            System.arraycopy(chunk, 0, out, 0, n);
            return n;
        }

        @Override
        void close() {
            closed = true;
            releaseRecord(record);
            if (thread != null) {
                thread.interrupt();
            }
        }
    }

    /**
     * Automatic source. The policy sink captures system playback (media, games,
     * VoIP remote audio, notifications) at full scale regardless of media
     * volume; VOICE_CALL covers cellular call audio the playback mix cannot see
     * and is used only while a call is active; the microphone is the fallback.
     * While a call is active the microphone is mixed with the captured remote side.
     */
    static final class AutoInput extends AudioInput implements Runnable {
        private final List<Source> sources = new ArrayList<>();
        private final ArrayBlockingQueue<byte[]> out = new ArrayBlockingQueue<>(16);
        private final int channels;
        private final int chunkBytes;
        private final byte[] silent;
        private final int sampleRate;
        private volatile boolean closed;
        private Thread mixer;

        private static final class Source implements Runnable {
            final int id;
            final int channels;
            final int chunkBytes;
            final AudioRecord record;
            final ArrayBlockingQueue<byte[]> queue = new ArrayBlockingQueue<>(8);
            volatile boolean closed;
            Thread thread;

            Source(int id, int channels, AudioRecord record, int sampleRate) {
                this.id = id;
                this.channels = channels;
                this.chunkBytes = chunkBytes(sampleRate, channels);
                this.record = record;
            }

            @Override
            public void run() {
                byte[] buf = new byte[chunkBytes];
                while (!closed) {
                    int off = 0;
                    while (off < chunkBytes && !closed) {
                        int n = record.read(buf, off, chunkBytes - off, AudioRecord.READ_BLOCKING);
                        if (n <= 0) {
                            break;
                        }
                        off += n;
                    }
                    if (off <= 0) {
                        if (!closed) {
                            SystemClock.sleep(5L);
                        }
                        continue;
                    }
                    byte[] chunk = off == chunkBytes ? buf : java.util.Arrays.copyOf(buf, off);
                    if (!queue.offer(chunk)) {
                        queue.poll();
                        queue.offer(chunk);
                    }
                    if (off == chunkBytes) {
                        buf = new byte[chunkBytes];
                    }
                }
            }
        }

        private AutoInput(int sampleRate) {
            this.sampleRate = sampleRate;
            int[] ids = {
                    MediaRecorder.AudioSource.REMOTE_SUBMIX,
                    MediaRecorder.AudioSource.VOICE_CALL,
                    MediaRecorder.AudioSource.MIC,
            };
            for (int id : ids) {
                Source s = openSource(id, sampleRate);
                if (s != null) {
                    sources.add(s);
                }
            }
            if (sources.isEmpty()) {
                throw new IllegalStateException("AudioRecord unavailable for auto");
            }
            boolean stereo = false;
            for (Source s : sources) {
                if (s.channels == 2) {
                    stereo = true;
                }
            }
            this.channels = stereo ? 2 : 1;
            this.chunkBytes = chunkBytes(sampleRate, channels);
            this.silent = new byte[chunkBytes];
        }

        private static Source openSource(int id, int sampleRate) {
            for (int ch : new int[]{2, 1}) {
                AudioRecord rec = null;
                try {
                    rec = openRecord(id, sampleRate, ch);
                    rec.startRecording();
                    if (rec.getRecordingState() != AudioRecord.RECORDSTATE_RECORDING) {
                        throw new IllegalStateException("not recording");
                    }
                    Logs.i("AUTO_SOURCE source=" + id + " ch=" + ch);
                    return new Source(id, ch, rec, sampleRate);
                } catch (Throwable t) {
                    Logs.i("AUTO_SOURCE_ERR source=" + id + " ch=" + ch + " " + t);
                    releaseRecord(rec);
                }
            }
            return null;
        }

        void start() {
            for (Source s : sources) {
                s.thread = new Thread(s, "why1time-auto-src-" + s.id);
                s.thread.setDaemon(true);
                s.thread.start();
            }
            mixer = new Thread(this, "why1time-auto-mix");
            mixer.setDaemon(true);
            mixer.start();
        }

        @Override
        public void run() {
            int frames = sampleRate * CHUNK_MS / 1000;
            int[] acc = new int[frames * channels];
            long next = SystemClock.elapsedRealtime();
            boolean inCall = false;
            int callCheckTick = 0;
            while (!closed) {
                next += CHUNK_MS;
                long wait = next - SystemClock.elapsedRealtime();
                if (wait > 0) {
                    SystemClock.sleep(wait);
                }
                byte[] sys = null;
                byte[] call = null;
                byte[] mic = null;
                for (Source s : sources) {
                    byte[] chunk = s.queue.poll();
                    if (chunk == null) {
                        continue;
                    }
                    if (s.id == MediaRecorder.AudioSource.REMOTE_SUBMIX) {
                        sys = chunk;
                    } else if (s.id == MediaRecorder.AudioSource.VOICE_CALL) {
                        call = chunk;
                    } else {
                        mic = chunk;
                    }
                }
                if (++callCheckTick >= 50) {
                    callCheckTick = 0;
                    inCall = isInCall();
                }
                boolean sysActive = rms(sys) >= THRESHOLD_RMS;
                boolean callActive = rms(call) >= THRESHOLD_RMS;
                java.util.Arrays.fill(acc, 0);
                byte[] chunk;
                if (sysActive) {
                    addSource(acc, frames, sys, sourceChannels(MediaRecorder.AudioSource.REMOTE_SUBMIX));
                    if (inCall) {
                        addSource(acc, frames, mic, sourceChannels(MediaRecorder.AudioSource.MIC));
                    }
                    chunk = pack(acc);
                } else if (callActive && inCall) {
                    // VOICE_CALL is only trusted while a call is active: some
                    // devices/emulators leak playback or noise on that input otherwise.
                    addSource(acc, frames, call, sourceChannels(MediaRecorder.AudioSource.VOICE_CALL));
                    chunk = pack(acc);
                } else if (mic != null) {
                    addSource(acc, frames, mic, sourceChannels(MediaRecorder.AudioSource.MIC));
                    chunk = pack(acc);
                } else {
                    chunk = silent;
                }
                if (!out.offer(chunk)) {
                    out.poll();
                    out.offer(chunk);
                }
            }
        }

        private int sourceChannels(int id) {
            for (Source s : sources) {
                if (s.id == id) {
                    return s.channels;
                }
            }
            return 0;
        }

        private static int rms(byte[] pcm) {
            if (pcm == null || pcm.length < 2) {
                return 0;
            }
            long sum = 0;
            int n = pcm.length / 2;
            for (int i = 0; i < n; i++) {
                int v = (short) ((pcm[i * 2] & 0xff) | (pcm[i * 2 + 1] << 8));
                sum += (long) v * v;
            }
            return (int) Math.sqrt(sum / (double) n);
        }

        private void addSource(int[] acc, int frames, byte[] pcm, int srcChannels) {
            if (pcm == null || srcChannels <= 0) {
                return;
            }
            int stride = srcChannels * 2;
            int count = Math.min(frames, pcm.length / stride);
            for (int f = 0; f < count; f++) {
                int base = f * stride;
                int l;
                int r;
                if (srcChannels == 2) {
                    l = (short) ((pcm[base] & 0xff) | (pcm[base + 1] << 8));
                    r = (short) ((pcm[base + 2] & 0xff) | (pcm[base + 3] << 8));
                } else {
                    l = r = (short) ((pcm[base] & 0xff) | (pcm[base + 1] << 8));
                }
                if (channels == 2) {
                    acc[f * 2] += l;
                    acc[f * 2 + 1] += r;
                } else {
                    acc[f] += (l + r) / 2;
                }
            }
        }

        private byte[] pack(int[] acc) {
            byte[] pcm = new byte[chunkBytes];
            for (int i = 0; i < acc.length; i++) {
                int v = acc[i];
                if (v > 32767) {
                    v = 32767;
                } else if (v < -32768) {
                    v = -32768;
                }
                pcm[i * 2] = (byte) (v & 0xff);
                pcm[i * 2 + 1] = (byte) ((v >> 8) & 0xff);
            }
            return pcm;
        }

        @Override
        int channels() {
            return channels;
        }

        @Override
        int read(byte[] buffer) {
            byte[] chunk = out.poll();
            if (chunk == null) {
                return 0;
            }
            int n = Math.min(buffer.length, chunk.length);
            System.arraycopy(chunk, 0, buffer, 0, n);
            return n;
        }

        @Override
        void close() {
            closed = true;
            for (Source s : sources) {
                s.closed = true;
                releaseRecord(s.record);
                if (s.thread != null) {
                    s.thread.interrupt();
                }
            }
            if (mixer != null) {
                mixer.interrupt();
            }
        }
    }
}
