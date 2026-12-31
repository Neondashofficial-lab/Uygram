package com.example.data

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.util.Log
import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileOutputStream
import java.util.UUID

private const val TAG = "UygramStorage"
const val MAX_AI_MEDIA_BYTES = 15 * 1024 * 1024

data class StoredChatMedia(
    val path: String,
    val mimeType: String,
)

class UygramStorage(context: Context) {
    private val appContext = context.applicationContext
    private val prefs = context.applicationContext.getSharedPreferences(
        UygramConstants.STORAGE_PREFS_NAME,
        Context.MODE_PRIVATE
    )
    private val mediaDirectory = File(appContext.filesDir, "chat-media")

    private val moshi: Moshi = Moshi.Builder()
        .addLast(KotlinJsonAdapterFactory())
        .build()

    private val adapter = moshi.adapter(UygramPersistedState::class.java)

    fun load(): UygramPersistedState? {
        return try {
            val raw = prefs.getString(UygramConstants.STORAGE_KEY_STATE, null) ?: return null
            val parsed = adapter.fromJson(raw)
            if (parsed?.currentUser == null) null else parsed
        } catch (e: Exception) {
            Log.e(TAG, "Failed to load persisted state", e)
            null
        }
    }

    fun save(state: UygramPersistedState) {
        try {
            val cleanMessages = state.messages.mapValues { (_, list) ->
                list.filterNot { it.isStreaming }
            }
            val json = adapter.toJson(state.copy(messages = cleanMessages))
            prefs.edit().putString(UygramConstants.STORAGE_KEY_STATE, json).apply()
        } catch (e: Exception) {
            Log.e(TAG, "Failed to save state", e)
        }
    }

    fun clear() {
        prefs.edit().remove(UygramConstants.STORAGE_KEY_STATE).apply()
        mediaDirectory.deleteRecursively()
    }

    fun importMedia(uri: Uri): StoredChatMedia {
        val resolver = appContext.contentResolver
        val mimeType = resolver.getType(uri)
            ?.substringBefore(';')
            ?.lowercase()
            ?: throw IllegalArgumentException("Не удалось определить формат файла.")

        return when {
            mimeType.startsWith("image/") -> importImage(uri)
            mimeType == "video/mp4" -> importVideo(uri)
            mimeType.startsWith("video/") ->
                throw IllegalArgumentException("Пока поддерживаются видео только в формате MP4.")
            else -> throw IllegalArgumentException("Можно отправить только фото или видео MP4.")
        }
    }

    fun readMedia(path: String): ByteArray {
        val file = File(path).canonicalFile
        require(file.parentFile == mediaDirectory.canonicalFile) {
            "Файл вложения недоступен."
        }
        require(file.isFile && file.length() in 1..MAX_AI_MEDIA_BYTES.toLong()) {
            "Файл вложения отсутствует или превышает лимит 15 МБ."
        }
        return file.readBytes()
    }

    fun deleteMedia(path: String) {
        val file = File(path).canonicalFile
        if (file.parentFile == mediaDirectory.canonicalFile) file.delete()
    }

    private fun importImage(uri: Uri): StoredChatMedia {
        val resolver = appContext.contentResolver
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        resolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, bounds) }
        require(bounds.outWidth > 0 && bounds.outHeight > 0) {
            "Не удалось открыть это изображение."
        }

        var sampleSize = 1
        while (maxOf(bounds.outWidth, bounds.outHeight) / sampleSize > 2048) {
            sampleSize *= 2
        }
        val options = BitmapFactory.Options().apply {
            inSampleSize = sampleSize
            inPreferredConfig = Bitmap.Config.RGB_565
        }
        val bitmap = resolver.openInputStream(uri)?.use {
            BitmapFactory.decodeStream(it, null, options)
        } ?: throw IllegalArgumentException("Не удалось открыть это изображение.")

        var resized = bitmap
        try {
            while (true) {
                val output = ByteArrayOutputStream()
                resized.compress(Bitmap.CompressFormat.JPEG, 82, output)
                val bytes = output.toByteArray()
                if (bytes.size <= MAX_AI_MEDIA_BYTES) {
                    return saveMedia(bytes, "jpg", "image/jpeg")
                }

                val nextWidth = (resized.width * 3 / 4).coerceAtLeast(1)
                val nextHeight = (resized.height * 3 / 4).coerceAtLeast(1)
                if (nextWidth == resized.width || nextHeight == resized.height) {
                    throw IllegalArgumentException("Изображение слишком большое для отправки.")
                }
                val smaller = Bitmap.createScaledBitmap(resized, nextWidth, nextHeight, true)
                if (resized !== bitmap) resized.recycle()
                resized = smaller
            }
        } finally {
            if (resized !== bitmap) resized.recycle()
            bitmap.recycle()
        }
    }

    private fun importVideo(uri: Uri): StoredChatMedia {
        val resolver = appContext.contentResolver
        resolver.openFileDescriptor(uri, "r")?.use { descriptor ->
            require(descriptor.statSize <= MAX_AI_MEDIA_BYTES) {
                "Видео должно быть меньше 15 МБ."
            }
        }
        val destination = newMediaFile("mp4")
        try {
            var totalBytes = 0L
            resolver.openInputStream(uri)?.use { input ->
                FileOutputStream(destination).use { output ->
                    val buffer = ByteArray(DEFAULT_BUFFER_SIZE)
                    while (true) {
                        val count = input.read(buffer)
                        if (count < 0) break
                        totalBytes += count
                        require(totalBytes <= MAX_AI_MEDIA_BYTES) {
                            "Видео должно быть меньше 15 МБ."
                        }
                        output.write(buffer, 0, count)
                    }
                }
            } ?: throw IllegalArgumentException("Не удалось открыть это видео.")
            require(totalBytes > 0) { "Видео пустое или недоступно." }
            return StoredChatMedia(destination.absolutePath, "video/mp4")
        } catch (e: Exception) {
            destination.delete()
            throw e
        }
    }

    private fun saveMedia(bytes: ByteArray, extension: String, mimeType: String): StoredChatMedia {
        val destination = newMediaFile(extension)
        destination.writeBytes(bytes)
        return StoredChatMedia(destination.absolutePath, mimeType)
    }

    private fun newMediaFile(extension: String): File {
        if (!mediaDirectory.exists() && !mediaDirectory.mkdirs()) {
            throw IllegalStateException("Не удалось сохранить вложение.")
        }
        return File(mediaDirectory, "${UUID.randomUUID()}.$extension")
    }
}
