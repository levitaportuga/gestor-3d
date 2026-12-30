package com.alex.gestor3d.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import com.alex.gestor3d.data.local.entity.ClienteEntity
import com.alex.gestor3d.data.local.entity.OrcamentoEntity
import com.alex.gestor3d.data.local.entity.VendaEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface VendaDao {
    @Query("SELECT * FROM vendas ORDER BY data DESC, id DESC")
    fun observeAll(): Flow<List<VendaEntity>>

    @Query("SELECT * FROM vendas ORDER BY data ASC, id ASC")
    suspend fun getAll(): List<VendaEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(venda: VendaEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(vendas: List<VendaEntity>)

    @Query("DELETE FROM vendas WHERE id = :id")
    suspend fun deleteById(id: Long)

    @Query("DELETE FROM vendas")
    suspend fun deleteAll()
}

@Dao
interface OrcamentoDao {
    @Query("SELECT * FROM orcamentos ORDER BY data DESC, id DESC")
    fun observeAll(): Flow<List<OrcamentoEntity>>

    @Query("SELECT * FROM orcamentos ORDER BY data ASC, id ASC")
    suspend fun getAll(): List<OrcamentoEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(orcamento: OrcamentoEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(orcamentos: List<OrcamentoEntity>)

    @Query("DELETE FROM orcamentos WHERE id = :id")
    suspend fun deleteById(id: Long)

    @Query("DELETE FROM orcamentos")
    suspend fun deleteAll()
}

@Dao
interface ClienteDao {
    @Query("SELECT * FROM clientes ORDER BY nome COLLATE NOCASE ASC")
    fun observeAll(): Flow<List<ClienteEntity>>

    @Query("SELECT * FROM clientes ORDER BY nome COLLATE NOCASE ASC")
    suspend fun getAll(): List<ClienteEntity>

    @Query("SELECT * FROM clientes WHERE LOWER(nome) = LOWER(:nome) LIMIT 1")
    suspend fun findByName(nome: String): ClienteEntity?

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insert(cliente: ClienteEntity): Long

    @Update
    suspend fun update(cliente: ClienteEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(clientes: List<ClienteEntity>)

    @Query("DELETE FROM clientes WHERE id = :id")
    suspend fun deleteById(id: Long)

    @Query("DELETE FROM clientes")
    suspend fun deleteAll()
}
