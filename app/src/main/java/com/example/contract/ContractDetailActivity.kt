package com.example.contract

import android.content.Intent
import android.os.Bundle
import android.widget.Button
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import com.example.contract.database.AppDatabase
import com.example.contract.models.Contract
import com.example.contract.utils.SessionManager
import com.example.contract.utils.NotificationScheduler
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.*

class ContractDetailActivity : AppCompatActivity() {
    private lateinit var database: AppDatabase
    private lateinit var sessionManager: SessionManager
    private lateinit var contractTitle: TextView
    private lateinit var editButton: Button
    private lateinit var partiesValue: TextView
    private lateinit var descriptionValue: TextView
    private lateinit var concludedValue: TextView
    private lateinit var expiresValue: TextView
    private lateinit var createdByValue: TextView
    private lateinit var statusValue: TextView
    private lateinit var commentButton: Button
    private lateinit var terminateButton: Button
    
    private var contractId: Long = -1

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_contract_detail)

        // Инициализация базы данных и сессии
        database = AppDatabase.getDatabase(applicationContext)
        sessionManager = SessionManager(this)

        // Проверяем, авторизован ли пользователь
        if (!sessionManager.isLoggedIn) {
            val intent = Intent(this@ContractDetailActivity, LoginActivity::class.java)
            startActivity(intent)
            finish()
            return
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

        // Настройка обработчиков событий
        setupClickListeners()

        // Загрузка деталей контракта
        loadContractDetails()
    }

    private fun initViews() {
        contractTitle = findViewById(R.id.contractTitle)
        editButton = findViewById(R.id.editButton)
        partiesValue = findViewById(R.id.partiesValue)
        descriptionValue = findViewById(R.id.descriptionValue)
        concludedValue = findViewById(R.id.concludedValue)
        expiresValue = findViewById(R.id.expiresValue)
        createdByValue = findViewById(R.id.createdByValue)
        statusValue = findViewById(R.id.statusValue)
        commentButton = findViewById(R.id.commentButton)
        terminateButton = findViewById(R.id.terminateButton)
    }

    private fun setupClickListeners() {
        editButton.setOnClickListener {
            // Переход на экран редактирования контракта
            val intent = Intent(this@ContractDetailActivity, EditContractActivity::class.java).apply {
                putExtra("CONTRACT_ID", contractId)
            }
            startActivity(intent)
        }
        commentButton.setOnClickListener {
            // Open DiscussionActivity with the contract ID
            val intent = Intent(this@ContractDetailActivity, DiscussionActivity::class.java).apply {
                putExtra("CONTRACT_ID", contractId)
            }
            startActivity(intent)
        }
  
         
        terminateButton.setOnClickListener {
            terminateContract()
        }
    }

    private fun loadContractDetails() {
        CoroutineScope(Dispatchers.IO).launch {
            try {
                var contract = database.contractDao().findById(contractId)
                if (contract != null) {
                    // Check if the contract has expired and update status if needed
                    val currentDate = Date()
                    val dateFormat = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault())
                    val endDate = dateFormat.parse(contract.dateEnd) ?: currentDate
                    
                    var updatedStatus = contract.status
                    if (endDate.before(currentDate) && contract.status != "Terminated") {
                        updatedStatus = "Expired"
                        // Update the status in the database
                        val updatedContract = contract.copy(status = updatedStatus)
                        database.contractDao().update(updatedContract)
                        contract = updatedContract // Update the local variable
                    }
                    
                    // Check for deadline notifications if the contract is still active
                    if (contract.status == "Current" || contract.status == "Recent") {
                        val notificationScheduler = NotificationScheduler(this@ContractDetailActivity)
                        notificationScheduler.checkAndSendDeadlineNotifications()
                    }
                    
                    launch(Dispatchers.Main) {
                        // Устанавливаем значения в элементы интерфейса
                        contractTitle.text = contract.title
                        partiesValue.text = contract.parties
                        descriptionValue.text = contract.description
                        concludedValue.text = contract.dateStart
                        expiresValue.text = contract.dateEnd
                        
                        // Получаем информацию о создателе (пользователе)
                        val user = database.userDao().findById(contract.createdBy)
                        val userName = user?.login ?: "Unknown User"
                        createdByValue.text = "$userName on ${contract.createdAt}"
                        
                        statusValue.text = updatedStatus
                        
                        // Устанавливаем цвет фона в зависимости от статуса
                        setStatusBackgroundColor(updatedStatus)
                        
                        // Hide terminate button if contract status is "Expired" or if user doesn't have permission
                        setupTerminateButtonVisibility(contract, updatedStatus)
                        
                        // Also check if edit button should be visible based on user role
                        setupEditButtonVisibility()
                    }
                } else {
                    // Если контракт не найден, возвращаемся на главный экран
                    launch(Dispatchers.Main) {
                        Toast.makeText(this@ContractDetailActivity, "Contract not found", Toast.LENGTH_SHORT).show()
                        finish()
                    }
                }
            } catch (e: Exception) {
                e.printStackTrace()
                launch(Dispatchers.Main) {
                    Toast.makeText(this@ContractDetailActivity, "Error loading contract: ${e.message}", Toast.LENGTH_LONG).show()
                    finish()
                }
            }
        }
    }

    private fun setupTerminateButtonVisibility(contract: Contract, status: String) {
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val currentUserId = sessionManager.userId
                val currentUser = database.userDao().findById(currentUserId)
                
                launch(Dispatchers.Main) {
                    if (currentUser != null) {
                        // Check if contract status is expired or terminated
                        val isExpired = status == "Expired"
                        val isTerminated = status == "Terminated"
                        
                        // Check if user has permission to see terminate button
                        // Only users with role "admin" or login "admin" can see the terminate button
                        val hasPermission = currentUser.role == "admin" || currentUser.login == "admin"
                        
                        // Hide terminate button if contract is expired, terminated OR user doesn't have permission
                        terminateButton.visibility = if (isExpired || isTerminated || !hasPermission) {
                            android.view.View.GONE
                        } else {
                            android.view.View.VISIBLE
                        }
                    }
                }
            } catch (e: Exception) {
                e.printStackTrace()
            }
        }
    }

    private fun setupEditButtonVisibility() {
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val currentUserId = sessionManager.userId
                val currentUser = database.userDao().findById(currentUserId)
                
                launch(Dispatchers.Main) {
                    if (currentUser != null) {
                        // Only admin (by role or login) and manager roles can edit contracts, employees cannot
                        val hasPermission = currentUser.role == "admin" || currentUser.login == "admin" || currentUser.role == "manager"
                        
                        // Hide edit button if user doesn't have permission
                        editButton.visibility = if (hasPermission) {
                            android.view.View.VISIBLE
                        } else {
                            android.view.View.GONE
                        }
                    }
                }
            } catch (e: Exception) {
                e.printStackTrace()
            }
        }
    }
 
    private fun setStatusBackgroundColor(status: String) {
        val drawableRes = when (status.lowercase()) {
            "current" -> R.drawable.status_current_background
            "expired" -> R.drawable.status_expired_background
            "terminated" -> R.drawable.status_terminated_background
            "recent" -> R.drawable.status_current_background // используем тот же цвет, что и для current
            else -> R.drawable.status_current_background // по умолчанию
        }
        statusValue.setBackgroundResource(drawableRes)
    }

    private fun terminateContract() {
        // Показываем диалог подтверждения
        AlertDialog.Builder(this)
            .setTitle("Расторжение контракта")
            .setMessage("Вы уверены, что хотите расторгнуть этот контракт?")
            .setPositiveButton("Да") { _, _ ->
                // Обновляем статус контракта на "Terminated" в базе данных
                CoroutineScope(Dispatchers.IO).launch {
                    try {
                        val contractDao = database.contractDao()
                        val contract = contractDao.findById(contractId)
                        if (contract != null) {
                            val updatedContract = contract.copy(status = "Terminated")
                            contractDao.update(updatedContract)
                            
                            // Обновляем интерфейс в основном потоке
                            launch(Dispatchers.Main) {
                                statusValue.text = "Terminated"
                                setStatusBackgroundColor("Terminated")
                                Toast.makeText(this@ContractDetailActivity, "Контракт расторгнут", Toast.LENGTH_SHORT).show()
                                
                                // Hide the terminate button since the contract is terminated
                                terminateButton.visibility = android.view.View.GONE
                            }
                        }
                    } catch (e: Exception) {
                        e.printStackTrace()
                        launch(Dispatchers.Main) {
                            Toast.makeText(this@ContractDetailActivity, "Ошибка при расторжении контракта", Toast.LENGTH_LONG).show()
                        }
                    }
                }
            }
            .setNegativeButton("Нет", null)
            .show()
    }
}
