package com.example.contract

import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.view.View
import android.widget.Switch
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import com.example.contract.database.AppDatabase
import com.example.contract.utils.SessionManager
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

class SettingsActivity : AppCompatActivity() {

    private lateinit var switchDeadlineReminder: Switch
    private lateinit var switchCommentReminder: Switch
    private lateinit var btnEditRole: TextView

    private val sharedPreferencesName = "SettingsPrefs"
    private val deadlineReminderKey = "deadline_reminder"
    private val commentReminderKey = "comment_reminder"

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_settings)

        // Initialize views
        switchDeadlineReminder = findViewById(R.id.switchDeadlineReminder)
        switchCommentReminder = findViewById(R.id.switchCommentReminder)
        btnEditRole = findViewById(R.id.btnEditRole)
        
        // Make the TextView clickable and focusable
        btnEditRole.isClickable = true
        btnEditRole.isFocusable = true

        // Load saved preferences
        loadPreferences()

        // Set up click listeners
        switchDeadlineReminder.setOnCheckedChangeListener { _, isChecked ->
            savePreference(deadlineReminderKey, isChecked)
        }

        switchCommentReminder.setOnCheckedChangeListener { _, isChecked ->
            savePreference(commentReminderKey, isChecked)
        }

        // Check user permissions to show/hide role control button
        setupRoleControlVisibility()

        btnEditRole.setOnClickListener {
            // Navigate to Role Control screen
            val intent = Intent(this, RoleControlActivity::class.java)
            startActivity(intent)
        }
    
    }

    private fun setupRoleControlVisibility() {
        val sessionManager = SessionManager(this)
        if (!sessionManager.isLoggedIn) {
            btnEditRole.visibility = View.GONE
            return
        }

        // Get current user to check permissions
        val database = AppDatabase.getDatabase(applicationContext)
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val currentUserId = sessionManager.userId
                val currentUser = database.userDao().findById(currentUserId)

                if (currentUser != null) {
                    // Only show role control button if user has admin role or login is "admin"
                    val hasPermission = currentUser.role == "admin" || currentUser.login == "admin"

                    launch(Dispatchers.Main) {
                        btnEditRole.visibility = if (hasPermission) {
                            View.VISIBLE
                        } else {
                            View.GONE
                        }
                    }
                } else {
                    launch(Dispatchers.Main) {
                        btnEditRole.visibility = View.GONE
                    }
                }
            } catch (e: Exception) {
                e.printStackTrace()
                launch(Dispatchers.Main) {
                    btnEditRole.visibility = View.GONE
                }
            }
        }
    }

    private fun loadPreferences() {
        val sharedPref = getSharedPreferences(sharedPreferencesName, Context.MODE_PRIVATE)
        val deadlineReminderState = sharedPref.getBoolean(deadlineReminderKey, true) // Default to true
        val commentReminderState = sharedPref.getBoolean(commentReminderKey, true) // Default to true

        switchDeadlineReminder.isChecked = deadlineReminderState
        switchCommentReminder.isChecked = commentReminderState
    }

    private fun savePreference(key: String, value: Boolean) {
        val sharedPref = getSharedPreferences(sharedPreferencesName, Context.MODE_PRIVATE)
        with(sharedPref.edit()) {
            putBoolean(key, value)
            apply()
        }
    }
}