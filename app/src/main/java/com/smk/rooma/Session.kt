package com.smk.rooma

import android.content.Context
import android.content.SharedPreferences

/**
 * Menyimpan sesi login (id pengguna) di SharedPreferences.
 */
object Session {
    private const val PREF = "rooma_session"
    private const val KEY_USER_ID = "user_id"

    private fun prefs(context: Context): SharedPreferences =
        context.getSharedPreferences(PREF, Context.MODE_PRIVATE)

    fun save(context: Context, userId: Long) {
        prefs(context).edit().putLong(KEY_USER_ID, userId).apply()
    }

    fun userId(context: Context): Long = prefs(context).getLong(KEY_USER_ID, 0L)

    fun isLoggedIn(context: Context): Boolean = userId(context) > 0L

    fun clear(context: Context) {
        prefs(context).edit().clear().apply()
    }
}
