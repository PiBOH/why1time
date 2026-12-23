package com.piboh.why1time

import android.content.Context
import android.content.SharedPreferences

/** Small SharedPreferences wrapper for user settings. */
class Prefs(context: Context) {
    private val sp: SharedPreferences =
        context.applicationContext.getSharedPreferences("why1time", Context.MODE_PRIVATE)

    var audioSource: Protocol.AudioSource
        get() = Protocol.AudioSource.fromToken(sp.getString(KEY_AUDIO_SOURCE, null))
        set(value) {
            sp.edit().putString(KEY_AUDIO_SOURCE, value.token).apply()
        }

    var videoScale: Float
        get() = sp.getFloat(KEY_VIDEO_SCALE, 1f).coerceIn(0.25f, 1f)
        set(value) {
            sp.edit().putFloat(KEY_VIDEO_SCALE, value.coerceIn(0.25f, 1f)).apply()
        }

    var bubbleEnabled: Boolean
        get() = sp.getBoolean(KEY_BUBBLE, false)
        set(value) {
            sp.edit().putBoolean(KEY_BUBBLE, value).apply()
        }

    fun registerListener(listener: SharedPreferences.OnSharedPreferenceChangeListener) {
        sp.registerOnSharedPreferenceChangeListener(listener)
    }

    fun unregisterListener(listener: SharedPreferences.OnSharedPreferenceChangeListener) {
        sp.unregisterOnSharedPreferenceChangeListener(listener)
    }

    companion object {
        const val KEY_AUDIO_SOURCE = "audio_source"
        const val KEY_VIDEO_SCALE = "video_scale"
        const val KEY_BUBBLE = "bubble_enabled"
    }
}
