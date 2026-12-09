package com.example.dawningapp.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query

@Dao
interface ConclusaoAtividadeDao {

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun salvar(conclusao: ConclusaoAtividade)

    @Query("SELECT * FROM conclusoes_atividade")
    suspend fun listarTodas(): List<ConclusaoAtividade>

    @Query("""
        SELECT * FROM conclusoes_atividade
        WHERE atividadeId = :atividadeId
        AND data = :data
        LIMIT 1
    """)
    suspend fun buscar(
        atividadeId: Int,
        data: String
    ): ConclusaoAtividade?

    @Query("""
    SELECT * FROM conclusoes_atividade
    WHERE data = :data
""")
    suspend fun listarPorData(data: String): List<ConclusaoAtividade>

    @Query("DELETE FROM conclusoes_atividade")
    suspend fun excluirTodas()

    @Query("""
        DELETE FROM conclusoes_atividade
        WHERE atividadeId = :atividadeId
        AND data = :data
    """)
    suspend fun remover(
        atividadeId: Int,
        data: String
    )
}