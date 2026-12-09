package com.example.dawningapp.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

@Database(
    entities = [
        Atividade::class,
        ConclusaoAtividade::class,
        Evento::class,
        AdiamentoAtividade::class
    ],
    version = 4,
    exportSchema = false
)
abstract class DawningDatabase : RoomDatabase() {

    abstract fun atividadeDao(): AtividadeDao

    abstract fun conclusaoAtividadeDao(): ConclusaoAtividadeDao

    abstract fun eventoDao(): EventoDao

    abstract fun adiamentoAtividadeDao(): AdiamentoAtividadeDao

    companion object {

        private val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(database: SupportSQLiteDatabase) {
                database.execSQL("ALTER TABLE atividades ADD COLUMN descricao TEXT NOT NULL DEFAULT ''")
                database.execSQL("ALTER TABLE atividades ADD COLUMN prioridade TEXT NOT NULL DEFAULT 'Média'")
                database.execSQL("ALTER TABLE atividades ADD COLUMN tipo TEXT NOT NULL DEFAULT 'Hábito'")
            }
        }

        private val MIGRATION_2_3 = object : Migration(2, 3) {
            override fun migrate(database: SupportSQLiteDatabase) {
                database.execSQL("""
                    CREATE TABLE IF NOT EXISTS adiamentos_atividade (
                        id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        atividadeId INTEGER NOT NULL,
                        dataOriginal TEXT NOT NULL,
                        dataNova TEXT NOT NULL,
                        FOREIGN KEY(atividadeId) REFERENCES atividades(id) ON UPDATE NO ACTION ON DELETE CASCADE
                    )
                """.trimIndent())
                database.execSQL("CREATE UNIQUE INDEX IF NOT EXISTS index_adiamentos_atividade_atividadeId_dataOriginal ON adiamentos_atividade(atividadeId, dataOriginal)")
            }
        }

        private val MIGRATION_3_4 = object : Migration(3, 4) {
            override fun migrate(database: SupportSQLiteDatabase) {
                database.execSQL("ALTER TABLE atividades ADD COLUMN recorrencia TEXT NOT NULL DEFAULT 'semanal'")
                database.execSQL("ALTER TABLE atividades ADD COLUMN diaMes INTEGER NOT NULL DEFAULT 1")
                database.execSQL("ALTER TABLE atividades ADD COLUMN lembreteMinutosAntes INTEGER")
            }
        }

        @Volatile
        private var INSTANCE: DawningDatabase? = null

        fun getDatabase(context: Context): DawningDatabase {

            return INSTANCE ?: synchronized(this) {

                val instancia = Room.databaseBuilder(
                    context.applicationContext,
                    DawningDatabase::class.java,
                    "dawning_database"
                ).addMigrations(MIGRATION_1_2, MIGRATION_2_3, MIGRATION_3_4).build()

                INSTANCE = instancia

                instancia
            }
        }
    }
}