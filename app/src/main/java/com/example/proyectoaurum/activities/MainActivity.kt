package com.example.proyectoaurum.activities

import android.content.Intent
import android.os.Bundle
import androidx.appcompat.app.AppCompatActivity
import androidx.cardview.widget.CardView
import com.example.proyectoaurum.R
import com.example.proyectoaurum.activities.AddTransactionActivity

class MainActivity : AppCompatActivity() {

    private lateinit var btnAgregarGasto: CardView
    private lateinit var btnAgregarIngreso: CardView
    private lateinit var btnAhorros: CardView
    private lateinit var btnHistorial: CardView

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        supportActionBar?.hide()
        setContentView(R.layout.activity_main)

        // Inicializa CardViews
        btnAgregarGasto = findViewById(R.id.btnAgregarGasto)
        btnAgregarIngreso = findViewById(R.id.btnAgregarIngreso)
        btnAhorros = findViewById(R.id.btnAhorros)
        btnHistorial = findViewById(R.id.btnHistorial)

        // Click listeners
        btnAgregarGasto.setOnClickListener {
            val intent = Intent(this, AddTransactionActivity::class.java)
            intent.putExtra("tipo", "Gasto")
            startActivity(intent)
        }

        btnAgregarIngreso.setOnClickListener {
            val intent = Intent(this, SavingsActivity::class.java)
            intent.putExtra("tipo", "Ingreso")
            startActivity(intent)
        }

        btnAhorros.setOnClickListener {
            val intent = Intent(this, SavingsActivity::class.java)
            startActivity(intent)
        }

        btnHistorial.setOnClickListener {
            val intent = Intent(this, HistoryActivity::class.java)
            startActivity(intent)
        }
    }
}
