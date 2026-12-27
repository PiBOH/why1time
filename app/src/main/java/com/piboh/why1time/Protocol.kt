package com.piboh.why1time

import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/** Pure protocol and naming rules shared by the app. */
object Protocol {
    const val SOCKET_NAME = "why1time"
    const val VERSION = 1

    enum class AudioSource(val token: String) {
        AUTO("auto"),
        SYSTEM("system"),
        CALL("call"),
        MIC("mic");

        companion object {
            fun fromToken(token: String?): AudioSource =
                entries.firstOrNull { it.token == token } ?: AUTO
        }
    }

    data class Hello(val protocol: Int, val helperVersion: String)

    fun parseHello(line: String): Hello? {
        val parts = line.trim().split(Regex("\\s+"))
        if (parts.size < 3 || parts[0] != "HELLO") return null
        val protocol = parts[1].toIntOrNull() ?: return null
        return Hello(protocol, parts[2])
    }

    fun parseEvent(line: String): String? {
        val parts = line.trim().split(Regex("\\s+"))
        if (parts.size < 2 || parts[0] != "EVENT") return null
        return parts[1]
    }

    fun startVideoCommand(source: AudioSource, scale: Float): String {
        val clamped = scale.coerceIn(0.25f, 1f)
        return "START_VIDEO ${source.token} " + String.format(Locale.US, "%.2f", clamped)
    }

    fun startAudioCommand(source: AudioSource): String = "START_AUDIO ${source.token}"

    fun mediaFileName(extension: String, timeMs: Long): String {
        val stamp = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US).format(Date(timeMs))
        return "Why1Time_$stamp.$extension"
    }
}
