package com.piboh.why1time.helper;

import android.media.MediaRecorder;
import android.net.Credentials;
import android.net.LocalServerSocket;
import android.net.LocalSocket;
import android.os.Handler;
import android.os.IBinder;
import android.os.Looper;
import android.os.Process;
import android.os.SystemClock;
import android.view.InputChannel;
import android.view.InputMonitor;

import java.io.FileDescriptor;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.lang.reflect.Method;
import java.nio.charset.StandardCharsets;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * Why1Time helper. Runs as UID 1000 (AID_SYSTEM) in app_process, serves the
 * abstract Unix socket to the app and mirrors the display into secure virtual
 * displays on request.
 */
public final class Main {
    private static final String SOCKET_NAME = "why1time";
    private static final int PROTOCOL = 1;
    private static final String APP_PACKAGE = "com.piboh.why1time";

    private static final Object WRITE_LOCK = new Object();
    private static final Object SESSION_LOCK = new Object();
    private static final Object SHOT_LOCK = new Object();

    private static volatile LocalSocket client;
    private static volatile OutputStream clientOut;
    private static volatile DisplayUtils.Spec displaySpec;
    private static volatile boolean shotBusy;
    private static volatile VideoSession sVideo;
    private static volatile AudioSession sAudio;
    private static volatile Object sWatcher;

    private static final ExecutorService CAPTURE = Executors.newSingleThreadExecutor(r -> {
        Thread t = new Thread(r, "why1time-capture");
        t.setDaemon(true);
        return t;
    });

    public static void main(String[] args) {
        int code = 1;
        try {
            code = run(args);
        } catch (Throwable t) {
            Logs.i("FATAL " + t);
            t.printStackTrace(System.out);
        }
        Logs.i("HELPER_EXIT " + code);
        System.exit(code);
    }

    private static int run(String[] args) throws Exception {
        String cmd = args.length > 0 ? args[0] : "";
        if (!"serve".equals(cmd)) {
            System.out.println("usage: Main serve");
            return 2;
        }
        if (Process.myUid() != 1000) {
            Logs.i("HELPER_BAD_UID " + Process.myUid());
            return 3;
        }
        if (Looper.myLooper() == null) {
            Looper.prepareMainLooper();
        }
        Looper looper = Looper.myLooper();
        displaySpec = DisplayUtils.detectDisplay();
        Logs.i("HELPER_START version=" + BuildInfo.VERSION + " protocol=" + PROTOCOL
                + " uid=" + Process.myUid() + " pid=" + Process.myPid()
                + " display=" + displaySpec.width + "x" + displaySpec.height
                + "@" + displaySpec.dpi);

        Class<?> imClass = Class.forName("android.hardware.input.InputManagerGlobal");
        Object im = imClass.getMethod("getInstance").invoke(null);
        Object monitorObject = imClass.getMethod("monitorGestureInput", String.class, int.class)
                .invoke(im, "why1time", 0);
        InputMonitor monitor = (InputMonitor) monitorObject;
        InputChannel channel = monitor.getInputChannel();
        Method pilfer = monitorObject.getClass().getMethod("pilferPointers");
        sWatcher = new TouchWatcher(
                channel, looper, monitorObject, pilfer, displaySpec.width, displaySpec.height,
                () -> {
                    Logs.i("EVENT RECENTS_LONG_PRESS");
                    sendLine("EVENT RECENTS_LONG_PRESS");
                });
        Logs.i("MONITOR_READY");

        final LocalServerSocket server = new LocalServerSocket(SOCKET_NAME);
        Logs.i("SOCKET_READY " + server.getLocalSocketAddress().getName());
        Thread acceptor = new Thread(() -> acceptLoop(server), "why1time-accept");
        acceptor.setDaemon(true);
        acceptor.start();

        Thread powerPoller = new Thread(Main::powerLoop, "why1time-power");
        powerPoller.setDaemon(true);
        powerPoller.start();

        Looper.loop();
        return 0;
    }

