package com.example.contract

import android.content.Intent
import android.os.Bundle
import androidx.appcompat.app.AppCompatActivity

/**
 * Activity that redirects to the main authentication screen.
 * This is a transitional activity that immediately forwards to MainActivity.
 */
class LoginActivity : AppCompatActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        
        // Redirect to MainActivity, which is now the main authentication screen
        val intent = Intent(this, MainActivity::class.java)
        startActivity(intent)
        finish()
    }
}