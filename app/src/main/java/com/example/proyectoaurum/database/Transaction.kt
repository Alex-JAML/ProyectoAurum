package com.example.proyectoaurum.database

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "transactions")
data class Transaction(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val tipo: String,
    val monto: Double,
    val categoria: String,
    val fecha: String, // Mantenemos la fecha legible para mostrar
    val descripcion: String,
    val timestamp: Long // NUEVO: timestamp en milisegundos para ordenamiento preciso
)



