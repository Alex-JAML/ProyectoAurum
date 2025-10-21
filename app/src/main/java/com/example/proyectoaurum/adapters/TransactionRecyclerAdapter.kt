package com.example.proyectoaurum.adapters

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import androidx.core.content.ContextCompat
import androidx.recyclerview.widget.RecyclerView
import com.example.proyectoaurum.R
import com.example.proyectoaurum.database.Transaction

class TransactionRecyclerAdapter(
    private val transactions: List<Transaction>
) : RecyclerView.Adapter<TransactionRecyclerAdapter.TransactionViewHolder>() {

    class TransactionViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
        val tvTipo: TextView = itemView.findViewById(R.id.tvTipo)
        val tvMonto: TextView = itemView.findViewById(R.id.tvMonto)
        val tvCategoria: TextView = itemView.findViewById(R.id.tvCategoria)
        val tvDescripcion: TextView = itemView.findViewById(R.id.tvDescripcion) // NUEVO
        val tvFecha: TextView = itemView.findViewById(R.id.tvFecha)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): TransactionViewHolder {
        val view = LayoutInflater.from(parent.context)
            .inflate(R.layout.item_transaction, parent, false)
        return TransactionViewHolder(view)
    }

    override fun onBindViewHolder(holder: TransactionViewHolder, position: Int) {
        val transaction = transactions[position]

        holder.tvTipo.text = transaction.tipo
        holder.tvMonto.text = "$${transaction.monto}"
        holder.tvCategoria.text = transaction.categoria
        holder.tvFecha.text = transaction.fecha

        // MOSTRAR DESCRIPCIÓN (NUEVO)
        if (transaction.descripcion.isNotEmpty()) {
            holder.tvDescripcion.text = transaction.descripcion
            holder.tvDescripcion.visibility = View.VISIBLE
        } else {
            holder.tvDescripcion.visibility = View.GONE
        }

        // COLORES DIFERENTES PARA INGRESOS Y GASTOS
        when (transaction.tipo) {
            "Ingreso" -> {
                holder.tvTipo.setTextColor(ContextCompat.getColor(holder.itemView.context, android.R.color.holo_green_dark))
                holder.tvMonto.setTextColor(ContextCompat.getColor(holder.itemView.context, android.R.color.holo_green_dark))
            }
            "Gasto" -> {
                holder.tvTipo.setTextColor(ContextCompat.getColor(holder.itemView.context, android.R.color.holo_red_dark))
                holder.tvMonto.setTextColor(ContextCompat.getColor(holder.itemView.context, android.R.color.holo_red_dark))
            }
        }
    }

    override fun getItemCount(): Int = transactions.size
}