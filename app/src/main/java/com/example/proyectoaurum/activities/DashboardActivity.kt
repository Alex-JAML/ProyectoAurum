package com.example.proyectoaurum.activities

import android.content.Intent
import android.os.Bundle
import android.widget.*
import androidx.appcompat.app.AppCompatActivity
import androidx.cardview.widget.CardView
import com.example.proyectoaurum.R
import com.example.proyectoaurum.database.AppDatabase
import kotlinx.coroutines.*
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.example.proyectoaurum.activities.AddTransactionActivity
import com.example.proyectoaurum.adapters.TransactionRecyclerAdapter

class DashboardActivity : AppCompatActivity() {

    private lateinit var tvBalanceTotal: TextView
    private lateinit var tvTotalIngresos: TextView
    private lateinit var tvTotalGastos: TextView
    private lateinit var recyclerUltimasTransacciones: RecyclerView
    private lateinit var btnAddIngreso: CardView
    private lateinit var btnAddGasto: CardView
    private lateinit var btnHistorial: CardView
    private lateinit var btnReportes: CardView
    private lateinit var btnSettings: ImageButton

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_dashboard)
        supportActionBar?.hide()

        initViews()
        setClickListeners()
        loadDashboardData()
    }

    private fun initViews() {
        tvBalanceTotal = findViewById(R.id.tvBalanceTotal)
        tvTotalIngresos = findViewById(R.id.tvTotalIngresos)
        tvTotalGastos = findViewById(R.id.tvTotalGastos)
        recyclerUltimasTransacciones = findViewById(R.id.recyclerUltimasTransacciones)
        recyclerUltimasTransacciones.layoutManager = LinearLayoutManager(this)
        btnAddIngreso = findViewById(R.id.btnAddIngreso)
        btnAddGasto = findViewById(R.id.btnAddGasto)
        btnHistorial = findViewById(R.id.btnHistorial)
        btnReportes = findViewById(R.id.btnReportes)
        btnSettings = findViewById(R.id.btnSettings)
    }

    private fun setClickListeners() {
        btnAddIngreso.setOnClickListener {
            val intent = Intent(this, AddTransactionActivity::class.java)
            intent.putExtra("tipo", "Ingreso")
            startActivity(intent)
        }

        btnAddGasto.setOnClickListener {
            val intent = Intent(this, SavingsActivity::class.java)
            intent.putExtra("tipo", "Gasto")
            startActivity(intent)
        }

        btnHistorial.setOnClickListener {
            val intent = Intent(this, HistoryActivity::class.java)
            startActivity(intent)
        }

        btnReportes.setOnClickListener {
            val intent = Intent(this, ReportsActivity::class.java)
            startActivity(intent)
        }

        btnSettings.setOnClickListener {
            Toast.makeText(this, "Próximamente: Configuración", Toast.LENGTH_SHORT).show()
        }
    }

    private fun loadDashboardData() {
        val db = AppDatabase.getDatabase(this)

        CoroutineScope(Dispatchers.IO).launch {
            try {
                val transactions = db.transactionDao().getAll()

                // Calcular totales
                val totalIngresos = transactions
                    .filter { it.tipo == "Ingreso" }
                    .sumOf { it.monto }

                val totalGastos = transactions
                    .filter { it.tipo == "Gasto" }
                    .sumOf { it.monto }

                val balanceTotal = totalIngresos - totalGastos

                // Obtener últimas 5 transacciones
                val ultimasTransacciones = transactions.sortedByDescending { it.timestamp }.take(5)

                withContext(Dispatchers.Main) {
                    // Actualizar UI
                    tvBalanceTotal.text = formatCurrency(balanceTotal)
                    tvTotalIngresos.text = formatCurrency(totalIngresos)
                    tvTotalGastos.text = formatCurrency(totalGastos)

                    // Configurar RecyclerView con últimas transacciones
                    if (ultimasTransacciones.isNotEmpty()) {
                        val adapter = TransactionRecyclerAdapter(ultimasTransacciones) // CORREGIDO
                        recyclerUltimasTransacciones.adapter = adapter // CORREGIDO
                    } else {
                        recyclerUltimasTransacciones.adapter = null
                        // Mostrar mensaje si no hay transacciones - PARA RECYCLERVIEW
                        val emptyList = listOf("No hay transacciones registradas")
                        val emptyAdapter = ArrayAdapter(
                            this@DashboardActivity,
                            android.R.layout.simple_list_item_1,
                            emptyList
                        )
                        // Para RecyclerView necesitamos un adapter diferente
                        // Por ahora lo dejamos sin adapter
                        recyclerUltimasTransacciones.adapter = null
                    }
                }
            } catch (e: Exception) {
                withContext(Dispatchers.Main) {
                    Toast.makeText(
                        this@DashboardActivity,
                        "Error cargando datos: ${e.message}",
                        Toast.LENGTH_SHORT
                    ).show()
                }
            }
        }
    }

    private fun formatCurrency(amount: Double): String {
        return "$${String.format("%.2f", amount)}"
    }

    override fun onResume() {
        super.onResume()
        // Recargar datos cuando la actividad se reanude
        loadDashboardData()
    }
}