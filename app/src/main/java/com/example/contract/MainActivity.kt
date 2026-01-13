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

        // Инициализация базы данных и сессии
        database = AppDatabase.getDatabase(applicationContext)
        sessionManager = SessionManager(this)

        // Проверяем, авторизован ли пользователь
        if (sessionManager.isLoggedIn) {
            val intent = Intent(this, HomeActivity::class.java)
            startActivity(intent)
            finish()
            return
        }

        // Инициализация элементов интерфейса
        loginInput = findViewById(R.id.loginInput)
        passwordInput = findViewById(R.id.passwordInput)
        rememberMeCheckbox = findViewById(R.id.rememberMeCheckbox)
        loginButton = findViewById(R.id.loginButton)
        registerLink = findViewById(R.id.registerLink)
        forgotPasswordLink = findViewById(R.id.forgotPasswordLink)
        errorMessage = findViewById(R.id.errorMessage)

        // Настройка обработчиков событий
        setupClickListeners()
    }

    private fun setupClickListeners() {
        loginButton.setOnClickListener {
            loginUser()
        }

        registerLink.setOnClickListener {
            // Переход на экран регистрации
            val intent = Intent(this, RegisterActivity::class.java)
            startActivity(intent)
            finish()
        }

        forgotPasswordLink.setOnClickListener {
            // Пока что просто показываем сообщение, в будущем можно реализовать восстановление пароля
            Toast.makeText(this, "Password recovery feature not implemented yet", Toast.LENGTH_SHORT).show()
        }
    }

    private fun loginUser() {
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

        // Проверка существования пользователя с такими логином и паролем
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val user = database.userDao().findByLoginAndPassword(login, password)
                if (user != null) {
                    // Успешная авторизация - устанавливаем статус авторизованного пользователя и переходим к основному экрану
                    sessionManager.isLoggedIn = true
                    sessionManager.userId = user.userId // Store the user ID
                    sessionManager.isRememberMe = rememberMeCheckbox.isChecked // Store remember me preference
                    launch(Dispatchers.Main) {
                        Toast.makeText(this@MainActivity, "Login successful", Toast.LENGTH_SHORT).show()
                        val intent = Intent(this@MainActivity, HomeActivity::class.java)
                        startActivity(intent)
                        finish()
                    }
                } else {
                    // Неправильные учетные данные
                    launch(Dispatchers.Main) {
                        showErrorMessage("Incorrect login or password.")
                    }
                }
            } catch (e: Exception) {
                launch(Dispatchers.Main) {
                    showErrorMessage("Error occurred during login: ${e.message}")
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