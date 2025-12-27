package com.example.contract

import android.content.Intent
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import androidx.appcompat.app.AppCompatActivity
import com.example.contract.utils.SessionManager

class LoadingActivity : AppCompatActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_loading)

        // Задержка 3 секунды перед проверкой авторизации
        Handler(Looper.getMainLooper()).postDelayed({
            checkAuthorization()
        }, 3000) // 3000 миллисекунд = 3 секунды
    }

    private fun checkAuthorization() {
        val sessionManager = SessionManager(this)
        val isLoggedIn = sessionManager.isLoggedIn
        val isRememberMe = sessionManager.isRememberMe

        // If user is logged in OR remember me was checked, redirect to HomeActivity
        // If user is not logged in and remember me was not checked, redirect to MainActivity
        val intent = if (isLoggedIn || isRememberMe) {
            // If remember me was checked but user is not logged in, log them in automatically
            if (!isLoggedIn && isRememberMe) {
                sessionManager.isLoggedIn = true
            }
            Intent(this, HomeActivity::class.java)
        } else {
            Intent(this, MainActivity::class.java) // MainActivity теперь является экраном входа/регистрации
        }

        startActivity(intent)
        finish() // Закрываем LoadingActivity, чтобы пользователь не мог вернуться к нему
    }
}