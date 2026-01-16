package com.example.contract

import android.content.Intent
import android.os.Bundle
import android.view.KeyEvent
import android.view.View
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

/**
 * Home activity that displays the list of contracts with filtering and search capabilities.
 * This is the main dashboard screen after successful authentication.
 */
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

    private var currentFilter = "Recent" // By default, show the most recent contracts
    private var searchQuery = ""

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_home)

        // Initialize database and session manager
        database = AppDatabase.getDatabase(applicationContext)
        sessionManager = SessionManager(this)

        // Check if user is logged in
        if (!sessionManager.isLoggedIn) {
            navigateToLogin()
            return
        }

        // Initialize UI components
        initializeViews()
        
        // Initialize RecyclerView
        initializeRecyclerView()
        
        // Setup event listeners
        setupClickListeners()
        
        // Check user role to determine if new contract button should be visible
        checkUserPermissions()
        
        // Set initial filter "Recent" and load contracts
        contractListTitle.text = "${currentFilter} Contracts"
        loadContracts()
    }

    /**
     * Initializes all UI components by finding them in the layout
     */
    private fun initializeViews() {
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
        
        // Setup search field
        searchInput.setOnKeyListener { _, keyCode, event ->
            if (event.action == KeyEvent.ACTION_DOWN && keyCode == KeyEvent.KEYCODE_ENTER) {
                searchQuery = searchInput.text.toString()
                loadContracts()
                return@setOnKeyListener true
            }
            false
        }
    }

    /**
     * Initializes the RecyclerView with adapter and layout manager
     */
    private fun initializeRecyclerView() {
        contractAdapter = ContractAdapter { contract ->
            // Click handler for contract - opens detail screen
            val intent = Intent(this, ContractDetailActivity::class.java)
            intent.putExtra("CONTRACT_ID", contract.id)
            startActivity(intent)
        }
        contractRecyclerView.layoutManager = LinearLayoutManager(this)
        contractRecyclerView.adapter = contractAdapter
    }

    private fun setupClickListeners() {
        // Handlers for status filtering buttons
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

        // Handlers for bottom menu
        exitButton.setOnClickListener {
            // Logout - set unauthenticated user status
            // If remember me was not checked, clear the entire session; otherwise just log out
            if (!sessionManager.isRememberMe) {
                sessionManager.clearSession()
            } else {
                sessionManager.logout()
            }
            navigateToLogin()
        }

        settingsButton.setOnClickListener {
            // Navigate to settings page
            val intent = Intent(this, SettingsActivity::class.java)
            startActivity(intent)
        }

        newContractButton.setOnClickListener {
            // Navigate to create new contract page
            val intent = Intent(this, CreateContractActivity::class.java)
            startActivity(intent)
        }

        filterButton.setOnClickListener {
            // For now just show filtering functionality
            // Extended filters can be implemented in the future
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
                    "Recent" -> database.contractDao().getAll().sortedByDescending { it.createdAt } // Sort by creation date (most recent first)
                    else -> database.contractDao().getAll().filter { it.status == currentFilter }
                }
                
                // Apply search filter if there's a search query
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
                            View.VISIBLE
                        } else {
                            View.GONE
                        }
                    }
                }
            } catch (e: Exception) {
                e.printStackTrace()
            }
        }
    }

    /**
     * Navigates to the login activity
     */
    private fun navigateToLogin() {
        val intent = Intent(this@HomeActivity, LoginActivity::class.java)
        startActivity(intent)
        finish()
    }
}