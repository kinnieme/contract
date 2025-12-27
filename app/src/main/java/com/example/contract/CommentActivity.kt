package com.example.contract

import android.os.Bundle
import androidx.appcompat.app.AppCompatActivity

class CommentActivity : AppCompatActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_comment) // временная разметка
        
        // Временно выводим сообщение, что экран комментариев не реализован
        finish() // Закрываем активность, так как она еще не реализована
    }
}