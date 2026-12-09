package com.example.dawningapp.data

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update

@Dao
interface AtividadeDao {

    @Insert
    suspend fun inserir(atividade: Atividade)

    @Update
    suspend fun atualizar(atividade: Atividade)

    @Delete
    suspend fun excluir(atividade: Atividade)

    @Query("SELECT * FROM atividades ORDER BY horario ASC")
    suspend fun listarTodas(): List<Atividade>

    @Query("""
        SELECT * FROM atividades
        WHERE ativa = 1
        AND instr(',' || diasSemana || ',', ',' || :diaSemana || ',') > 0
        ORDER BY horario ASC
    """)
    suspend fun listarPorDia(diaSemana: Int): List<Atividade>

    @Query("DELETE FROM atividades")
    suspend fun excluirTodas()

    @Query("SELECT * FROM atividades WHERE id = :id LIMIT 1")
    suspend fun buscarPorId(id: Int): Atividade?
}