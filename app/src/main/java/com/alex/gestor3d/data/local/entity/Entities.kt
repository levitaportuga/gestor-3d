package com.alex.gestor3d.data.local.entity

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey
import com.alex.gestor3d.domain.model.ClienteBackupDto
import com.alex.gestor3d.domain.model.FilamentSpoolBackupDto
import com.alex.gestor3d.domain.model.MaterialPresetBackupDto
import com.alex.gestor3d.domain.model.OrcamentoBackupDto
import com.alex.gestor3d.domain.model.StatusProducao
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
    val pago: Boolean,
    val statusProducao: String = StatusProducao.NA_FILA.key,
    val custoProducao: Double = 0.0,
    val filamentoId: Long? = null,
    val pesoGastoG: Double = 0.0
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
        pago = pago,
        statusProducao = statusProducao,
        custoProducao = custoProducao,
        filamentoId = filamentoId,
        pesoGastoG = pesoGastoG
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
                pago = dto.pago,
                statusProducao = dto.statusProducao,
                custoProducao = dto.custoProducao,
                filamentoId = dto.filamentoId,
                pesoGastoG = dto.pesoGastoG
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
    val aprovado: Boolean,
    val custoProducao: Double = 0.0,
    val filamentoId: Long? = null,
    val pesoGastoG: Double = 0.0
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
        aprovado = aprovado,
        custoProducao = custoProducao,
        filamentoId = filamentoId,
        pesoGastoG = pesoGastoG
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
                aprovado = dto.aprovado,
                custoProducao = dto.custoProducao,
                filamentoId = dto.filamentoId,
                pesoGastoG = dto.pesoGastoG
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

@Entity(tableName = "material_presets")
data class MaterialPresetEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val nome: String,
    val precoKg: Double? = null,
    val custoHora: Double? = null,
    val taxaFalha: Double? = null,
    val margemLucro: Double? = null
) {
    fun hasSavedValues(): Boolean =
        precoKg != null || custoHora != null || taxaFalha != null || margemLucro != null

    fun toDto(): MaterialPresetBackupDto = MaterialPresetBackupDto(
        id = id,
        nome = nome,
        precoKg = precoKg,
        custoHora = custoHora,
        taxaFalha = taxaFalha,
        margemLucro = margemLucro
    )

    companion object {
        fun fromDto(dto: MaterialPresetBackupDto): MaterialPresetEntity = MaterialPresetEntity(
            id = dto.id,
            nome = dto.nome,
            precoKg = dto.precoKg,
            custoHora = dto.custoHora,
            taxaFalha = dto.taxaFalha,
            margemLucro = dto.margemLucro
        )
    }
}

@Entity(tableName = "filamentos")
data class FilamentSpoolEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val nome: String,
    val material: String,
    val corHex: String,
    val precoKg: Double,
    val pesoInicialG: Double = 1000.0,
    val pesoRestanteG: Double = 1000.0
) {
    fun toDto(): FilamentSpoolBackupDto = FilamentSpoolBackupDto(
        id = id,
        nome = nome,
        material = material,
        corHex = corHex,
        precoKg = precoKg,
        pesoInicialG = pesoInicialG,
        pesoRestanteG = pesoRestanteG
    )

    companion object {
        fun fromDto(dto: FilamentSpoolBackupDto): FilamentSpoolEntity = FilamentSpoolEntity(
            id = dto.id,
            nome = dto.nome,
            material = dto.material,
            corHex = dto.corHex,
            precoKg = dto.precoKg,
            pesoInicialG = dto.pesoInicialG,
            pesoRestanteG = dto.pesoRestanteG
        )
    }
}
