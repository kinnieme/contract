package com.example.contract.adapter

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import com.example.contract.R
import com.example.contract.models.Contract

class ContractAdapter(
    private var contracts: List<Contract> = emptyList(),
    private val onItemClick: (Contract) -> Unit = {}
) : RecyclerView.Adapter<ContractAdapter.ContractViewHolder>() {

    fun updateContracts(newContracts: List<Contract>) {
        contracts = newContracts
        notifyDataSetChanged()
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ContractViewHolder {
        val view = LayoutInflater.from(parent.context)
            .inflate(R.layout.item_contract, parent, false)
        return ContractViewHolder(view, onItemClick)
    }

    override fun onBindViewHolder(holder: ContractViewHolder, position: Int) {
        holder.bind(contracts[position])
    }

    override fun getItemCount(): Int = contracts.size

    class ContractViewHolder(itemView: View, private val onItemClick: (Contract) -> Unit) : RecyclerView.ViewHolder(itemView) {
        private val titleTextView: TextView = itemView.findViewById(R.id.contractTitle)
        private val descriptionTextView: TextView = itemView.findViewById(R.id.contractDescription)
        private val statusTextView: TextView = itemView.findViewById(R.id.contractStatus)
        private val endDateTextView: TextView = itemView.findViewById(R.id.contractEndDate)
        private val numberTextView: TextView = itemView.findViewById(R.id.contractNumber)

        fun bind(contract: Contract) {
            titleTextView.text = contract.title
            descriptionTextView.text = contract.description
            statusTextView.text = contract.status
            endDateTextView.text = contract.dateEnd
            numberTextView.text = contract.number
            
            // Set background based on status
            when (contract.status.lowercase()) {
                "current" -> statusTextView.setBackgroundResource(R.drawable.status_current_background)
                "terminated" -> statusTextView.setBackgroundResource(R.drawable.status_terminated_background)
                "expired" -> statusTextView.setBackgroundResource(R.drawable.status_expired_background)
                else -> statusTextView.setBackgroundResource(R.drawable.status_current_background) // default
            }
            
            // Устанавливаем обработчик клика на весь элемент
            itemView.setOnClickListener {
                onItemClick(contract)
            }
        }
    }
}