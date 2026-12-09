package com.example.dawningapp.data

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "adiamentos_atividade",
    foreignKeys = [
        ForeignKey(
            entity = Atividade::class,
            parentColumns = ["id"],
            childColumns = ["atividadeId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index(value = ["atividadeId", "dataOriginal"], unique = true)]
)
data class AdiamentoAtividade(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val atividadeId: Int,
    val dataOriginal: String,
    val dataNova: String
)