    private static void acceptLoop(LocalServerSocket server) {
        while (true) {
            LocalSocket conn = null;
            try {
                conn = server.accept();
                if (conn == null) {
                    continue;
                }
                Credentials cred = conn.getPeerCredentials();
                int uid = cred.getUid();
                int userId = uid / 100000;
                int pkgUid = packageUid(APP_PACKAGE, userId);
                if (uid < 10000 || pkgUid != uid) {
                    Logs.i("PEER_REJECTED uid=" + uid + " pkgUid=" + pkgUid);
                    try {
                        conn.close();
                    } catch (IOException ignored) {
                    }
                    continue;
                }
                Logs.i("PEER_ACCEPTED uid=" + uid + " pid=" + cred.getPid());
                synchronized (WRITE_LOCK) {
                    client = conn;
                    clientOut = conn.getOutputStream();
                }
                sendLine("HELLO " + PROTOCOL + " " + BuildInfo.VERSION);
                readLoop(conn);
                Logs.i("PEER_CLOSED");
                synchronized (WRITE_LOCK) {
                    if (client == conn) {
                        client = null;
                        clientOut = null;
                    }
                }
                stopActiveSessions();
            } catch (Throwable t) {
                Logs.i("ACCEPT_ERR " + t);
            } finally {
                if (conn != null) {
                    try {
                        conn.close();
                    } catch (IOException ignored) {
                    }
                }
            }
        }
    }

    private static void readLoop(LocalSocket conn) throws IOException {
        InputStream in = conn.getInputStream();
        byte[] buf = new byte[4096];
        StringBuilder sb = new StringBuilder();
        FileDescriptor[] pendingFds = null;
        while (true) {
            int n = in.read(buf);
            if (n < 0) {
                return;
            }
            FileDescriptor[] fds = conn.getAncillaryFileDescriptors();
            if (fds != null && fds.length > 0) {
                pendingFds = fds;
            }
            sb.append(new String(buf, 0, n, StandardCharsets.UTF_8));
            int nl;
            while ((nl = sb.indexOf("\n")) >= 0) {
                String line = sb.substring(0, nl).trim();
                sb.delete(0, nl + 1);
                FileDescriptor[] useFds = pendingFds;
                pendingFds = null;
                if (!line.isEmpty() && !handleCommand(line, useFds)) {
                    return;
                }
            }
        }
    }

    private static boolean handleCommand(String line, FileDescriptor[] fds) {
        Logs.i("CMD " + line + " fds=" + (fds == null ? 0 : fds.length));
        try {
            if ("PING".equals(line)) {
                sendLine("PONG");
                return true;
            }
            if ("SCREENSHOT".equals(line)) {
                if (fds == null || fds.length == 0) {
                    sendLine("ERROR no_fd");
                    return true;
                }
                final FileDescriptor fd = fds[0];
                synchronized (SHOT_LOCK) {
                    if (sVideo != null || shotBusy) {
                        AudioSession.closeFd(fd);
                        sendLine("ERROR busy");
                        return true;
                    }
                    shotBusy = true;
                }
                CAPTURE.execute(() -> captureScreenshot(fd));
                return true;
            }
            if (line.startsWith("START_VIDEO")) {
                return startVideo(line, fds);
            }
            if ("STOP_VIDEO".equals(line)) {
                VideoSession video = sVideo;
                if (video == null) {
                    sendLine("ERROR no_video");
                } else {
                    video.requestStop();
                }
                return true;
            }
            if (line.startsWith("START_AUDIO")) {
                return startAudio(line, fds);
            }
            if ("STOP_AUDIO".equals(line)) {
                AudioSession audio = sAudio;
                if (audio == null) {
                    sendLine("ERROR no_audio");
                } else {
                    audio.requestStop();
                }
                return true;
            }
            if ("STOP_ALL".equals(line)) {
                boolean any = false;
                synchronized (SESSION_LOCK) {
                    if (sVideo != null) {
                        sVideo.requestStop();
                        any = true;
                    }
                    if (sAudio != null) {
                        sAudio.requestStop();
                        any = true;
                    }
                }
                sendLine(any ? "STOPPING" : "STOPPED");
                return true;
            }
            sendLine("ERROR unknown");
            return false;
        } catch (Throwable t) {
            Logs.i("CMD_ERR " + t);
            return false;
        }
    }

