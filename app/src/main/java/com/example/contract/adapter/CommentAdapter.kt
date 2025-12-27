package com.example.contract.adapter

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import com.example.contract.R
import com.example.contract.models.Comment

class CommentAdapter : RecyclerView.Adapter<CommentAdapter.CommentViewHolder>() {
    private val comments = mutableListOf<Pair<Comment, String>>() // Pair of Comment and Username

    class CommentViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
        val usernameTextView: TextView = itemView.findViewById(R.id.usernameTextView)
        val commentTextView: TextView = itemView.findViewById(R.id.commentTextView)
        val dateTextView: TextView = itemView.findViewById(R.id.dateTextView)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): CommentViewHolder {
        val view = LayoutInflater.from(parent.context).inflate(R.layout.item_comment, parent, false)
        return CommentViewHolder(view)
    }

    override fun onBindViewHolder(holder: CommentViewHolder, position: Int) {
        val (comment, username) = comments[position]
        
        holder.usernameTextView.text = username
        holder.commentTextView.text = comment.text
        holder.dateTextView.text = "${comment.date} ${comment.time}"
    }

    override fun getItemCount(): Int {
        return comments.size
    }

    fun updateComments(newComments: List<Pair<Comment, String>>) {
        comments.clear()
        comments.addAll(newComments)
        notifyDataSetChanged()
    }

    fun addComment(commentWithUsername: Pair<Comment, String>) {
        comments.add(commentWithUsername)
        notifyItemInserted(comments.size - 1)
    }
}