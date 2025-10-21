package com.example.proyectoaurum.activities

import android.content.Context
import android.os.Bundle
import android.widget.EditText
import android.widget.ImageButton
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import com.example.proyectoaurum.R

class SavingsActivity : AppCompatActivity() {

    private lateinit var tvDineroAhorrado: TextView
    private lateinit var etAgregar: EditText
    private lateinit var etQuitar: EditText
    private lateinit var btnAgregar: ImageButton
    private lateinit var btnQuitar: ImageButton

    // Clave para guardar el dinero ahorrado
    private val PREFS_NAME = "AurumPrefs"
    private val KEY_DINERO_AHORRADO = "dinero_ahorrado"

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_savings)
        supportActionBar?.hide()

        // Vincular vistas
        tvDineroAhorrado = findViewById(R.id.tvDineroAhorrado)
        etAgregar = findViewById(R.id.etAgregar)
        etQuitar = findViewById(R.id.etQuitar)
        btnAgregar = findViewById(R.id.btnAgregar)
        btnQuitar = findViewById(R.id.btnQuitar)

        // Cargar el dinero guardado al iniciar
        val prefs = getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        var dineroAhorrado = prefs.getFloat(KEY_DINERO_AHORRADO, 0.0f)
        actualizarTexto(dineroAhorrado)

        // BOTÓN AGREGAR
        btnAgregar.setOnClickListener {
            val cantidadStr = etAgregar.text.toString()
            if (cantidadStr.isNotEmpty()) {
                val cantidad = cantidadStr.toFloat()
                dineroAhorrado += cantidad
                actualizarTexto(dineroAhorrado)
                guardarDinero(prefs, dineroAhorrado)
                etAgregar.text.clear()
            }
        }

        // BOTÓN QUITAR
        btnQuitar.setOnClickListener {
            val cantidadStr = etQuitar.text.toString()
            if (cantidadStr.isNotEmpty()) {
                val cantidad = cantidadStr.toFloat()
                dineroAhorrado -= cantidad
                if (dineroAhorrado < 0) dineroAhorrado = 0f
                actualizarTexto(dineroAhorrado)
                guardarDinero(prefs, dineroAhorrado)
                etQuitar.text.clear()
            }
        }
    }

    private fun actualizarTexto(valor: Float) {
        tvDineroAhorrado.text = "$" + String.format("%.2f", valor)
    }

    private fun guardarDinero(prefs: android.content.SharedPreferences, valor: Float) {
        val editor = prefs.edit()
        editor.putFloat(KEY_DINERO_AHORRADO, valor)
        editor.apply() // Guarda los datos
    }
}