    private static void captureScreenshot(FileDescriptor fd) {
        try {
            byte[] png = DisplayUtils.capturePng(displaySpec);
            try (FileOutputStream out = new FileOutputStream(fd)) {
                out.write(png);
            }
            Logs.i("SCREENSHOT_OK bytes=" + png.length);
            sendLine("SCREENSHOT_OK " + png.length);
        } catch (Throwable t) {
            Logs.i("SCREENSHOT_ERR " + t);
            AudioSession.closeFd(fd);
            sendLine("ERROR screenshot");
        } finally {
            synchronized (SHOT_LOCK) {
                shotBusy = false;
            }
        }
    }

    private static boolean startVideo(String line, FileDescriptor[] fds) {
        if (fds == null || fds.length == 0) {
            sendLine("ERROR no_fd");
            return true;
        }
        final FileDescriptor fd = fds[0];
        String[] parts = line.split("\\s+");
        int source = parseSource(parts.length > 1 ? parts[1] : "");
        float scale = 1f;
        if (parts.length > 2) {
            try {
                scale = Float.parseFloat(parts[2]);
            } catch (NumberFormatException e) {
                source = Integer.MIN_VALUE;
            }
        }
        if (source == Integer.MIN_VALUE) {
            AudioSession.closeFd(fd);
            sendLine("ERROR bad_source");
            return false;
        }
        final VideoSession session;
        synchronized (SESSION_LOCK) {
            synchronized (SHOT_LOCK) {
                if (shotBusy) {
                    AudioSession.closeFd(fd);
                    sendLine("ERROR busy");
                    return true;
                }
            }
            if (sVideo != null || sAudio != null) {
                AudioSession.closeFd(fd);
                sendLine("ERROR busy");
                return true;
            }
            session = new VideoSession(source, scale, fd, displaySpec, new VideoSession.Listener() {
                private boolean started;

                @Override
                public void onStarted(boolean hasAudio) {
                    started = true;
                    Logs.i("VIDEO_STARTED audio=" + hasAudio);
                    sendLine("VIDEO_STARTED" + (hasAudio ? "" : " noaudio"));
                }

                @Override
                public void onFinished(boolean ok, long durationMs, String error) {
                    synchronized (SESSION_LOCK) {
                        sVideo = null;
                    }
                    if (!started) {
                        Logs.i("VIDEO_START_FAILED " + error);
                        sendLine("ERROR video_start");
                    } else if (ok) {
                        Logs.i("VIDEO_SAVED ms=" + durationMs);
                        sendLine("VIDEO_SAVED " + durationMs);
                    } else {
                        Logs.i("VIDEO_FAILED " + error);
                        sendLine("ERROR video");
                    }
                }
            });
            sVideo = session;
        }
        session.start();
        return true;
    }

    private static boolean startAudio(String line, FileDescriptor[] fds) {
        if (fds == null || fds.length == 0) {
            sendLine("ERROR no_fd");
            return true;
        }
        final FileDescriptor fd = fds[0];
        String[] parts = line.split("\\s+");
        final int source = parseSource(parts.length > 1 ? parts[1] : "");
        if (source == Integer.MIN_VALUE || source == AudioInput.SOURCE_NONE) {
            AudioSession.closeFd(fd);
            sendLine("ERROR bad_source");
            return false;
        }
        final AudioSession session;
        synchronized (SESSION_LOCK) {
            if (sVideo != null || sAudio != null) {
                AudioSession.closeFd(fd);
                sendLine("ERROR busy");
                return true;
            }
            session = new AudioSession(source, fd, new AudioSession.Listener() {
                private boolean started;

                @Override
                public void onStarted() {
                    started = true;
                    Logs.i("AUDIO_STARTED source=" + source);
                    sendLine("AUDIO_STARTED");
                }

                @Override
                public void onFinished(boolean ok, long durationMs, String error) {
                    synchronized (SESSION_LOCK) {
                        sAudio = null;
                    }
                    if (!started) {
                        Logs.i("AUDIO_START_FAILED " + error);
                        sendLine("ERROR audio_start");
                    } else if (ok) {
                        Logs.i("AUDIO_SAVED ms=" + durationMs);
                        sendLine("AUDIO_SAVED " + durationMs);
                    } else {
                        Logs.i("AUDIO_FAILED " + error);
                        sendLine("ERROR audio");
                    }
                }
            });
            sAudio = session;
        }
        session.start();
        return true;
    }

