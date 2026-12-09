package com.example.dawningapp.data

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Update

@Dao
interface EventoDao {

    @Insert
    suspend fun inserir(evento: Evento)

    @Update
    suspend fun atualizar(evento: Evento)

    @Delete
    suspend fun excluir(evento: Evento)

    @Query("""
        SELECT * FROM eventos
        WHERE data = :data
        ORDER BY horario ASC
    """)
    suspend fun listarPorData(data: String): List<Evento>

    @Query("SELECT * FROM eventos ORDER BY data ASC, horario ASC")
    suspend fun listarTodos(): List<Evento>

    @Query("""
        SELECT * FROM eventos
        WHERE titulo LIKE '%' || :pesquisa || '%'
        ORDER BY data ASC
    """)
    suspend fun pesquisar(pesquisa: String): List<Evento>

    @Query("DELETE FROM eventos")
    suspend fun excluirTodas()

    @Query("SELECT * FROM eventos WHERE id = :id LIMIT 1")
    suspend fun buscarPorId(id: Int): Evento?
}