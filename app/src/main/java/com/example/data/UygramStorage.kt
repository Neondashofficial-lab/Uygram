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

    fun load(userId: String): UygramPersistedState? {
        return try {
            val key = stateKey(userId)
            var raw = prefs.getString(key, null)
            var migratedLegacyState = false
            if (raw == null && !prefs.getBoolean(LEGACY_STATE_MIGRATED, false)) {
                raw = prefs.getString(UygramConstants.STORAGE_KEY_STATE, null)
                if (raw != null) {
                    migratedLegacyState = true
                    prefs.edit().putBoolean(LEGACY_STATE_MIGRATED, true).apply()
                }
            }
            raw ?: return null
            val parsed = adapter.fromJson(raw)
            if (parsed?.currentUser == null) {
                null
            } else if (migratedLegacyState) {
                parsed.copy(
                    currentUser = parsed.currentUser.copy(
                        premium = false,
                        stars = 0,
                        gifts = emptyList(),
                    )
                )
            } else {
                parsed
            }
        } catch (e: Exception) {
            Log.e(TAG, "Failed to load persisted state", e)
            null
        }
    }

    fun save(userId: String, state: UygramPersistedState) {
        try {
            val cleanMessages = state.messages.mapValues { (_, list) ->
                list.filterNot { it.isStreaming }
            }
            val json = adapter.toJson(state.copy(messages = cleanMessages))
            prefs.edit().putString(stateKey(userId), json).apply()
        } catch (e: Exception) {
            Log.e(TAG, "Failed to save state", e)
        }
    }

    fun clear(userId: String) {
        prefs.edit().remove(stateKey(userId)).apply()
    }

    private fun stateKey(userId: String): String = "${UygramConstants.STORAGE_KEY_STATE}_$userId"

    private companion object {
        const val LEGACY_STATE_MIGRATED = "legacy_state_migrated"
    }
}
