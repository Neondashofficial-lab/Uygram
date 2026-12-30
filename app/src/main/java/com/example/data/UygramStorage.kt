package com.example.data

import android.content.Context
import android.util.Log
import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory

private const val TAG = "UygramStorage"

class UygramStorage(context: Context) {
    private val prefs = context.applicationContext.getSharedPreferences(
        UygramConstants.STORAGE_PREFS_NAME,
        Context.MODE_PRIVATE
    )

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
    }
}
