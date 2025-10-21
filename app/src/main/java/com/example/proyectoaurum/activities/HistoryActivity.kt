package com.example.proyectoaurum.activities

import android.os.Bundle
import android.view.View
import android.widget.*
import androidx.appcompat.app.AppCompatActivity
import com.example.proyectoaurum.R
import com.example.proyectoaurum.adapters.TransactionAdapter
import com.example.proyectoaurum.database.AppDatabase
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class HistoryActivity : AppCompatActivity() {

    private lateinit var listView: ListView
    private lateinit var layoutFiltros: LinearLayout
    private lateinit var btnFiltros: ImageButton
    private lateinit var btnFiltroTodos: Button
    private lateinit var btnFiltroIngresos: Button
    private lateinit var btnFiltroGastos: Button
    private lateinit var spinnerOrden: Spinner
    private lateinit var tvResumenFiltros: TextView
    private lateinit var layoutVacio: LinearLayout

    private var todasLasTransacciones = listOf<com.example.proyectoaurum.database.Transaction>()
    private var transaccionesFiltradas = listOf<com.example.proyectoaurum.database.Transaction>()
    private var filtroActual = "TODOS" // TODOS, INGRESOS, GASTOS
    private var ordenActual = "FECHA_RECIENTE" // FECHA_RECIENTE, FECHA_ANTIGUA, MONTO_ALTO, MONTO_BAJO

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_history)
        supportActionBar?.hide()

        initViews()
        setupFiltros()
        setupSpinnerOrden()
        loadTransactions()
    }

    private fun initViews() {
        listView = findViewById(R.id.listTransactions)
        layoutFiltros = findViewById(R.id.layoutFiltros)
        btnFiltros = findViewById(R.id.btnFiltros)
        btnFiltroTodos = findViewById(R.id.btnFiltroTodos)
        btnFiltroIngresos = findViewById(R.id.btnFiltroIngresos)
        btnFiltroGastos = findViewById(R.id.btnFiltroGastos)
        spinnerOrden = findViewById(R.id.spinnerOrden)
        tvResumenFiltros = findViewById(R.id.tvResumenFiltros)
        layoutVacio = findViewById(R.id.layoutVacio)
    }

    private fun setupFiltros() {
        // Botón para mostrar/ocultar filtros
        btnFiltros.setOnClickListener {
            if (layoutFiltros.visibility == View.VISIBLE) {
                layoutFiltros.visibility = View.GONE
            } else {
                layoutFiltros.visibility = View.VISIBLE
            }
        }

        // Botones de filtro
        btnFiltroTodos.setOnClickListener {
            aplicarFiltro("TODOS")
            actualizarBotonesFiltro()
        }

        btnFiltroIngresos.setOnClickListener {
            aplicarFiltro("INGRESOS")
            actualizarBotonesFiltro()
        }

        btnFiltroGastos.setOnClickListener {
            aplicarFiltro("GASTOS")
            actualizarBotonesFiltro()
        }
    }

    private fun setupSpinnerOrden() {
        val opcionesOrden = arrayOf("Más recientes primero", "Más antiguos primero", "Monto mayor primero", "Monto menor primero")
        val adapter = ArrayAdapter(this, android.R.layout.simple_spinner_item, opcionesOrden)
        adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item)
        spinnerOrden.adapter = adapter

        spinnerOrden.onItemSelectedListener = object : AdapterView.OnItemSelectedListener {
            override fun onItemSelected(parent: AdapterView<*>?, view: View?, position: Int, id: Long) {
                ordenActual = when (position) {
                    0 -> "FECHA_RECIENTE"
                    1 -> "FECHA_ANTIGUA"
                    2 -> "MONTO_ALTO"
                    3 -> "MONTO_BAJO"
                    else -> "FECHA_RECIENTE"
                }
                aplicarOrden()
            }

            override fun onNothingSelected(parent: AdapterView<*>?) {}
        }
    }

    private fun loadTransactions() {
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val db = AppDatabase.getDatabase(this@HistoryActivity)
                todasLasTransacciones = db.transactionDao().getAll()

                withContext(Dispatchers.Main) {
                    aplicarFiltro(filtroActual)
                    aplicarOrden()
                    verificarListaVacia()
                }
            } catch (e: Exception) {
                withContext(Dispatchers.Main) {
                    Toast.makeText(this@HistoryActivity, "Error cargando transacciones", Toast.LENGTH_SHORT).show()
                }
            }
        }
    }

    private fun aplicarFiltro(filtro: String) {
        filtroActual = filtro

        transaccionesFiltradas = when (filtro) {
            "INGRESOS" -> todasLasTransacciones.filter { it.tipo == "Ingreso" }
            "GASTOS" -> todasLasTransacciones.filter { it.tipo == "Gasto" }
            else -> todasLasTransacciones
        }

        // Actualizar resumen
        val totalTransacciones = transaccionesFiltradas.size
        val textoResumen = when (filtro) {
            "INGRESOS" -> "Mostrando $totalTransacciones ingresos"
            "GASTOS" -> "Mostrando $totalTransacciones gastos"
            else -> "Mostrando todas las $totalTransacciones transacciones"
        }
        tvResumenFiltros.text = textoResumen

        aplicarOrden()
        layoutFiltros.visibility = View.GONE // Ocultar filtros después de aplicar
    }

    private fun aplicarOrden() {
        val transaccionesOrdenadas = when (ordenActual) {
            "FECHA_RECIENTE" -> transaccionesFiltradas.sortedByDescending { it.timestamp }
            "FECHA_ANTIGUA" -> transaccionesFiltradas.sortedBy { it.timestamp }
            "MONTO_ALTO" -> transaccionesFiltradas.sortedByDescending { it.monto }
            "MONTO_BAJO" -> transaccionesFiltradas.sortedBy { it.monto }
            else -> transaccionesFiltradas
        }

        val adapter = TransactionAdapter(this@HistoryActivity, transaccionesOrdenadas)
        listView.adapter = adapter

        listView.setOnItemLongClickListener { _, _, position, _ ->
            val transaccionSeleccionada = transaccionesOrdenadas[position]

            android.app.AlertDialog.Builder(this@HistoryActivity)
                .setTitle("Eliminar transacción")
                .setMessage("¿Seguro que deseas eliminar esta transacción?")
                .setPositiveButton("Sí") { _, _ ->
                    eliminarTransaccion(transaccionSeleccionada)
                }
                .setNegativeButton("Cancelar", null)
                .show()

            true // indica que el evento ha sido consumido
        }

        verificarListaVacia()
    }

    private fun parseFecha(fechaStr: String): Long {
        return try {
            val formato = java.text.SimpleDateFormat("dd/MM/yyyy", java.util.Locale.getDefault())
            val fecha = formato.parse(fechaStr)
            fecha?.time ?: 0L
        } catch (e: Exception) {
            0L
        }
    }

    private fun actualizarBotonesFiltro() {
        // Resetear todos los botones
        btnFiltroTodos.backgroundTintList = resources.getColorStateList(android.R.color.darker_gray)
        btnFiltroIngresos.backgroundTintList = resources.getColorStateList(android.R.color.darker_gray)
        btnFiltroGastos.backgroundTintList = resources.getColorStateList(android.R.color.darker_gray)

        // Resaltar el botón activo
        when (filtroActual) {
            "TODOS" -> btnFiltroTodos.backgroundTintList = resources.getColorStateList(R.color.primaryColor)
            "INGRESOS" -> btnFiltroIngresos.backgroundTintList = resources.getColorStateList(android.R.color.holo_green_light)
            "GASTOS" -> btnFiltroGastos.backgroundTintList = resources.getColorStateList(android.R.color.holo_red_light)
        }
    }

    public fun eliminarTransaccion(transaccion: com.example.proyectoaurum.database.Transaction) {
        // Ejecutar en hilo IO para no bloquear UI
        kotlinx.coroutines.CoroutineScope(kotlinx.coroutines.Dispatchers.IO).launch {
            try {
                val db = AppDatabase.getDatabase(this@HistoryActivity)
                db.transactionDao().delete(transaccion)

                // recargar todas las transacciones desde la BD
                todasLasTransacciones = db.transactionDao().getAll()

                // volver al hilo Main para actualizar UI
                withContext(kotlinx.coroutines.Dispatchers.Main) {
                    aplicarFiltro(filtroActual) // recalcula transaccionesFiltradas según filtro actual
                    aplicarOrden() // actualiza adapter con orden actual
                    verificarListaVacia()
                    Toast.makeText(this@HistoryActivity, "Transacción eliminada", Toast.LENGTH_SHORT).show()
                }
            } catch (e: Exception) {
                withContext(kotlinx.coroutines.Dispatchers.Main) {
                    Toast.makeText(this@HistoryActivity, "Error al eliminar: ${e.message}", Toast.LENGTH_SHORT).show()
                }
            }
        }
    }


    private fun verificarListaVacia() {
        if (transaccionesFiltradas.isEmpty()) {
            listView.visibility = View.GONE
            layoutVacio.visibility = View.VISIBLE
        } else {
            listView.visibility = View.VISIBLE
            layoutVacio.visibility = View.GONE
        }
    }

    override fun onResume() {
        super.onResume()
        // Recargar datos cuando la actividad se reanude
        loadTransactions()
    }
}
