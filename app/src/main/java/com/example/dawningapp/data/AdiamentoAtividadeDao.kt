package com.example.dawningapp.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query

@Dao
interface AdiamentoAtividadeDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun salvar(adiamento: AdiamentoAtividade)

    @Query("SELECT * FROM adiamentos_atividade")
    suspend fun listarTodos(): List<AdiamentoAtividade>

    @Query("DELETE FROM adiamentos_atividade WHERE atividadeId = :atividadeId")
    suspend fun excluirDaAtividade(atividadeId: Int)
}
