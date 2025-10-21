package com.example.proyectoaurum.activities

import android.graphics.Color
import android.view.View
import android.os.Bundle
import android.widget.*
import androidx.appcompat.app.AppCompatActivity
import com.example.proyectoaurum.R
import com.example.proyectoaurum.database.AppDatabase
import com.example.proyectoaurum.database.Transaction
import com.github.mikephil.charting.charts.BarChart
import com.github.mikephil.charting.charts.PieChart
import com.github.mikephil.charting.components.XAxis
import com.github.mikephil.charting.data.*
import com.github.mikephil.charting.formatter.IndexAxisValueFormatter
import com.github.mikephil.charting.formatter.ValueFormatter
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.text.SimpleDateFormat
import java.util.*

class ReportsActivity : AppCompatActivity() {

    private lateinit var spinnerPeriodo: Spinner
    private lateinit var tvTotalIngresos: TextView
    private lateinit var tvTotalGastos: TextView
    private lateinit var tvBalance: TextView
    private lateinit var pieChartGastos: PieChart
    private lateinit var barChartMensual: BarChart

    private var todasLasTransacciones = listOf<Transaction>()
    private var transaccionesFiltradas = listOf<Transaction>()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_reports)
        supportActionBar?.hide()

        initViews()
        setupCharts()
        loadTransactions()
    }

    private fun initViews() {
        spinnerPeriodo = findViewById(R.id.spinnerPeriodo)
        tvTotalIngresos = findViewById(R.id.tvTotalIngresos)
        tvTotalGastos = findViewById(R.id.tvTotalGastos)
        tvBalance = findViewById(R.id.tvBalance)
        pieChartGastos = findViewById(R.id.pieChartGastos)
        barChartMensual = findViewById(R.id.barChartMensual)

        // Configurar spinner de períodos
        val periodos = arrayOf("Último mes", "Últimos 3 meses", "Últimos 6 meses", "Este año", "Todo el historial")
        val adapter = ArrayAdapter(this, android.R.layout.simple_spinner_item, periodos)
        adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item)
        spinnerPeriodo.adapter = adapter

        spinnerPeriodo.onItemSelectedListener = object : AdapterView.OnItemSelectedListener {
            override fun onItemSelected(parent: AdapterView<*>?, view: View?, position: Int, id: Long) {
                aplicarFiltros()
            }
            override fun onNothingSelected(parent: AdapterView<*>?) {}
        }
    }

    private fun setupCharts() {
        // Configurar gráfica de pastel
        pieChartGastos.setUsePercentValues(true)
        pieChartGastos.description.isEnabled = false
        pieChartGastos.legend.isEnabled = true
        pieChartGastos.setEntryLabelColor(Color.BLACK)
        pieChartGastos.setEntryLabelTextSize(12f)
        pieChartGastos.setHoleColor(Color.TRANSPARENT)

        // Configurar gráfica de barras
        barChartMensual.description.isEnabled = false
        barChartMensual.legend.isEnabled = true
        barChartMensual.setDrawGridBackground(false)

        val xAxis = barChartMensual.xAxis
        xAxis.position = XAxis.XAxisPosition.BOTTOM
        xAxis.granularity = 1f
        xAxis.setDrawGridLines(false)

        val leftAxis = barChartMensual.axisLeft
        leftAxis.setDrawGridLines(true)
        leftAxis.axisMinimum = 0f

        barChartMensual.axisRight.isEnabled = false
    }

    private fun loadTransactions() {
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val db = AppDatabase.getDatabase(this@ReportsActivity)
                todasLasTransacciones = db.transactionDao().getAll()

                withContext(Dispatchers.Main) {
                    aplicarFiltros()
                }
            } catch (e: Exception) {
                withContext(Dispatchers.Main) {
                    Toast.makeText(this@ReportsActivity, "Error cargando transacciones", Toast.LENGTH_SHORT).show()
                }
            }
        }
    }

    private fun aplicarFiltros() {
        transaccionesFiltradas = when (spinnerPeriodo.selectedItemPosition) {
            0 -> filtrarPorMeses(1) // Último mes
            1 -> filtrarPorMeses(3) // Últimos 3 meses
            2 -> filtrarPorMeses(6) // Últimos 6 meses
            3 -> filtrarPorAño(Calendar.getInstance().get(Calendar.YEAR)) // Este año
            else -> todasLasTransacciones // Todo el historial
        }

        actualizarEstadisticas()
        actualizarGraficas()
    }

    private fun filtrarPorMeses(meses: Int): List<Transaction> {
        val calendario = Calendar.getInstance()
        calendario.add(Calendar.MONTH, -meses)
        val fechaLimite = calendario.timeInMillis

        return todasLasTransacciones.filter { transaccion ->
            transaccion.timestamp >= fechaLimite
        }
    }

    private fun filtrarPorAño(año: Int): List<Transaction> {
        val calendario = Calendar.getInstance()
        calendario.set(año, Calendar.JANUARY, 1, 0, 0, 0)
        val inicioAño = calendario.timeInMillis
        calendario.set(año, Calendar.DECEMBER, 31, 23, 59, 59)
        val finAño = calendario.timeInMillis

        return todasLasTransacciones.filter { transaccion ->
            transaccion.timestamp in inicioAño..finAño
        }
    }

    private fun actualizarEstadisticas() {
        val totalIngresos = transaccionesFiltradas
            .filter { it.tipo == "Ingreso" }
            .sumOf { it.monto }

        val totalGastos = transaccionesFiltradas
            .filter { it.tipo == "Gasto" }
            .sumOf { it.monto }

        val balance = totalIngresos - totalGastos

        tvTotalIngresos.text = "$${String.format("%.2f", totalIngresos)}"
        tvTotalGastos.text = "$${String.format("%.2f", totalGastos)}"
        tvBalance.text = "$${String.format("%.2f", balance)}"

        // Color del balance según sea positivo o negativo
        tvBalance.setTextColor(
            if (balance >= 0) resources.getColor(android.R.color.holo_green_dark)
            else resources.getColor(android.R.color.holo_red_dark)
        )
    }

    private fun actualizarGraficas() {
        actualizarPieChartGastos()
        actualizarBarChartMensual()
    }

    private fun actualizarPieChartGastos() {
        val gastos = transaccionesFiltradas.filter { it.tipo == "Gasto" }

        if (gastos.isEmpty()) {
            pieChartGastos.clear()
            pieChartGastos.invalidate()
            return
        }

        // Agrupar gastos por categoría
        val gastosPorCategoria = gastos.groupBy { it.categoria }
            .mapValues { (_, transacciones) -> transacciones.sumOf { it.monto }.toFloat() }

        val entries = ArrayList<PieEntry>()
        val colores = ArrayList<Int>()

        // Colores predefinidos para las categorías
        val palette = intArrayOf(
            Color.parseColor("#FF6B6B"), Color.parseColor("#4ECDC4"),
            Color.parseColor("#45B7D1"), Color.parseColor("#96CEB4"),
            Color.parseColor("#FFEAA7"), Color.parseColor("#DDA0DD"),
            Color.parseColor("#98D8C8"), Color.parseColor("#F7DC6F")
        )

        var colorIndex = 0
        gastosPorCategoria.forEach { (categoria, total) ->
            entries.add(PieEntry(total, categoria))
            colores.add(palette[colorIndex % palette.size])
            colorIndex++
        }

        val dataSet = PieDataSet(entries, "").apply {
            colors = colores
            valueTextSize = 12f
            valueTextColor = Color.WHITE
        }

        val data = PieData(dataSet).apply {
            setValueFormatter(object : ValueFormatter() {
                override fun getFormattedValue(value: Float): String {
                    return "$${String.format("%.2f", value)}"
                }
            })
        }

        pieChartGastos.data = data
        pieChartGastos.invalidate()
    }

    private fun actualizarBarChartMensual() {
        // Agrupar por mes usando el timestamp
        val transaccionesPorMes = transaccionesFiltradas.groupBy { transaccion ->
            val calendario = Calendar.getInstance().apply {
                timeInMillis = transaccion.timestamp
            }
            "${calendario.get(Calendar.MONTH) + 1}/${calendario.get(Calendar.YEAR)}"
        }

        val meses = transaccionesPorMes.keys.sorted()
        val ingresosPorMes = meses.map { mes ->
            transaccionesPorMes[mes]?.filter { it.tipo == "Ingreso" }?.sumOf { it.monto }?.toFloat() ?: 0f
        }
        val gastosPorMes = meses.map { mes ->
            transaccionesPorMes[mes]?.filter { it.tipo == "Gasto" }?.sumOf { it.monto }?.toFloat() ?: 0f
        }

        val entriesIngresos = ArrayList<BarEntry>()
        val entriesGastos = ArrayList<BarEntry>()

        meses.forEachIndexed { index, _ ->
            entriesIngresos.add(BarEntry(index.toFloat(), ingresosPorMes[index]))
            entriesGastos.add(BarEntry(index.toFloat(), gastosPorMes[index]))
        }

        val dataSetIngresos = BarDataSet(entriesIngresos, "Ingresos").apply {
            color = Color.parseColor("#388E3C")
            valueTextSize = 10f
        }

        val dataSetGastos = BarDataSet(entriesGastos, "Gastos").apply {
            color = Color.parseColor("#D32F2F")
            valueTextSize = 10f
        }

        val data = BarData(dataSetIngresos, dataSetGastos).apply {
            barWidth = 0.3f
            setValueFormatter(object : ValueFormatter() {
                override fun getFormattedValue(value: Float): String {
                    return "$${String.format("%.0f", value)}"
                }
            })
        }

        barChartMensual.data = data
        barChartMensual.xAxis.valueFormatter = IndexAxisValueFormatter(meses)
        barChartMensual.invalidate()
    }
}