package com.piboh.why1time

import android.content.Context
import android.net.LocalSocket
import android.net.LocalSocketAddress
import android.net.Uri
import android.util.Log
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import java.io.BufferedReader
import java.io.FileDescriptor
import java.io.IOException
import java.io.InputStreamReader
import java.io.OutputStream
import java.util.concurrent.atomic.AtomicBoolean

/**
 * Abstract Unix socket client for the UID 1000 helper. One connection at a
 * time; reconnect every 500 ms. All capture files are created in MediaStore by
 * the app and the file descriptor is passed to the helper with the command.
 */
object HelperClient {
    private const val TAG = "Why1Time"

    enum class Connection { CONNECTING, CONNECTED, MISMATCH }
    enum class CaptureMode { NONE, VIDEO, AUDIO }

    sealed interface Notice {
        data class ScreenshotSaved(val bytes: Long) : Notice
        data class VideoSaved(val durationMs: Long) : Notice
        data class AudioSaved(val durationMs: Long) : Notice
        data class Error(val code: String) : Notice
    }

    data class State(
        val connection: Connection = Connection.CONNECTING,
        val helperVersion: String? = null,
        val helperProtocol: Int = 0,
        val capture: CaptureMode = CaptureMode.NONE,
        val starting: CaptureMode = CaptureMode.NONE,
        val screenshotBusy: Boolean = false,
        val notice: Notice? = null,
    )

    sealed interface Event {
        data object RecentsLongPress : Event
        data object ScreenOff : Event
    }

    private val _state = MutableStateFlow(State())
    val state: StateFlow<State> = _state.asStateFlow()

    private val _events = MutableSharedFlow<Event>(extraBufferCapacity = 8)
    val events: SharedFlow<Event> = _events.asSharedFlow()

    private val started = AtomicBoolean(false)
    private val lock = Any()

    @Volatile
    private var appContext: Context? = null

    @Volatile
    private var socket: LocalSocket? = null

    @Volatile
    private var out: OutputStream? = null

    private var pendingShot: Uri? = null
    private var pendingVideo: Uri? = null
    private var pendingAudio: Uri? = null

    fun init(context: Context) {
        appContext = context.applicationContext
    }

    fun start() {
        if (appContext == null) return
        if (started.compareAndSet(false, true)) {
            Thread(this::connectLoop, "why1time-helper-client").apply {
                isDaemon = true
                start()
            }
        }
    }

    fun requestScreenshot(): Boolean {
        val ctx = appContext ?: return false
        val cur = _state.value
        if (cur.connection != Connection.CONNECTED ||
            cur.capture == CaptureMode.VIDEO ||
            cur.screenshotBusy
        ) {
            return false
        }
        _state.update { it.copy(screenshotBusy = true, notice = null) }
        Thread({
            var pending: CaptureStore.Pending? = null
            try {
                pending = CaptureStore.createPending(ctx, CaptureStore.Kind.IMAGE)
                synchronized(lock) { pendingShot = pending.uri }
                if (!sendWithFd("SCREENSHOT", pending.pfd.fileDescriptor)) {
                    throw IOException("socket write failed")
                }
            } catch (e: Throwable) {
                Log.i(TAG, "SHOT_REQ_ERR $e")
                val p = pending
                synchronized(lock) {
                    if (p != null && pendingShot == p.uri) pendingShot = null
                }
                p?.let {
                    try { it.pfd.close() } catch (_: IOException) {
                    }
                    CaptureStore.discard(ctx, it.uri)
                }
                _state.update {
                    it.copy(screenshotBusy = false, notice = Notice.Error("screenshot"))
                }
            } finally {
                try { pending?.pfd?.close() } catch (_: IOException) {
                }
            }
        }, "why1time-shot-req").start()
        return true
    }

    fun startVideo(source: Protocol.AudioSource, scale: Float): Boolean {
        val ctx = appContext ?: return false
        val cur = _state.value
        if (cur.connection != Connection.CONNECTED ||
            cur.capture != CaptureMode.NONE ||
            cur.starting != CaptureMode.NONE
        ) {
            return false
        }
        _state.update { it.copy(starting = CaptureMode.VIDEO, notice = null) }
        Thread({
            var pending: CaptureStore.Pending? = null
            try {
                pending = CaptureStore.createPending(ctx, CaptureStore.Kind.VIDEO)
                synchronized(lock) { pendingVideo = pending.uri }
                if (!sendWithFd(Protocol.startVideoCommand(source, scale), pending.pfd.fileDescriptor)) {
                    throw IOException("socket write failed")
                }
            } catch (e: Throwable) {
                Log.i(TAG, "VIDEO_REQ_ERR $e")
                val p = pending
                synchronized(lock) {
                    if (p != null && pendingVideo == p.uri) pendingVideo = null
                }
                p?.let {
                    try { it.pfd.close() } catch (_: IOException) {
                    }
                    CaptureStore.discard(ctx, it.uri)
                }
                _state.update {
                    it.copy(starting = CaptureMode.NONE, notice = Notice.Error("video_start"))
                }
            } finally {
                try { pending?.pfd?.close() } catch (_: IOException) {
                }
            }
        }, "why1time-video-req").start()
        return true
    }

