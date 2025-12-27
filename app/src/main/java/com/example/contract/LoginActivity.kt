package com.example.contract

import android.content.Intent
import android.os.Bundle
import androidx.appcompat.app.AppCompatActivity

class LoginActivity : AppCompatActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        
        // Перенаправляем на MainActivity, который теперь является основным экраном аутентификации
        val intent = Intent(this, MainActivity::class.java)
        startActivity(intent)
        finish()
    }
}