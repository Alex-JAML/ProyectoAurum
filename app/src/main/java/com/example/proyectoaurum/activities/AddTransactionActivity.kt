package com.example.proyectoaurum.activities

import android.app.DatePickerDialog
import android.content.Intent
import android.os.Bundle
import android.widget.ArrayAdapter
import android.widget.Button
import android.widget.EditText
import android.widget.RadioButton
import android.widget.RadioGroup
import android.widget.Spinner
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.example.proyectoaurum.R
import com.example.proyectoaurum.database.AppDatabase
import com.example.proyectoaurum.database.Transaction
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

class AddTransactionActivity : AppCompatActivity() {

    private lateinit var tvTitulo: TextView
    private lateinit var radioGroupTipo: RadioGroup
    private lateinit var radioIngreso: RadioButton
    private lateinit var radioGasto: RadioButton
    private lateinit var etMonto: EditText
    private lateinit var spinnerCategoria: Spinner
    private lateinit var etDescripcion: EditText
    private lateinit var btnSeleccionarFecha: Button
    private lateinit var btnGuardar: Button

    private var selectedDate = Calendar.getInstance()
    private lateinit var categoriasGastos: Array<String>
    private lateinit var categoriasIngresos: Array<String>

    // Claves para SharedPreferences
    private val PREFS_NAME = "AurumPrefs"
    private val KEY_DINERO_ACTUAL = "dinero_actual"

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_add_transaction)
        supportActionBar?.hide()

        initViews()
        setupCategorias()
        setupDatePicker()
        setupRadioGroupListener()
        setupGuardarButton()
        setupTipoFromIntent()
    }

    private fun initViews() {

        radioGroupTipo = findViewById(R.id.radioGroupTipo)
        radioIngreso = findViewById(R.id.radioIngreso)
        radioGasto = findViewById(R.id.radioGasto)
        etMonto = findViewById(R.id.etMonto)
        spinnerCategoria = findViewById(R.id.spinnerCategoria)
        etDescripcion = findViewById(R.id.etDescripcion)
        btnSeleccionarFecha = findViewById(R.id.btnSeleccionarFecha)
        btnGuardar = findViewById(R.id.btnGuardar)

        // Obtener arrays de categorías
        categoriasGastos = resources.getStringArray(R.array.categorias_gastos)
        categoriasIngresos = resources.getStringArray(R.array.categorias_ingresos)
    }

    private fun setupCategorias() {
        updateCategoriasSpinner(true)
    }

    private fun setupRadioGroupListener() {
        radioGroupTipo.setOnCheckedChangeListener { _, checkedId ->
            when (checkedId) {
                R.id.radioIngreso -> updateCategoriasSpinner(true)
                R.id.radioGasto -> updateCategoriasSpinner(false)
            }
        }
    }

    private fun updateCategoriasSpinner(isIngreso: Boolean) {
        val categorias = if (isIngreso) categoriasIngresos else categoriasGastos
        val adapter = ArrayAdapter(this, android.R.layout.simple_spinner_item, categorias)
        adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item)
        spinnerCategoria.adapter = adapter
    }

    private fun setupDatePicker() {
        updateDateButtonText()

        btnSeleccionarFecha.setOnClickListener {
            val datePicker = DatePickerDialog(
                this,
                { _, year, month, dayOfMonth ->
                    selectedDate.set(Calendar.YEAR, year)
                    selectedDate.set(Calendar.MONTH, month)
                    selectedDate.set(Calendar.DAY_OF_MONTH, dayOfMonth)
                    updateDateButtonText()
                },
                selectedDate.get(Calendar.YEAR),
                selectedDate.get(Calendar.MONTH),
                selectedDate.get(Calendar.DAY_OF_MONTH)
            )
            datePicker.show()
        }
    }

    private fun updateDateButtonText() {
        val dateFormat = SimpleDateFormat("dd/MM/yyyy", Locale.getDefault())
        val fechaTexto = dateFormat.format(selectedDate.time)
        val hoy = Calendar.getInstance()
        val esHoy = selectedDate.get(Calendar.YEAR) == hoy.get(Calendar.YEAR) &&
                selectedDate.get(Calendar.MONTH) == hoy.get(Calendar.MONTH) &&
                selectedDate.get(Calendar.DAY_OF_MONTH) == hoy.get(Calendar.DAY_OF_MONTH)

        btnSeleccionarFecha.text = if (esHoy) "Hoy: $fechaTexto" else fechaTexto
    }

    private fun setupGuardarButton() {
        btnGuardar.setOnClickListener {
            guardarTransaccion()
        }
    }

    private fun setupTipoFromIntent() {
        val tipo = intent.getStringExtra("tipo")
        if (tipo == "Gasto") {
            radioGasto.isChecked = true
            updateCategoriasSpinner(false)
        } else {
            radioIngreso.isChecked = true
            updateCategoriasSpinner(true)
        }
    }

    private fun guardarTransaccion() {
        // 1. VALIDACIONES
        if (!validarCampos()) {
            return
        }

        // 2. OBTENER DATOS DEL FORMULARIO
        val tipo = if (radioIngreso.isChecked) "Ingreso" else "Gasto"
        val monto = etMonto.text.toString().toDouble()
        val categoria = spinnerCategoria.selectedItem.toString()
        val descripcion = etDescripcion.text.toString()

        val dateFormat = SimpleDateFormat("dd/MM/yyyy", Locale.getDefault())
        val fecha = dateFormat.format(selectedDate.time)

        // NUEVO: Timestamp actual en milisegundos
        val timestamp = System.currentTimeMillis()

        // 3. CREAR OBJETO TRANSACCIÓN
        val transaction = Transaction(
            tipo = tipo,
            monto = monto,
            categoria = categoria,
            fecha = fecha,
            descripcion = descripcion,
            timestamp = timestamp // NUEVO campo
        )

        // 4. GUARDAR EN BASE DE DATOS Y ACTUALIZAR BALANCE
        CoroutineScope(Dispatchers.IO).launch {
            try {
                // Guardar en Room Database
                val db = AppDatabase.Companion.getDatabase(this@AddTransactionActivity)
                db.transactionDao().insert(transaction)

                // Actualizar balance en SharedPreferences
                actualizarBalance(monto, tipo)

                // Éxito - volver al Dashboard
                withContext(Dispatchers.Main) {
                    Toast.makeText(
                        this@AddTransactionActivity,
                        "✅ Transacción guardada exitosamente",
                        Toast.LENGTH_SHORT
                    ).show()

                    // Crear intent para volver al Dashboard y limpiar el stack
                    val intent = Intent(this@AddTransactionActivity, DashboardActivity::class.java)
                    intent.flags = Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
                    startActivity(intent)
                    finish()
                }
            } catch (e: Exception) {
                // Error
                withContext(Dispatchers.Main) {
                    Toast.makeText(
                        this@AddTransactionActivity,
                        "❌ Error al guardar: ${e.message}",
                        Toast.LENGTH_LONG
                    ).show()
                }
            }
        }
    }

    private fun validarCampos(): Boolean {
        // Validar monto
        val montoStr = etMonto.text.toString()
        if (montoStr.isEmpty()) {
            etMonto.error = "El monto es obligatorio"
            etMonto.requestFocus()
            return false
        }

        val monto = montoStr.toDoubleOrNull()
        if (monto == null || monto <= 0) {
            etMonto.error = "Ingresa un monto válido mayor a 0"
            etMonto.requestFocus()
            return false
        }

        // Validar categoría
        if (spinnerCategoria.selectedItem == null) {
            Toast.makeText(this, "Selecciona una categoría", Toast.LENGTH_SHORT).show()
            return false
        }

        return true
    }

    private fun actualizarBalance(monto: Double, tipo: String) {
        val prefs = getSharedPreferences(PREFS_NAME, MODE_PRIVATE)
        var dineroActual = prefs.getFloat(KEY_DINERO_ACTUAL, 0.0f)

        if (tipo == "Ingreso") {
            dineroActual += monto.toFloat()
        } else {
            dineroActual -= monto.toFloat()
            // No permitir balance negativo (opcional - puedes cambiar esto)
            if (dineroActual < 0) {
                dineroActual = 0f
            }
        }

        prefs.edit().putFloat(KEY_DINERO_ACTUAL, dineroActual).apply()
    }

    // Manejar botón de retroceso
    override fun onBackPressed() {
        val intent = Intent(this, DashboardActivity::class.java)
        startActivity(intent)
        super.onBackPressed() // ✅ Agrega esta línea
        // finish() // ❌ Ya no necesitas esto porque super.onBackPressed() ya cierra la actividad
    }
}