package com.example.contract

import android.content.Intent
import android.os.Bundle
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.example.contract.adapter.UserAdapter
import com.example.contract.database.AppDatabase
import com.example.contract.models.User
import com.example.contract.utils.SessionManager
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

class RoleControlActivity : AppCompatActivity() {
    private lateinit var database: AppDatabase
    private lateinit var sessionManager: SessionManager
    private lateinit var usersRecyclerView: RecyclerView
    private lateinit var userAdapter: UserAdapter

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_role_control)

        // Initialize database and session
        database = AppDatabase.getDatabase(applicationContext)
        sessionManager = SessionManager(this)

        // Check if user is logged in and is admin
        if (!sessionManager.isLoggedIn) {
            val intent = Intent(this, LoginActivity::class.java)
            startActivity(intent)
            finish()
            return
        }

        // Get current user to check if they are admin
        val currentUserId = sessionManager.userId
        if (currentUserId == -1L) {
            Toast.makeText(this, "User not found", Toast.LENGTH_SHORT).show()
            finish()
            return
        }

        CoroutineScope(Dispatchers.IO).launch {
            try {
                val currentUser = database.userDao().findById(currentUserId)
                if (currentUser == null || (currentUser.login != "admin" && currentUser.role != "admin")) {
                    launch(Dispatchers.Main) {
                        Toast.makeText(this@RoleControlActivity, "Access denied. Only users with admin role can access this screen.", Toast.LENGTH_LONG).show()
                        finish()
                    }
                    return@launch
                }

                // Load all users except admin
                val allUsers = database.userDao().getAll()
                val filteredUsers = allUsers.filter { it.login != "admin" }

                launch(Dispatchers.Main) {
                    setupRecyclerView(filteredUsers)
                }
            } catch (e: Exception) {
                launch(Dispatchers.Main) {
                    Toast.makeText(this@RoleControlActivity, "Error loading users: ${e.message}", Toast.LENGTH_LONG).show()
                }
            }
        }
    }

    private fun setupRecyclerView(users: List<User>) {
        usersRecyclerView = findViewById(R.id.usersRecyclerView)
        userAdapter = UserAdapter(users.toMutableList()) { user ->
            showRoleSelectionDialog(user)
        }
        usersRecyclerView.layoutManager = LinearLayoutManager(this)
        usersRecyclerView.adapter = userAdapter
    }

    private fun showRoleSelectionDialog(user: User) {
        val roles = arrayOf("admin", "manager", "employee")
        val currentRoleIndex = when (user.role.lowercase()) {
            "admin" -> 0
            "manager" -> 1
            else -> 2 // default to employee
        }

        AlertDialog.Builder(this)
            .setTitle("Select Role for ${user.login}")
            .setSingleChoiceItems(roles, currentRoleIndex) { dialog, which ->
                val selectedRole = roles[which]
                updateRole(user, selectedRole)
                dialog.dismiss()
            }
            .setNegativeButton("Cancel", null)
            .show()
    }

    private fun updateRole(user: User, newRole: String) {
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val updatedUser = user.copy(role = newRole)
                database.userDao().update(updatedUser)

                // Update the UI
                launch(Dispatchers.Main) {
                    val updatedUsers = database.userDao().getAll().filter { it.login != "admin" }
                    userAdapter.updateUsers(updatedUsers)
                    Toast.makeText(this@RoleControlActivity, "Role updated successfully", Toast.LENGTH_SHORT).show()
                }
            } catch (e: Exception) {
                launch(Dispatchers.Main) {
                    Toast.makeText(this@RoleControlActivity, "Error updating role: ${e.message}", Toast.LENGTH_LONG).show()
                }
            }
        }
    }
}