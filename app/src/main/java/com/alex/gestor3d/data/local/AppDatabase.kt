package com.alex.gestor3d.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import com.alex.gestor3d.data.local.dao.ClienteDao
import com.alex.gestor3d.data.local.dao.OrcamentoDao
import com.alex.gestor3d.data.local.dao.VendaDao
import com.alex.gestor3d.data.local.entity.ClienteEntity
import com.alex.gestor3d.data.local.entity.OrcamentoEntity
import com.alex.gestor3d.data.local.entity.VendaEntity

@Database(
    entities = [
        VendaEntity::class,
        OrcamentoEntity::class,
        ClienteEntity::class
    ],
    version = 1,
    exportSchema = false
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun vendaDao(): VendaDao
    abstract fun orcamentoDao(): OrcamentoDao
    abstract fun clienteDao(): ClienteDao

    companion object {
        @Volatile
        private var INSTANCE: AppDatabase? = null

        fun getInstance(context: Context): AppDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    "gestor3d_db"
                ).build().also { INSTANCE = it }
            }
        }
    }
}
