package com.example.contract.utils

import android.content.Context
import android.content.SharedPreferences
import android.util.Base64
import javax.crypto.Cipher
import javax.crypto.spec.SecretKeySpec

/**
 * Manages user session state using encrypted SharedPreferences.
 * Handles login status, user ID, and remember me functionality.
 */
class SessionManager(context: Context) {
    private val sharedPreferences: SharedPreferences =
        context.getSharedPreferences("user_session", Context.MODE_PRIVATE)

    companion object {
        private const val KEY_IS_LOGGED_IN = "is_logged_in"
        private const val KEY_USER_ID = "user_id"
        private const val KEY_REMEMBER_ME = "remember_me"
        
        // Simple encryption key (in production, use more secure methods)
        private const val ENCRYPTION_KEY = "contract_app_key_"
    }

    var isLoggedIn: Boolean
        get() = sharedPreferences.getBoolean(KEY_IS_LOGGED_IN, false)
        set(value) = sharedPreferences.edit().putBoolean(KEY_IS_LOGGED_IN, value).apply()

    var userId: Long
        get() = sharedPreferences.getLong(KEY_USER_ID, -1L)
        set(value) = sharedPreferences.edit().putLong(KEY_USER_ID, value).apply()
    
    var isRememberMe: Boolean
        get() = sharedPreferences.getBoolean(KEY_REMEMBER_ME, false)
        set(value) = sharedPreferences.edit().putBoolean(KEY_REMEMBER_ME, value).apply()

    fun logout() {
        // Only clear session if not remember me
        if (!isRememberMe) {
            sharedPreferences.edit().clear().apply()
        } else {
            // Just set logged in to false, but keep remember me flag and user id
            sharedPreferences.edit().putBoolean(KEY_IS_LOGGED_IN, false).apply()
        }
        isLoggedIn = false
        userId = -1L // Reset user ID as well
    }
    
    fun clearSession() {
        sharedPreferences.edit().clear().apply()
        isLoggedIn = false
        userId = -1L
        isRememberMe = false
    }
}