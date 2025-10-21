package com.example.proyectoaurum.adapters

import android.app.AlertDialog
import android.content.Context
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.BaseAdapter
import android.widget.ImageButton
import android.widget.TextView
import android.widget.Toast
import com.example.proyectoaurum.R
import com.example.proyectoaurum.activities.HistoryActivity
import com.example.proyectoaurum.database.Transaction

class TransactionAdapter(
    private val context: Context,
    private val data: List<Transaction>
) : BaseAdapter() {

    override fun getCount(): Int = data.size
    override fun getItem(position: Int): Any = data[position]
    override fun getItemId(position: Int): Long = position.toLong()

    override fun getView(position: Int, convertView: View?, parent: ViewGroup?): View {
        val view = convertView ?: LayoutInflater.from(context).inflate(R.layout.item_transaction, parent, false)

        val tvTipo = view.findViewById<TextView>(R.id.tvTipo)
        val tvMonto = view.findViewById<TextView>(R.id.tvMonto)
        val tvCategoria = view.findViewById<TextView>(R.id.tvCategoria)
        val tvDescripcion = view.findViewById<TextView>(R.id.tvDescripcion)
        val tvFecha = view.findViewById<TextView>(R.id.tvFecha)
        val btnDelete = view.findViewById<ImageButton>(R.id.btnDelete) // ← Nuevo botón eliminar

        val transaction = data[position]

        // Asignar valores
        tvTipo.text = transaction.tipo
        tvMonto.text = "$${transaction.monto}"
        tvCategoria.text = transaction.categoria
        tvFecha.text = transaction.fecha

        // Mostrar descripción si existe
        if (transaction.descripcion.isNotEmpty()) {
            tvDescripcion.text = transaction.descripcion
            tvDescripcion.visibility = View.VISIBLE
        } else {
            tvDescripcion.visibility = View.GONE
        }

        // Colores para distinguir ingresos y gastos
        when (transaction.tipo) {
            "Ingreso" -> {
                tvTipo.setTextColor(context.getColor(android.R.color.holo_green_dark))
                tvMonto.setTextColor(context.getColor(android.R.color.holo_green_dark))
            }
            "Gasto" -> {
                tvTipo.setTextColor(context.getColor(android.R.color.holo_red_dark))
                tvMonto.setTextColor(context.getColor(android.R.color.holo_red_dark))
            }
        }

        // --- NUEVO: acción del botón eliminar ---
        btnDelete.setOnClickListener {
            AlertDialog.Builder(context)
                .setTitle("Eliminar transacción")
                .setMessage("¿Seguro que deseas eliminar esta transacción?")
                .setPositiveButton("Sí") { _, _ ->
                    if (context is HistoryActivity) {
                        context.eliminarTransaccion(transaction)
                    } else {
                        Toast.makeText(context, "No se puede eliminar aquí", Toast.LENGTH_SHORT).show()
                    }
                }
                .setNegativeButton("Cancelar", null)
                .show()
        }

        return view
    }
}
