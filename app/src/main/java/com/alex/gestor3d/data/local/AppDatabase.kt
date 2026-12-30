package com.alex.gestor3d.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import com.alex.gestor3d.data.local.dao.ClienteDao
import com.alex.gestor3d.data.local.dao.FilamentSpoolDao
import com.alex.gestor3d.data.local.dao.MaterialPresetDao
import com.alex.gestor3d.data.local.dao.OrcamentoDao
import com.alex.gestor3d.data.local.dao.VendaDao
import com.alex.gestor3d.data.local.entity.ClienteEntity
import com.alex.gestor3d.data.local.entity.FilamentSpoolEntity
import com.alex.gestor3d.data.local.entity.MaterialPresetEntity
import com.alex.gestor3d.data.local.entity.OrcamentoEntity
import com.alex.gestor3d.data.local.entity.VendaEntity

@Database(
    entities = [
        VendaEntity::class,
        OrcamentoEntity::class,
        ClienteEntity::class,
        MaterialPresetEntity::class,
        FilamentSpoolEntity::class
    ],
    version = 3,
    exportSchema = false
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun vendaDao(): VendaDao
    abstract fun orcamentoDao(): OrcamentoDao
    abstract fun clienteDao(): ClienteDao
    abstract fun materialPresetDao(): MaterialPresetDao
    abstract fun filamentSpoolDao(): FilamentSpoolDao

    companion object {
        @Volatile
        private var INSTANCE: AppDatabase? = null

        private val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE vendas ADD COLUMN statusProducao TEXT NOT NULL DEFAULT 'na_fila'")
                db.execSQL("ALTER TABLE vendas ADD COLUMN custoProducao REAL NOT NULL DEFAULT 0.0")
                db.execSQL("ALTER TABLE orcamentos ADD COLUMN custoProducao REAL NOT NULL DEFAULT 0.0")
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS material_presets (
                        id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        nome TEXT NOT NULL,
                        precoKg REAL NOT NULL,
                        custoHora REAL NOT NULL,
                        taxaFalha REAL NOT NULL
                    )
                    """.trimIndent()
                )
            }
        }

        private val MIGRATION_2_3 = object : Migration(2, 3) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE vendas ADD COLUMN filamentoId INTEGER")
                db.execSQL("ALTER TABLE vendas ADD COLUMN pesoGastoG REAL NOT NULL DEFAULT 0.0")
                db.execSQL("ALTER TABLE orcamentos ADD COLUMN filamentoId INTEGER")
                db.execSQL("ALTER TABLE orcamentos ADD COLUMN pesoGastoG REAL NOT NULL DEFAULT 0.0")
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS filamentos (
                        id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        nome TEXT NOT NULL,
                        material TEXT NOT NULL,
                        corHex TEXT NOT NULL,
                        precoKg REAL NOT NULL,
                        pesoInicialG REAL NOT NULL,
                        pesoRestanteG REAL NOT NULL
                    )
                    """.trimIndent()
                )
            }
        }

        fun getInstance(context: Context): AppDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    "gestor3d_db"
                )
                    .addMigrations(MIGRATION_1_2, MIGRATION_2_3)
                    .build()
                    .also { INSTANCE = it }
            }
        }
    }
}