    fun stopVideo(): Boolean = sendLine("STOP_VIDEO")

    fun startAudio(source: Protocol.AudioSource): Boolean {
        val ctx = appContext ?: return false
        val cur = _state.value
        if (cur.connection != Connection.CONNECTED ||
            cur.capture != CaptureMode.NONE ||
            cur.starting != CaptureMode.NONE
        ) {
            return false
        }
        _state.update { it.copy(starting = CaptureMode.AUDIO, notice = null) }
        Thread({
            var pending: CaptureStore.Pending? = null
            try {
                pending = CaptureStore.createPending(ctx, CaptureStore.Kind.AUDIO)
                synchronized(lock) { pendingAudio = pending.uri }
                if (!sendWithFd(Protocol.startAudioCommand(source), pending.pfd.fileDescriptor)) {
                    throw IOException("socket write failed")
                }
            } catch (e: Throwable) {
                Log.i(TAG, "AUDIO_REQ_ERR $e")
                val p = pending
                synchronized(lock) {
                    if (p != null && pendingAudio == p.uri) pendingAudio = null
                }
                p?.let {
                    try { it.pfd.close() } catch (_: IOException) {
                    }
                    CaptureStore.discard(ctx, it.uri)
                }
                _state.update {
                    it.copy(starting = CaptureMode.NONE, notice = Notice.Error("audio_start"))
                }
            } finally {
                try { pending?.pfd?.close() } catch (_: IOException) {
                }
            }
        }, "why1time-audio-req").start()
        return true
    }

    fun stopAudio(): Boolean = sendLine("STOP_AUDIO")

    fun stopAll(): Boolean = sendLine("STOP_ALL")

    private fun connectLoop() {
        while (true) {
            var s: LocalSocket? = null
            try {
                s = LocalSocket()
                s.connect(LocalSocketAddress(Protocol.SOCKET_NAME))
                synchronized(lock) {
                    socket = s
                    out = s.getOutputStream()
                }
                _state.update {
                    it.copy(
                        connection = Connection.CONNECTING,
                        helperVersion = null,
                        helperProtocol = 0,
                        notice = null,
                    )
                }
                val reader = BufferedReader(InputStreamReader(s.inputStream, Charsets.UTF_8))
                while (true) {
                    val line = reader.readLine() ?: break
                    handleLine(line)
                }
            } catch (e: IOException) {
                // Helper not up yet or connection dropped: retry below.
            } catch (e: Throwable) {
                Log.i(TAG, "CLIENT_ERR $e")
            } finally {
                synchronized(lock) {
                    if (socket === s) {
                        socket = null
                        out = null
                    }
                }
                try { s?.close() } catch (_: IOException) {
                }
                dropPending()
                _state.update { State(connection = Connection.CONNECTING) }
            }
            try {
                Thread.sleep(500)
            } catch (_: InterruptedException) {
                return
            }
        }
    }

