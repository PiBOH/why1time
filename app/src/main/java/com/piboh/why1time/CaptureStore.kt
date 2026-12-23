package com.piboh.why1time

import android.content.ContentUris
import android.content.ContentValues
import android.content.Context
import android.net.Uri
import android.os.Environment
import android.os.ParcelFileDescriptor
import android.provider.MediaStore

/** Creates, finalizes and lists Why1Time entries in MediaStore. */
object CaptureStore {
    enum class Kind(val ext: String, val mime: String) {
        IMAGE("png", "image/png"),
        VIDEO("mp4", "video/mp4"),
        AUDIO("m4a", "audio/mp4")
    }

    data class Pending(val uri: Uri, val pfd: ParcelFileDescriptor)

    data class Recent(val name: String, val kind: Kind, val timeMs: Long)

    fun collection(kind: Kind): Uri = when (kind) {
        Kind.IMAGE -> MediaStore.Images.Media.getContentUri(MediaStore.VOLUME_EXTERNAL_PRIMARY)
        Kind.VIDEO -> MediaStore.Video.Media.getContentUri(MediaStore.VOLUME_EXTERNAL_PRIMARY)
        Kind.AUDIO -> MediaStore.Audio.Media.getContentUri(MediaStore.VOLUME_EXTERNAL_PRIMARY)
    }

    fun relativePath(kind: Kind): String = when (kind) {
        Kind.IMAGE -> Environment.DIRECTORY_PICTURES + "/Why1Time"
        Kind.VIDEO -> Environment.DIRECTORY_MOVIES + "/Why1Time"
        Kind.AUDIO -> Environment.DIRECTORY_MUSIC + "/Why1Time"
    }

    fun createPending(
        context: Context,
        kind: Kind,
        nowMs: Long = System.currentTimeMillis(),
    ): Pending {
        val resolver = context.contentResolver
        val values = ContentValues().apply {
            put(MediaStore.MediaColumns.DISPLAY_NAME, Protocol.mediaFileName(kind.ext, nowMs))
            put(MediaStore.MediaColumns.MIME_TYPE, kind.mime)
            put(MediaStore.MediaColumns.RELATIVE_PATH, relativePath(kind))
            put(MediaStore.MediaColumns.IS_PENDING, 1)
        }
        val uri = resolver.insert(collection(kind), values)
            ?: throw IllegalStateException("MediaStore insert failed")
        val pfd = resolver.openFileDescriptor(uri, "w")
        if (pfd == null) {
            resolver.delete(uri, null, null)
            throw IllegalStateException("MediaStore open failed")
        }
        return Pending(uri, pfd)
    }

    fun finalize(context: Context, uri: Uri): Boolean {
        val values = ContentValues().apply { put(MediaStore.MediaColumns.IS_PENDING, 0) }
        return try {
            context.contentResolver.update(uri, values, null, null) > 0
        } catch (_: Throwable) {
            false
        }
    }

    fun discard(context: Context, uri: Uri) {
        try {
            context.contentResolver.delete(uri, null, null)
        } catch (_: Throwable) {
            // The pending row is invisible to the user; nothing else to clean up.
        }
    }

    fun recent(context: Context, limit: Int = 12): List<Recent> {
        val out = ArrayList<Recent>()
        val projection = arrayOf(
            MediaStore.MediaColumns._ID,
            MediaStore.MediaColumns.DISPLAY_NAME,
            MediaStore.MediaColumns.DATE_ADDED,
        )
        for (kind in Kind.entries) {
            try {
                val selection = "${MediaStore.MediaColumns.RELATIVE_PATH} LIKE ?"
                val args = arrayOf(relativePath(kind) + "%")
                context.contentResolver.query(
                    collection(kind),
                    projection,
                    selection,
                    args,
                    "${MediaStore.MediaColumns.DATE_ADDED} DESC",
                )?.use { cursor ->
                    val idIdx = cursor.getColumnIndexOrThrow(MediaStore.MediaColumns._ID)
                    val nameIdx = cursor.getColumnIndexOrThrow(MediaStore.MediaColumns.DISPLAY_NAME)
                    val dateIdx = cursor.getColumnIndexOrThrow(MediaStore.MediaColumns.DATE_ADDED)
                    var read = 0
                    while (cursor.moveToNext() && read < limit) {
                        val name = cursor.getString(nameIdx) ?: continue
                        val timeMs = cursor.getLong(dateIdx) * 1000L
                        val uri = ContentUris.withAppendedId(collection(kind), cursor.getLong(idIdx))
                        if (uri != Uri.EMPTY) {
                            out.add(Recent(name, kind, timeMs))
                            read++
                        }
                    }
                }
            } catch (_: Throwable) {
                // A missing or restricted collection simply contributes no rows.
            }
        }
        return out.sortedByDescending { it.timeMs }.take(limit)
    }
}
