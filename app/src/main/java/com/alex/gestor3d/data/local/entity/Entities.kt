package com.alex.gestor3d.data.local.entity

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey
import com.alex.gestor3d.domain.model.ClienteBackupDto
import com.alex.gestor3d.domain.model.OrcamentoBackupDto
import com.alex.gestor3d.domain.model.VendaBackupDto

@Entity(tableName = "vendas")
data class VendaEntity(
    @PrimaryKey val id: Long,
    val data: String,
    val cliente: String,
    val item: String,
    val qtd: Int,
    val precoUnit: Double,
    val lucroTipo: String,
    val lucroValor: Double,
    val lucroCalculado: Double,
    val valor: Double,
    val pagoMim: Double,
    val pagoVendedor: Double,
    val pago: Boolean
) {
    fun toDto(): VendaBackupDto = VendaBackupDto(
        id = id,
        data = data,
        cliente = cliente,
        item = item,
        qtd = qtd,
        precoUnit = precoUnit,
        lucroTipo = lucroTipo,
        lucroValor = lucroValor,
        lucroCalculado = lucroCalculado,
        valor = valor,
        pagoMim = pagoMim,
        pagoVendedor = pagoVendedor,
        pago = pago
    )

    companion object {
        fun fromDto(dto: VendaBackupDto): VendaEntity {
            val qtd = dto.qtd.coerceAtLeast(1)
            val lucroCalc = dto.lucroCalculado
            val total = dto.valor
            val unit = dto.precoUnit ?: ((total - lucroCalc).coerceAtLeast(0.0) / qtd)
            val pMim = dto.pagoMim ?: if (dto.pago) (unit * qtd) else 0.0
            val pVend = dto.pagoVendedor ?: if (dto.pago) lucroCalc else 0.0
            return VendaEntity(
                id = dto.id,
                data = dto.data,
                cliente = dto.cliente,
                item = dto.item,
                qtd = qtd,
                precoUnit = unit,
                lucroTipo = dto.lucroTipo,
                lucroValor = dto.lucroValor,
                lucroCalculado = lucroCalc,
                valor = total,
                pagoMim = pMim,
                pagoVendedor = pVend,
                pago = dto.pago
            )
        }
    }
}

@Entity(tableName = "orcamentos")
data class OrcamentoEntity(
    @PrimaryKey val id: Long,
    val data: String,
    val cliente: String,
    val item: String,
    val qtd: Int,
    val precoUnit: Double,
    val lucroTipo: String,
    val lucroValor: Double,
    val lucroCalculado: Double,
    val valor: Double,
    val aprovado: Boolean
) {
    fun toDto(): OrcamentoBackupDto = OrcamentoBackupDto(
        id = id,
        data = data,
        cliente = cliente,
        item = item,
        qtd = qtd,
        precoUnit = precoUnit,
        lucroTipo = lucroTipo,
        lucroValor = lucroValor,
        lucroCalculado = lucroCalculado,
        valor = valor,
        aprovado = aprovado
    )

    companion object {
        fun fromDto(dto: OrcamentoBackupDto): OrcamentoEntity {
            val qtd = dto.qtd.coerceAtLeast(1)
            val unit = dto.precoUnit ?: ((dto.valor - dto.lucroCalculado).coerceAtLeast(0.0) / qtd)
            return OrcamentoEntity(
                id = dto.id,
                data = dto.data,
                cliente = dto.cliente,
                item = dto.item,
                qtd = qtd,
                precoUnit = unit,
                lucroTipo = dto.lucroTipo,
                lucroValor = dto.lucroValor,
                lucroCalculado = dto.lucroCalculado,
                valor = dto.valor,
                aprovado = dto.aprovado
            )
        }
    }
}

@Entity(
    tableName = "clientes",
    indices = [Index(value = ["nome"], unique = true)]
)
data class ClienteEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val nome: String,
    val telefone: String = "",
    val notas: String = "",
    val criadoEm: Long = System.currentTimeMillis()
) {
    fun toDto(): ClienteBackupDto = ClienteBackupDto(
        id = id,
        nome = nome,
        telefone = telefone,
        notas = notas,
        criadoEm = criadoEm
    )

    companion object {
        fun fromDto(dto: ClienteBackupDto): ClienteEntity = ClienteEntity(
            id = dto.id,
            nome = dto.nome,
            telefone = dto.telefone,
            notas = dto.notas,
            criadoEm = if (dto.criadoEm > 0) dto.criadoEm else System.currentTimeMillis()
        )
    }
}
