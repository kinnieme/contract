package com.example.contract

import android.content.Intent
import android.os.Bundle
import android.widget.EditText
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.example.contract.adapter.CommentAdapter
import com.example.contract.database.AppDatabase
import com.example.contract.models.Comment
import com.example.contract.models.User
import com.example.contract.utils.SessionManager
import com.example.contract.utils.NotificationScheduler
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.*

class DiscussionActivity : AppCompatActivity() {
    private lateinit var database: AppDatabase
    private lateinit var sessionManager: SessionManager
    private lateinit var commentsRecyclerView: RecyclerView
    private lateinit var commentInput: EditText
    private lateinit var commentAdapter: CommentAdapter
    private var contractId: Long = -1
    private var currentUser: User? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_discussion)

        // Initialize database and session
        database = AppDatabase.getDatabase(applicationContext)
        sessionManager = SessionManager(this)

        // Check if user is logged in
        if (!sessionManager.isLoggedIn) {
            val intent = Intent(this@DiscussionActivity, LoginActivity::class.java)
            startActivity(intent)
            finish()
            return
        }

        // Get contract ID from intent
        contractId = intent.getLongExtra("CONTRACT_ID", -1L)
        if (contractId == -1L) {
            Toast.makeText(this, "Contract ID not provided", Toast.LENGTH_SHORT).show()
            finish()
            return
        }

        // Initialize views
        initViews()

        // Initialize adapter
        commentAdapter = CommentAdapter()
        commentsRecyclerView.layoutManager = LinearLayoutManager(this)
        commentsRecyclerView.adapter = commentAdapter

        // Load comments for this contract
        loadComments()

        // Set up comment input listeners
        setupCommentInputListeners()
    }

    private fun initViews() {
        commentsRecyclerView = findViewById(R.id.commentsRecyclerView)
        commentInput = findViewById(R.id.commentInput)
    }

    private fun setupCommentInputListeners() {
        commentInput.setOnEditorActionListener { _, actionId, event ->
            if (actionId == android.R.id.closeButton || event?.keyCode == android.view.KeyEvent.KEYCODE_ENTER) {
                if (event?.action == android.view.KeyEvent.ACTION_DOWN) {
                    sendComment()
                }
                true
            } else {
                false
            }
        }

        commentInput.setOnFocusChangeListener { _, hasFocus ->
            if (!hasFocus) {
                // Optional: Send comment when focus is lost and there's text
                if (commentInput.text.toString().trim().isNotEmpty()) {
                    sendComment()
                }
            }
        }
    }
    private fun loadComments() {
        CoroutineScope(Dispatchers.IO).launch   {
            try {
                val comments = database.commentDao().getByContractId(contractId)
                
                // Get user details for each comment
                val commentWithUserInfo = mutableListOf<Pair<Comment, String>>()
                for (comment in comments) {
                    val user = database.userDao().findById(comment.userId)
                    val username = user?.login ?: "Unknown User"
                    commentWithUserInfo.add(Pair(comment, username))
                }
                
                launch(Dispatchers.Main) {
                    commentAdapter.updateComments(commentWithUserInfo)
                }
            } catch (e: Exception) {
                e.printStackTrace()
                launch(Dispatchers.Main) {
                    Toast.makeText(this@DiscussionActivity, "Error loading comments: ${e.message}", Toast.LENGTH_LONG).show()
                }
            }
        }
    }

    private fun sendComment() {
        val commentText = commentInput.text.toString().trim()
        if (commentText.isEmpty()) {
            Toast.makeText(this, "Please enter a comment", Toast.LENGTH_SHORT).show()
            return
        }

        // Get current user ID
        val userId = sessionManager.userId
        if (userId == -1L) {
            Toast.makeText(this, "User not found", Toast.LENGTH_SHORT).show()
            return
        }

        // Get current date and time
        val dateFormat = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault())
        val timeFormat = SimpleDateFormat("HH:mm", Locale.getDefault())
        val currentDate = dateFormat.format(Date())
        val currentTime = timeFormat.format(Date())

        // Create new comment
        val newComment = Comment(
            contractId = contractId,
            userId = userId,
            text = commentText,
            date = currentDate,
            time = currentTime
        )

        CoroutineScope(Dispatchers.IO).launch {
            try {
                // Insert comment to database
                val commentId = database.commentDao().insert(newComment)
                
                // Get username for the new comment
                val user = database.userDao().findById(userId)
                val username = user?.login ?: "Unknown User"
                
                // Get contract title for notification
                val contract = database.contractDao().findById(contractId)
                val contractTitle = contract?.title ?: "Unknown Contract"
                
                // Send notification about new comment if enabled
                val notificationScheduler = NotificationScheduler(this@DiscussionActivity)
                notificationScheduler.sendCommentNotification(commentText, contractTitle, userId)
                
                launch(Dispatchers.Main) {
                    // Add the new comment to the adapter
                    commentAdapter.addComment(Pair(newComment.copy(id = commentId), username))
                    commentInput.text.clear()
                    commentsRecyclerView.scrollToPosition(commentAdapter.itemCount - 1) // Scroll to bottom
                }
            } catch (e: Exception) {
                e.printStackTrace()
                launch(Dispatchers.Main) {
                    Toast.makeText(this@DiscussionActivity, "Error sending comment: ${e.message}", Toast.LENGTH_LONG).show()
                }
            }
        }
    }
}