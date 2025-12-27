package com.example.contract.adapter

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Button
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import com.example.contract.R
import com.example.contract.models.User

class UserAdapter(
    private val users: MutableList<User>,
    private val onEditClick: (User) -> Unit
) : RecyclerView.Adapter<UserAdapter.UserViewHolder>() {

    fun updateUsers(newUsers: List<User>) {
        users.clear()
        users.addAll(newUsers)
        notifyDataSetChanged()
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): UserViewHolder {
        val view = LayoutInflater.from(parent.context)
            .inflate(R.layout.item_user, parent, false)
        return UserViewHolder(view)
    }

    override fun onBindViewHolder(holder: UserViewHolder, position: Int) {
        val user = users[position]
        holder.bind(user, onEditClick)
    }

    override fun getItemCount(): Int = users.size

    class UserViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
        private val loginTextView: TextView = itemView.findViewById(R.id.loginTextView)
        private val roleTextView: TextView = itemView.findViewById(R.id.roleTextView)
        private val editButton: Button = itemView.findViewById(R.id.editButton)

        fun bind(user: User, onEditClick: (User) -> Unit) {
            loginTextView.text = user.login
            roleTextView.text = user.role.ifEmpty { "employee" } // Default to employee if role is empty

            editButton.setOnClickListener {
                onEditClick(user)
            }
        }
    }
}