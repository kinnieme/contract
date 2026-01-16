package com.example.contract

import android.content.Intent
import android.os.Bundle
import android.text.TextUtils
import android.view.View
import android.widget.Button
import android.widget.CheckBox
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.example.contract.database.AppDatabase
import com.example.contract.models.User
import com.example.contract.utils.SessionManager
import com.google.android.material.textfield.TextInputEditText
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

/**
 * Main authentication activity that handles user login and registration redirection.
 * This serves as the primary entry point for the application after the initial redirect.
 */

class MainActivity : AppCompatActivity() {
    private lateinit var database: AppDatabase
    private lateinit var sessionManager: SessionManager
    private lateinit var loginInput: TextInputEditText
    private lateinit var passwordInput: TextInputEditText
    private lateinit var rememberMeCheckbox: CheckBox
    private lateinit var loginButton: Button
    private lateinit var registerLink: TextView
    private lateinit var forgotPasswordLink: TextView
    private lateinit var errorMessage: TextView

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_login)

        // Initialize database and session manager
        database = AppDatabase.getDatabase(applicationContext)
        sessionManager = SessionManager(this)

        // Check if user is already logged in
        if (sessionManager.isLoggedIn) {
            navigateToHome()
            return
        }

        // Initialize UI components
        initializeViews()

        // Setup event listeners
        setupClickListeners()
    }

    /**
     * Initializes all UI components by finding them in the layout
     */
    private fun initializeViews() {
        loginInput = findViewById(R.id.loginInput)
        passwordInput = findViewById(R.id.passwordInput)
        rememberMeCheckbox = findViewById(R.id.rememberMeCheckbox)
        loginButton = findViewById(R.id.loginButton)
        registerLink = findViewById(R.id.registerLink)
        forgotPasswordLink = findViewById(R.id.forgotPasswordLink)
        errorMessage = findViewById(R.id.errorMessage)
    }

    private fun setupClickListeners() {
        loginButton.setOnClickListener {
            loginUser()
        }

        registerLink.setOnClickListener {
            // Navigate to registration screen
            val intent = Intent(this, RegisterActivity::class.java)
            startActivity(intent)
            finish()
        }

        forgotPasswordLink.setOnClickListener {
            // Show message for now, password recovery can be implemented later
            Toast.makeText(this, "Password recovery feature not implemented yet", Toast.LENGTH_SHORT).show()
        }
    }

    /**
     * Navigates to the home activity
     */
    private fun navigateToHome() {
        val intent = Intent(this, HomeActivity::class.java)
        startActivity(intent)
        finish()
    }

    private fun loginUser() {
        val login = loginInput.text.toString().trim()
        val password = passwordInput.text.toString().trim()

        if (TextUtils.isEmpty(login) || TextUtils.isEmpty(password)) {
            showErrorMessage("Please fill in all fields")
            return
        }

        // Validate login length (minimum 4 characters)
        if (login.length < 4) {
            showErrorMessage("Login must be at least 4 characters long")
            return
        }

        // Validate password length (minimum 6 characters)
        if (password.length < 6) {
            showErrorMessage("Password must be at least 6 characters long")
            return
        }

        // Sanitize inputs to prevent SQL injection
        val sanitizedLogin = login.replace("'", "''")
        
        // Check if user exists with provided credentials
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val user = database.userDao().findByLoginAndPassword(sanitizedLogin, password)
                if (user != null) {
                    // Successful login - set authenticated user status and navigate to main screen
                    sessionManager.isLoggedIn = true
                    sessionManager.userId = user.userId // Store the user ID
                    sessionManager.isRememberMe = rememberMeCheckbox.isChecked // Store remember me preference
                    launch(Dispatchers.Main) {
                        Toast.makeText(this@MainActivity, "Login successful", Toast.LENGTH_SHORT).show()
                        navigateToHome()
                    }
                } else {
                    // Invalid credentials
                    launch(Dispatchers.Main) {
                        showErrorMessage("Incorrect login or password.")
                    }
                }
            } catch (e: Exception) {
                launch(Dispatchers.Main) {
                    showErrorMessage("Error occurred during login: ${e.message}")
                    e.printStackTrace() // For debugging
                }
            }
        }
    }

    private fun showErrorMessage(message: String) {
        runOnUiThread {
            errorMessage.text = message
            errorMessage.visibility = View.VISIBLE
        }
    }
}