    private static int parseSource(String token) {
        switch (token) {
            case "auto":
                return AudioInput.SOURCE_AUTO;
            case "system":
                return MediaRecorder.AudioSource.REMOTE_SUBMIX;
            case "call":
                return MediaRecorder.AudioSource.VOICE_CALL;
            case "mic":
                return MediaRecorder.AudioSource.MIC;
            case "voice_comm":
                return MediaRecorder.AudioSource.VOICE_COMMUNICATION;
            case "none":
                return AudioInput.SOURCE_NONE;
            default:
                return Integer.MIN_VALUE;
        }
    }

    private static void stopActiveSessions() {
        synchronized (SESSION_LOCK) {
            if (sVideo != null) {
                sVideo.requestStop();
            }
            if (sAudio != null) {
                sAudio.requestStop();
            }
        }
    }

    private static void powerLoop() {
        Boolean last = null;
        while (true) {
            SystemClock.sleep(500L);
            Boolean interactive = screenInteractive();
            if (interactive == null) {
                SystemClock.sleep(4500L);
                continue;
            }
            if (last != null && last && !interactive) {
                Logs.i("SCREEN_OFF");
                stopActiveSessions();
                sendLine("EVENT SCREEN_OFF");
            }
            last = interactive;
        }
    }

    private static boolean sendLine(String line) {
        synchronized (WRITE_LOCK) {
            OutputStream out = clientOut;
            if (out == null) {
                return false;
            }
            try {
                out.write((line + "\n").getBytes(StandardCharsets.UTF_8));
                out.flush();
                return true;
            } catch (IOException e) {
                Logs.i("SEND_ERR " + e);
                return false;
            }
        }
    }

    /** Resolves the UID of APP_PACKAGE for a user; fail closed on any error. */
    private static int packageUid(String packageName, int userId) {
        try {
            Class<?> activityThread = Class.forName("android.app.ActivityThread");
            Object ipm = activityThread.getMethod("getPackageManager").invoke(null);
            if (ipm == null) {
                return -1;
            }
            for (Method m : ipm.getClass().getMethods()) {
                if (!"getPackageUid".equals(m.getName()) || m.getParameterCount() != 3) {
                    continue;
                }
                Class<?>[] types = m.getParameterTypes();
                if (types[0] != String.class || types[2] != int.class) {
                    continue;
                }
                Object flags;
                if (types[1] == long.class) {
                    flags = Long.valueOf(0L);
                } else if (types[1] == int.class) {
                    flags = Integer.valueOf(0);
                } else {
                    continue;
                }
                Object result = m.invoke(ipm, packageName, flags, userId);
                if (result instanceof Integer) {
                    return (Integer) result;
                }
            }
        } catch (Throwable t) {
            Logs.i("PKG_UID_ERR " + t);
        }
        return -1;
    }

    private static Boolean screenInteractive() {
        try {
            Class<?> serviceManager = Class.forName("android.os.ServiceManager");
            IBinder binder = (IBinder) serviceManager
                    .getMethod("getService", String.class)
                    .invoke(null, "power");
            if (binder == null) {
                return null;
            }
            Class<?> stub = Class.forName("android.os.IPowerManager$Stub");
            Object powerManager = stub.getMethod("asInterface", IBinder.class)
                    .invoke(null, binder);
            Method isInteractive = Class.forName("android.os.IPowerManager")
                    .getMethod("isInteractive");
            return (Boolean) isInteractive.invoke(powerManager);
        } catch (Throwable t) {
            Logs.i("POWER_ERR " + t);
            return null;
        }
    }
}
