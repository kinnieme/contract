package com.example.contract

import android.content.Intent
import android.os.Bundle
import android.widget.Button
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.example.contract.adapter.ContractAdapter
import com.example.contract.database.AppDatabase
import com.example.contract.utils.SessionManager
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

class HomeActivity : AppCompatActivity() {
    private lateinit var database: AppDatabase
    private lateinit var sessionManager: SessionManager
    private lateinit var contractRecyclerView: RecyclerView
    private lateinit var contractAdapter: ContractAdapter
    private lateinit var contractListTitle: TextView
    private lateinit var searchInput: com.google.android.material.textfield.TextInputEditText
    private lateinit var filterButton: Button
    private lateinit var recentButton: Button
    private lateinit var currentButton: Button
    private lateinit var expiredButton: Button
    private lateinit var terminatedButton: Button
    private lateinit var exitButton: Button
    private lateinit var settingsButton: Button
    private lateinit var newContractButton: Button

    private var currentFilter = "Recent" // по умолчанию показываем последние контракты
    private var searchQuery = ""


    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_home)

        // Инициализация базы данных и сессии
        database = AppDatabase.getDatabase(applicationContext)
        sessionManager = SessionManager(this)

        // Проверяем, авторизован ли пользователь
        if (!sessionManager.isLoggedIn) {
            val intent = Intent(this@HomeActivity, LoginActivity::class.java)
            startActivity(intent)
            finish()
            return
        }

        // Инициализация элементов интерфейса
        initViews()
 
        // Инициализация RecyclerView
        initRecyclerView()
 
        // Настройка обработчиков событий
        setupClickListeners()
 
        // Check user role to determine if new contract button should be visible
        checkUserPermissions()
 
        // Устанавливаем начальный фильтр "Recent" и загружаем контракты
        contractListTitle.text = "${currentFilter} Contracts"
        loadContracts()
    }

    private fun initViews() {
        contractRecyclerView = findViewById(R.id.contractRecyclerView)
        contractListTitle = findViewById(R.id.contractListTitle)
        searchInput = findViewById(R.id.searchInput)
        filterButton = findViewById(R.id.filterButton)
        recentButton = findViewById(R.id.recentButton)
        currentButton = findViewById(R.id.currentButton)
        expiredButton = findViewById(R.id.expiredButton)
        terminatedButton = findViewById(R.id.terminatedButton)
        exitButton = findViewById(R.id.exitButton)
        settingsButton = findViewById(R.id.settingsButton)
        newContractButton = findViewById(R.id.newContractButton)
        
        // Настройка поля поиска
        searchInput.setOnKeyListener { _, _, event ->
            if (event.action == android.view.KeyEvent.ACTION_DOWN &&
                event.keyCode == android.view.KeyEvent.KEYCODE_ENTER) {
                searchQuery = searchInput.text.toString()
                loadContracts()
                return@setOnKeyListener true
            }
            false
        }
    }

    private fun initRecyclerView() {
        contractAdapter = ContractAdapter { contract ->
            // Обработчик клика по контракту - открываем экран деталей
            val intent = Intent(this, ContractDetailActivity::class.java)
            intent.putExtra("CONTRACT_ID", contract.id)
            startActivity(intent)
        }
        contractRecyclerView.layoutManager = LinearLayoutManager(this)
        contractRecyclerView.adapter = contractAdapter
    }

    private fun setupClickListeners() {
        // Обработчики для кнопок фильтрации по статусу
        recentButton.setOnClickListener {
            filterContracts("Recent")
        }
        currentButton.setOnClickListener {
            filterContracts("Current")
        }
        expiredButton.setOnClickListener {
            filterContracts("Expired")
        }
        terminatedButton.setOnClickListener {
            filterContracts("Terminated")
        }

        // Обработчики для нижнего меню
        exitButton.setOnClickListener {
            // Выход из аккаунта - устанавливаем статус неавторизованного пользователя
            // If remember me was not checked, clear the entire session; otherwise just log out
            if (!sessionManager.isRememberMe) {
                sessionManager.clearSession()
            } else {
                sessionManager.logout()
            }
            val intent = Intent(this, LoginActivity::class.java)
            intent.flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
            startActivity(intent)
            finish()
        }

        settingsButton.setOnClickListener {
            // Переход на страницу настроек
            val intent = Intent(this, SettingsActivity::class.java)
            startActivity(intent)
        }

        newContractButton.setOnClickListener {
            // Переход на страницу создания нового контракта
            val intent = Intent(this, CreateContractActivity::class.java)
            startActivity(intent)
        }

        filterButton.setOnClickListener {
            // Пока что просто показываем функцию фильтрации
            // В будущем можно реализовать расширенные фильтры
        }
    }

    private fun filterContracts(status: String) {
        currentFilter = status
        contractListTitle.text = "${status} Contracts"
        loadContracts()
    }

    private fun loadContracts() {
        CoroutineScope(Dispatchers.IO).launch {
            try {
                var contracts = when (currentFilter) {
                    "All" -> database.contractDao().getAll()
                    "Recent" -> database.contractDao().getAll().sortedByDescending { it.createdAt } // Сортируем по дате создания (самые свежие вверху)
                    else -> database.contractDao().getAll().filter { it.status == currentFilter }
                }
                
                // Применяем поисковый фильтр, если есть поисковый запрос
                if (searchQuery.isNotEmpty()) {
                    contracts = contracts.filter { contract ->
                        contract.title.contains(searchQuery, ignoreCase = true) ||
                        contract.description.contains(searchQuery, ignoreCase = true) ||
                        contract.number.contains(searchQuery, ignoreCase = true)
                    }
                }
                
                launch(Dispatchers.Main) {
                    contractAdapter.updateContracts(contracts)
                }
            } catch (e: Exception) {
                e.printStackTrace()
            }
        }
    }

    private fun checkUserPermissions() {
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val currentUserId = sessionManager.userId
                val currentUser = database.userDao().findById(currentUserId)
                
                if (currentUser != null) {
                    // Only admin (by role or login) and manager roles can create contracts, employees cannot
                    val hasPermission = currentUser.role == "admin" || currentUser.login == "admin" || currentUser.role == "manager"
                    
                    launch(Dispatchers.Main) {
                        // Hide the new contract button if user doesn't have permission
                        newContractButton.visibility = if (hasPermission) {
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
}