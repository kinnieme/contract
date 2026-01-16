package com.example.contract

import android.app.DatePickerDialog
import android.content.Intent
import android.os.Bundle
import android.widget.Button
import android.widget.TextView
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

class EditContractActivity : AppCompatActivity() {
    private lateinit var database: AppDatabase
    private lateinit var sessionManager: SessionManager
    private lateinit var editTitle: TextInputEditText
    private lateinit var editNumber: TextInputEditText
    private lateinit var editParties: TextInputEditText
    private lateinit var editDescription: TextInputEditText
    private lateinit var editDateEnd: TextInputEditText
    private lateinit var saveButton: Button
    
    private var contractId: Long = -1
    private var contract: Contract? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_edit_contract)

        // Инициализация базы данных и сессии
        database = AppDatabase.getDatabase(applicationContext)
        sessionManager = SessionManager(this)

        // Проверяем, авторизован ли пользователь
        if (!sessionManager.isLoggedIn) {
            val intent = Intent(this@EditContractActivity, LoginActivity::class.java)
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
                    // Only admin (by role or login) and manager roles can edit contracts, employees cannot
                    val hasPermission = currentUser.role == "admin" || currentUser.login == "admin" || currentUser.role == "manager"
                    
                    if (!hasPermission) {
                        launch(Dispatchers.Main) {
                            Toast.makeText(this@EditContractActivity, "Access denied. Only admin and manager can edit contracts.", Toast.LENGTH_LONG).show()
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

        // Получаем ID контракта из интента
        contractId = intent.getLongExtra("CONTRACT_ID", -1L)
        if (contractId == -1L) {
            // Если ID не передан, возвращаемся на главный экран
            Toast.makeText(this, "Contract ID not provided", Toast.LENGTH_SHORT).show()
            finish()
            return
        }

        // Инициализация элементов интерфейса
        initViews()

        // Загрузка деталей контракта для заполнения полей
        loadContractDetails()

        // Настройка обработчиков событий
        setupClickListeners()
    }

    private fun initViews() {
        editTitle = findViewById(R.id.editTitle)
        editNumber = findViewById(R.id.editNumber)
        editParties = findViewById(R.id.editParties)
        editDescription = findViewById(R.id.editDescription)
        editDateEnd = findViewById(R.id.editDateEnd)
        saveButton = findViewById(R.id.saveButton)
    }

    private fun loadContractDetails() {
        CoroutineScope(Dispatchers.IO).launch {
            try {
                contract = database.contractDao().findById(contractId)
                contract?.let { contract ->
                    launch(Dispatchers.Main) {
                        // Заполняем поля текущими значениями
                        editTitle.setText(contract.title)
                        editNumber.setText(contract.number)
                        editParties.setText(contract.parties)
                        editDescription.setText(contract.description)
                        editDateEnd.setText(contract.dateEnd)
                    }
                } ?: run {
                    launch(Dispatchers.Main) {
                        Toast.makeText(this@EditContractActivity, "Contract not found", Toast.LENGTH_SHORT).show()
                        finish()
                    }
                }
            } catch (e: Exception) {
                e.printStackTrace()
                launch(Dispatchers.Main) {
                    Toast.makeText(this@EditContractActivity, "Error loading contract: ${e.message}", Toast.LENGTH_LONG).show()
                    finish()
                }
            }
        }
    }

    private fun setupClickListeners() {
        // Обработчик для выбора даты
        editDateEnd.setOnFocusChangeListener { _, hasFocus ->
            if (hasFocus) {
                showDatePicker()
            }
        }

        // Also allow clicking to open date picker
        editDateEnd.setOnClickListener {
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
                
                val dateFormat = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault())
                val dateString = dateFormat.format(selectedDate.time)
                
                editDateEnd.setText(dateString)
            },
            year, month, day
        )

        datePickerDialog.show()
    }

    private fun saveContract() {
        val title = editTitle.text.toString().trim()
        val number = editNumber.text.toString().trim()
        val parties = editParties.text.toString().trim()
        val description = editDescription.text.toString().trim()
        val dateEnd = editDateEnd.text?.toString()?.trim() ?: ""

        // Validate empty fields
        if (title.isEmpty() || number.isEmpty() || parties.isEmpty() || description.isEmpty() || dateEnd.isEmpty()) {
            Toast.makeText(this, "Please fill in all fields", Toast.LENGTH_SHORT).show()
            return
        }

        // Sanitize inputs to prevent injection attacks
        val sanitizedTitle = title.replace("'", "''")
        val sanitizedNumber = number.replace("'", "''")
        val sanitizedParties = parties.replace("'", "''")
        val sanitizedDescription = description.replace("'", "''")
        
        CoroutineScope(Dispatchers.IO).launch {
            try {
                contract?.let { originalContract ->
                    // Check if the end date is in the past to set status accordingly
                    val currentDate = Date()
                    val dateFormat = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault())
                    val endDate = dateFormat.parse(dateEnd) ?: currentDate
                    val status = if (endDate.before(currentDate) && originalContract.status != "Terminated") {
                        "Expired"
                    } else {
                        originalContract.status // Keep the original status if not terminated
                    }
                    
                    val updatedContract = originalContract.copy(
                        title = sanitizedTitle,
                        number = sanitizedNumber,
                        parties = sanitizedParties,
                        description = sanitizedDescription,
                        dateEnd = dateEnd,
                        status = status,
                        updatedAt = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).format(Date())
                    )
                    
                    database.contractDao().update(updatedContract)
                    
                    launch(Dispatchers.Main) {
                        Toast.makeText(this@EditContractActivity, "Contract updated successfully", Toast.LENGTH_SHORT).show()
                        finish() // Close activity after saving
                    }
                } ?: run {
                    launch(Dispatchers.Main) {
                        Toast.makeText(this@EditContractActivity, "Contract not found", Toast.LENGTH_SHORT).show()
                    }
                }
            } catch (e: Exception) {
                e.printStackTrace()
                launch(Dispatchers.Main) {
                    Toast.makeText(this@EditContractActivity, "Error updating contract: ${e.message}", Toast.LENGTH_LONG).show()
                }
            }
        }
    }
}