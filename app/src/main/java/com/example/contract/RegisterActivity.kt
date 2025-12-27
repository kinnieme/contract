package com.example.contract

import android.content.Intent
import android.os.Bundle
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

class RegisterActivity : AppCompatActivity() {
    private lateinit var database: AppDatabase
    private lateinit var sessionManager: SessionManager
    private lateinit var loginInput: TextInputEditText
    private lateinit var passwordInput: TextInputEditText
    private lateinit var rememberMeCheckbox: CheckBox
    private lateinit var createAccountButton: Button
    private lateinit var loginLink: TextView
    private lateinit var errorMessage: TextView

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_register)

        // Инициализация базы данных и сессии
        database = AppDatabase.getDatabase(applicationContext)
        sessionManager = SessionManager(this)

        // Инициализация элементов интерфейса
        loginInput = findViewById(R.id.loginInput)
        passwordInput = findViewById(R.id.passwordInput)
        rememberMeCheckbox = findViewById(R.id.rememberMeCheckbox)
        createAccountButton = findViewById(R.id.createAccountButton)
        loginLink = findViewById(R.id.loginLink)
        errorMessage = findViewById(R.id.errorMessage)

        // Настройка обработчиков событий
        setupClickListeners()
    }

    private fun setupClickListeners() {
        createAccountButton.setOnClickListener {
            registerUser()
        }

        loginLink.setOnClickListener {
            // Переход на экран авторизации
            val intent = Intent(this, LoginActivity::class.java)
            startActivity(intent)
            finish()
        }
    }

    private fun registerUser() {
        val login = loginInput.text.toString().trim()
        val password = passwordInput.text.toString().trim()

        if (login.isEmpty() || password.isEmpty()) {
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

        // Проверка существования пользователя с таким логином
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val existingUser = database.userDao().findByLogin(login)
                if (existingUser != null) {
                    launch(Dispatchers.Main) {
                        showErrorMessage("An account with this login already exists.")
                    }
                } else {
                    // Создание нового пользователя
                    // If the user is trying to register as 'admin', we should prevent this or assign a default role
                    val userRole = if (login.lowercase() == "admin") "employee" else "employee" // Default role for all new users
                    val newUser = User(
                        login = login,
                        password = password,
                        role = userRole
                    )
                    val userId = database.userDao().insert(newUser)
                    
                    // Успешная регистрация - устанавливаем статус авторизованного пользователя и переходим на домашнюю страницу
                    sessionManager.isLoggedIn = true
                    sessionManager.userId = userId // Store the user ID
                    sessionManager.isRememberMe = rememberMeCheckbox.isChecked // Store remember me preference
                    launch(Dispatchers.Main) {
                        if (userId > 0) {
                            Toast.makeText(this@RegisterActivity, "Account created successfully", Toast.LENGTH_SHORT).show()
                            val intent = Intent(this@RegisterActivity, HomeActivity::class.java)
                            startActivity(intent)
                            finish()
                        } else {
                            showErrorMessage("Failed to create account")
                        }
                    }
                }
            } catch (e: Exception) {
                launch(Dispatchers.Main) {
                    showErrorMessage("Error occurred during registration: ${e.message}")
                    e.printStackTrace() // Для отладки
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