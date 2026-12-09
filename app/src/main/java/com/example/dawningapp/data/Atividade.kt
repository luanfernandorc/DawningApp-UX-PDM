package com.example.dawningapp.data

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "atividades")
data class Atividade(
    @PrimaryKey(autoGenerate = true)
    val id: Int = 0,

    val nome: String,

    val horario: String,

    val categoria: String,

    val descricao: String = "",

    val prioridade: String = "Média",

    val tipo: String = "Hábito",

    val diasSemana: String = "1,2,3,4,5,6,7",

    val ativa: Boolean = true,

    // "semanal" (usa diasSemana) ou "mensal" (usa diaMes)
    val recorrencia: String = "semanal",

    val diaMes: Int = 1,

    val lembreteMinutosAntes: Int? = null
) {
    /** Indica se a atividade acontece na data informada (RF14 - recorrência mensal). */
    fun ocorreEm(cal: java.util.Calendar): Boolean {
        if (recorrencia == "mensal") {
            val ultimo = cal.getActualMaximum(java.util.Calendar.DAY_OF_MONTH)
            return cal.get(java.util.Calendar.DAY_OF_MONTH) == minOf(diaMes.coerceAtLeast(1), ultimo)
        }
        val dia = (cal.get(java.util.Calendar.DAY_OF_WEEK) + 5) % 7 + 1
        return diasSemana.split(",").any { it.trim() == dia.toString() }
    }
}