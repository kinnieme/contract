package com.example.contract.utils

import android.content.Context
import com.example.contract.database.AppDatabase
import com.example.contract.SettingsActivity
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.*

class NotificationScheduler(private val context: Context) {
    private val notificationHelper = NotificationHelper(context)
    private val database = AppDatabase.getDatabase(context)
    private val sharedPreferencesName = "SettingsPrefs"
    private val deadlineReminderKey = "deadline_reminder"
    private val commentReminderKey = "comment_reminder"

    fun checkAndSendDeadlineNotifications() {
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val contracts = database.contractDao().getAll()
                val deadlineReminderEnabled = isDeadlineReminderEnabled()

                for (contract in contracts) {
                    val dateFormat = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault())
                    val endDate = dateFormat.parse(contract.dateEnd)
                    
                    if (endDate != null) {
                        val sevenDaysInMillis = 7 * 24 * 60 * 1000L // 7 days in milliseconds
                        val currentTime = System.currentTimeMillis()
                        
                        // Check if the contract expires within 7 days and deadline reminder is enabled
                        if (endDate.time - currentTime <= sevenDaysInMillis &&
                            endDate.time > currentTime &&
                            deadlineReminderEnabled) {
                            
                            val daysLeft = ((endDate.time - currentTime) / (24 * 60 * 1000L)).toInt()
                            val title = "Contract Expiring Soon"
                            val content = "Contract '${contract.title}' expires in $daysLeft days"
                            
                            notificationHelper.showDeadlineNotification(title, content)
                        }
                    }
                }
            } catch (e: Exception) {
                e.printStackTrace()
            }
        }
    }

    // Method to send comment notifications (would be called when a new comment is added)
    fun sendCommentNotification(commentContent: String, contractTitle: String, commentUserId: Long? = null) {
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val commentReminderEnabled = isCommentReminderEnabled()
                
                // Check if comment reminders are enabled in general
                if (commentReminderEnabled) {
                    val title = "New Comment"
                    val content = "New comment on contract '$contractTitle': $commentContent"
                    
                    notificationHelper.showCommentNotification(title, content)
                }
                
                // Also send notification to the user who made the comment, regardless of their settings
                if (commentUserId != null) {
                    val title = "Your Comment"
                    val content = "You commented on contract '$contractTitle': $commentContent"
                    
                    notificationHelper.showCommentNotification(title, content)
                }
            } catch (e: Exception) {
                e.printStackTrace()
            }
        }
    }
    
    // Helper methods to check if notifications are enabled
    private fun isDeadlineReminderEnabled(): Boolean {
        val sharedPref = context.getSharedPreferences(sharedPreferencesName, Context.MODE_PRIVATE)
        return sharedPref.getBoolean(deadlineReminderKey, true)
    }
    
    private fun isCommentReminderEnabled(): Boolean {
        val sharedPref = context.getSharedPreferences(sharedPreferencesName, Context.MODE_PRIVATE)
        return sharedPref.getBoolean(commentReminderKey, true)
    }
}