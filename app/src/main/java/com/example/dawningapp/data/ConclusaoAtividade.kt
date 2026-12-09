package com.example.dawningapp.data

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index

@Entity(
    tableName = "conclusoes_atividade",
    foreignKeys = [
        ForeignKey(
            entity = Atividade::class,
            parentColumns = ["id"],
            childColumns = ["atividadeId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [
        Index(value = ["atividadeId", "data"], unique = true)
    ]
)
data class ConclusaoAtividade(
    val atividadeId: Int,

    val data: String,

    val concluida: Boolean,

    @androidx.room.PrimaryKey(autoGenerate = true)
    val id: Int = 0
)