    private fun handleLine(raw: String) {
        val line = raw.trim()
        Log.i(TAG, "RECV $line")
        if (line.startsWith("HELLO")) {
            val hello = Protocol.parseHello(line) ?: return
            if (hello.protocol != Protocol.VERSION) {
                _state.update {
                    it.copy(
                        connection = Connection.MISMATCH,
                        helperVersion = hello.helperVersion,
                        helperProtocol = hello.protocol,
                    )
                }
                val s = synchronized(lock) { socket }
                try { s?.close() } catch (_: IOException) {
                }
                return
            }
            _state.update {
                it.copy(
                    connection = Connection.CONNECTED,
                    helperVersion = hello.helperVersion,
                    helperProtocol = hello.protocol,
                )
            }
            return
        }
        Protocol.parseEvent(line)?.let { event ->
            when (event) {
                "RECENTS_LONG_PRESS" -> _events.tryEmit(Event.RecentsLongPress)
                "SCREEN_OFF" -> _events.tryEmit(Event.ScreenOff)
            }
            return
        }
        val parts = line.split(Regex("\\s+"))
        when (parts[0]) {
            "PONG", "STOPPING" -> Unit
            "SCREENSHOT_OK" -> {
                val bytes = parts.getOrNull(1)?.toLongOrNull() ?: 0L
                val uri = synchronized(lock) {
                    val u = pendingShot
                    pendingShot = null
                    u
                }
                finalizeUri(uri)
                _state.update {
                    it.copy(screenshotBusy = false, notice = Notice.ScreenshotSaved(bytes))
                }
            }
            "VIDEO_STARTED" -> _state.update {
                it.copy(starting = CaptureMode.NONE, capture = CaptureMode.VIDEO, notice = null)
            }
            "VIDEO_SAVED" -> {
                val ms = parts.getOrNull(1)?.toLongOrNull() ?: 0L
                val uri = synchronized(lock) {
                    val u = pendingVideo
                    pendingVideo = null
                    u
                }
                finalizeUri(uri)
                _state.update {
                    it.copy(
                        capture = CaptureMode.NONE,
                        starting = CaptureMode.NONE,
                        notice = Notice.VideoSaved(ms),
                    )
                }
            }
            "AUDIO_STARTED" -> _state.update {
                it.copy(starting = CaptureMode.NONE, capture = CaptureMode.AUDIO, notice = null)
            }
            "AUDIO_SAVED" -> {
                val ms = parts.getOrNull(1)?.toLongOrNull() ?: 0L
                val uri = synchronized(lock) {
                    val u = pendingAudio
                    pendingAudio = null
                    u
                }
                finalizeUri(uri)
                _state.update {
                    it.copy(
                        capture = CaptureMode.NONE,
                        starting = CaptureMode.NONE,
                        notice = Notice.AudioSaved(ms),
                    )
                }
            }
            "STOPPED" -> _state.update {
                it.copy(
                    capture = CaptureMode.NONE,
                    starting = CaptureMode.NONE,
                    screenshotBusy = false,
                    notice = null,
                )
            }
            "ERROR" -> handleError(parts.getOrNull(1) ?: "unknown")
        }
    }

    private fun handleError(code: String) {
        when {
            code.startsWith("screenshot") -> {
                discardPending { pendingShot.also { pendingShot = null } }
                _state.update {
                    it.copy(screenshotBusy = false, notice = Notice.Error(code))
                }
            }
            code.startsWith("video") -> {
                discardPending { pendingVideo.also { pendingVideo = null } }
                _state.update {
                    it.copy(
                        capture = CaptureMode.NONE,
                        starting = CaptureMode.NONE,
                        notice = Notice.Error(code),
                    )
                }
            }
            code.startsWith("audio") -> {
                discardPending { pendingAudio.also { pendingAudio = null } }
                _state.update {
                    it.copy(
                        capture = CaptureMode.NONE,
                        starting = CaptureMode.NONE,
                        notice = Notice.Error(code),
                    )
                }
            }
            code == "busy" -> {
                val starting = _state.value.starting
                discardPending {
                    when (starting) {
                        CaptureMode.VIDEO -> pendingVideo.also { pendingVideo = null }
                        CaptureMode.AUDIO -> pendingAudio.also { pendingAudio = null }
                        CaptureMode.NONE -> null
                    }
                }
                _state.update {
                    it.copy(starting = CaptureMode.NONE, notice = Notice.Error(code))
                }
            }
            else -> _state.update { it.copy(notice = Notice.Error(code)) }
        }
    }

    private fun finalizeUri(uri: Uri?) {
        val ctx = appContext ?: return
        if (uri != null) CaptureStore.finalize(ctx, uri)
    }

    private fun discardPending(pick: () -> Uri?) {
        val ctx = appContext ?: return
        val uri = synchronized(lock) { pick() }
        if (uri != null) CaptureStore.discard(ctx, uri)
    }

    private fun dropPending() {
        val ctx = appContext ?: return
        val uris = synchronized(lock) {
            val list = listOfNotNull(pendingShot, pendingVideo, pendingAudio)
            pendingShot = null
            pendingVideo = null
            pendingAudio = null
            list
        }
        for (uri in uris) CaptureStore.discard(ctx, uri)
    }

    private fun sendLine(line: String): Boolean {
        synchronized(lock) {
            val stream = out ?: return false
            return try {
                stream.write((line + "\n").toByteArray(Charsets.UTF_8))
                stream.flush()
                true
            } catch (e: IOException) {
                Log.i(TAG, "SEND_ERR $e")
                false
            }
        }
    }

    private fun sendWithFd(line: String, fd: FileDescriptor): Boolean {
        synchronized(lock) {
            val s = socket ?: return false
            val stream = out ?: return false
            return try {
                s.setFileDescriptorsForSend(arrayOf(fd))
                stream.write((line + "\n").toByteArray(Charsets.UTF_8))
                stream.flush()
                s.setFileDescriptorsForSend(emptyArray())
                true
            } catch (e: IOException) {
                Log.i(TAG, "SEND_FD_ERR $e")
                try { s.setFileDescriptorsForSend(emptyArray()) } catch (_: IOException) {
                }
                false
            }
        }
    }
}
