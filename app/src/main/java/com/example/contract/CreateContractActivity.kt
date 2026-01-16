package com.example.contract

import android.app.DatePickerDialog
import android.content.Intent
import android.os.Bundle
import android.widget.Button
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.example.contract.database.AppDatabase
import com.example.contract.models.Contract
import com.example.contract.utils.SessionManager
import com.google.android.material.textfield.TextInputEditText
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.*

class CreateContractActivity : AppCompatActivity() {
    private lateinit var database: AppDatabase
    private lateinit var sessionManager: SessionManager
    private lateinit var titleInput: TextInputEditText
    private lateinit var numberInput: TextInputEditText
    private lateinit var partiesInput: TextInputEditText
    private lateinit var descriptionInput: TextInputEditText
    private lateinit var dateEndInput: TextInputEditText
    private lateinit var saveButton: Button

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_create_contract)

        // Инициализация базы данных и сессии
        database = AppDatabase.getDatabase(applicationContext)
        sessionManager = SessionManager(this)

        // Проверяем, авторизован ли пользователь
        if (!sessionManager.isLoggedIn) {
            val intent = Intent(this@CreateContractActivity, LoginActivity::class.java)
            startActivity(intent)
            finish()
            return
        }

        // Check user role permissions
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val currentUserId = sessionManager.userId
                val currentUser = database.userDao().findById(currentUserId)
                
                if (currentUser != null) {
                    // Only admin (by role or login) and manager roles can create contracts, employees cannot
                    val hasPermission = currentUser.role == "admin" || currentUser.login == "admin" || currentUser.role == "manager"
                    
                    if (!hasPermission) {
                        launch(Dispatchers.Main) {
                            Toast.makeText(this@CreateContractActivity, "Access denied. Only admin and manager can create contracts.", Toast.LENGTH_LONG).show()
                            finish()
                        }
                        return@launch
                    }
                } else {
                    launch(Dispatchers.Main) {
                        finish()
                    }
                    return@launch
                }
            } catch (e: Exception) {
                e.printStackTrace()
                launch(Dispatchers.Main) {
                    finish()
                }
            }
        }

        // Инициализация элементов интерфейса
        initViews()

        // Настройка обработчиков событий
        setupClickListeners()
    }

    private fun initViews() {
        titleInput = findViewById(R.id.titleInput)
        numberInput = findViewById(R.id.numberInput)
        partiesInput = findViewById(R.id.partiesInput)
        descriptionInput = findViewById(R.id.descriptionInput)
        dateEndInput = findViewById(R.id.dateEndInput)
        saveButton = findViewById(R.id.saveButton)
    }

    private fun setupClickListeners() {
        // Обработчик для поля ввода даты окончания
        dateEndInput.setOnClickListener {
            showDatePicker()
        }

        // Обработчик для кнопки сохранения
        saveButton.setOnClickListener {
            saveContract()
        }
    }

    private fun showDatePicker() {
        val calendar = Calendar.getInstance()
        val year = calendar.get(Calendar.YEAR)
        val month = calendar.get(Calendar.MONTH)
        val day = calendar.get(Calendar.DAY_OF_MONTH)

        val datePickerDialog = DatePickerDialog(
            this,
            { _, selectedYear, selectedMonth, selectedDay ->
                val selectedDate = Calendar.getInstance()
                selectedDate.set(selectedYear, selectedMonth, selectedDay)

                // Проверяем, что выбранная дата не раньше текущей даты
                val currentDate = Calendar.getInstance()
                if (selectedDate.before(currentDate)) {
                    Toast.makeText(this, "Cannot select a past date", Toast.LENGTH_SHORT).show()
                } else {
                    // Форматируем дату и устанавливаем в поле ввода
                    val dateFormat = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault())
                    val formattedDate = dateFormat.format(selectedDate.time)
                    dateEndInput.setText(formattedDate)
                }
            },
            year, month, day
        )

        // Устанавливаем минимальную дату на сегодня
        datePickerDialog.datePicker.minDate = calendar.timeInMillis
        datePickerDialog.show()
    }

    private fun saveContract() {
        val title = titleInput.text.toString().trim()
        val number = numberInput.text.toString().trim()
        val parties = partiesInput.text.toString().trim()
        val description = descriptionInput.text.toString().trim()
        val dateEnd = dateEndInput.text.toString().trim()

        // Validate required fields
        if (title.isEmpty() || number.isEmpty() || parties.isEmpty() || description.isEmpty() || dateEnd.isEmpty()) {
            Toast.makeText(this, "Please fill in all required fields", Toast.LENGTH_SHORT).show()
            return
        }

        // Sanitize inputs to prevent injection attacks
        val sanitizedTitle = title.replace("'", "''")
        val sanitizedNumber = number.replace("'", "''")
        val sanitizedParties = parties.replace("'", "''")
        val sanitizedDescription = description.replace("'", "''")
        
        // Get current user ID from SessionManager
        val userId = sessionManager.userId
        if (userId == -1L) {
            Toast.makeText(this, "User not found", Toast.LENGTH_SHORT).show()
            return
        }

        // Create new contract with automatic field filling
        val newContract = Contract(
            title = sanitizedTitle,
            number = sanitizedNumber,
            parties = sanitizedParties,
            description = sanitizedDescription,
            status = "Current", // Automatically set status to "Current"
            dateStart = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).format(Date()), // Current date
            dateEnd = dateEnd,
            createdBy = userId, // Current user's ID
            createdAt = SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.getDefault()).format(Date()), // Current date and time
            updatedAt = SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.getDefault()).format(Date()) // Current date and time
        )

        // Save contract to database
        CoroutineScope(Dispatchers.IO).launch {
            try {
                database.contractDao().insert(newContract)
                
                launch(Dispatchers.Main) {
                    Toast.makeText(this@CreateContractActivity, "Contract saved successfully", Toast.LENGTH_SHORT).show()
                    
                    // Navigate to home page after saving
                    val intent = Intent(this@CreateContractActivity, HomeActivity::class.java)
                    startActivity(intent)
                    finish()
                }
            } catch (e: Exception) {
                launch(Dispatchers.Main) {
                    Toast.makeText(this@CreateContractActivity, "Error saving contract: ${e.message}", Toast.LENGTH_LONG).show()
                }
                e.printStackTrace()
            }
        }
    }
}
