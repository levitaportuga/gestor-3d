package com.alex.gestor3d.domain.model

import kotlinx.serialization.Serializable

enum class Moeda(
    val codigo: String,
    val simbolo: String,
    val nomeExibicao: String
) {
    EUR("EUR", "€", "Euro (€)"),
    BRL("BRL", "R$", "Real (R$)"),
    USD("USD", "$", "Dólar ($)"),
    GBP("GBP", "£", "Libra (£)");

    companion object {
        fun fromCodigo(codigo: String): Moeda =
            entries.find { it.codigo == codigo } ?: EUR
    }
}

enum class IdiomaApp(val tag: String) {
    SISTEMA(""),
    PT("pt"),
    EN("en"),
    ES("es");

    companion object {
        fun fromTag(tag: String): IdiomaApp =
            entries.find { it.tag == tag } ?: SISTEMA
    }
}

enum class TemaApp(val key: String) {
    SISTEMA("system"),
    ESCURO("dark"),
    CLARO("light");

    companion object {
        fun fromKey(key: String): TemaApp =
            entries.find { it.key == key } ?: ESCURO
    }
}

enum class TipoLucro(val key: String) {
    NENHUM("nenhum"),
    PERCENTUAL("percentual"),
    FIXO("fixo");

    companion object {
        fun fromKey(key: String): TipoLucro =
            entries.find { it.key == key } ?: NENHUM
    }
}

enum class StatusProducao(val key: String) {
    NA_FILA("na_fila"),
    IMPRIMINDO("imprimindo"),
    ACABAMENTO("acabamento"),
    PRONTO("pronto");

    fun next(): StatusProducao = when (this) {
        NA_FILA -> IMPRIMINDO
        IMPRIMINDO -> ACABAMENTO
        ACABAMENTO -> PRONTO
        PRONTO -> NA_FILA
    }

    companion object {
        fun fromKey(key: String): StatusProducao =
            entries.find { it.key == key } ?: NA_FILA
    }
}

@Serializable
data class PadroesCalculadora(
    val precoKg: Double = 20.0,
    val custoHora: Double = 0.50,
    val taxaFalha: Double = 10.0,
    val margemLucro: Double = 100.0
)

data class Calculo3DResultado(
    val filamentoTotal: Double = 0.0,
    val tempoTotal: Double = 0.0,
    val extrasFalhaTotal: Double = 0.0,
    val custoUnitario: Double = 0.0,
    val custoTotalPedido: Double = 0.0,
    val lucroEstimado: Double = 0.0,
    val precoVenda: Double = 0.0,
    val precoVendaUnitario: Double = 0.0
)

data class VendaNormalizada(
    val qtd: Int,
    val precoUnit: Double,
    val subtotal: Double,
    val lucroCalc: Double,
    val valorTotal: Double,
    val pagoMim: Double,
    val pagoVendedor: Double,
    val totalPago: Double,
    val faltaMim: Double,
    val faltaVendedor: Double,
    val faltaTotal: Double,
    val estaPago: Boolean,
    val ehParcial: Boolean
)

enum class CloudStatus {
    DISCONNECTED,
    ONLINE,
    SYNCING,
    OFFLINE
}

@Serializable
data class VendaBackupDto(
    val id: Long,
    val data: String,
    val cliente: String,
    val item: String,
    val qtd: Int = 1,
    val precoUnit: Double? = null,
    val lucroTipo: String = "nenhum",
    val lucroValor: Double = 0.0,
    val lucroCalculado: Double = 0.0,
    val valor: Double = 0.0,
    val pagoMim: Double? = null,
    val pagoVendedor: Double? = null,
    val pago: Boolean = false,
    val statusProducao: String = "na_fila",
    val custoProducao: Double = 0.0,
    val filamentoId: Long? = null,
    val pesoGastoG: Double = 0.0
)

@Serializable
data class OrcamentoBackupDto(
    val id: Long,
    val data: String,
    val cliente: String,
    val item: String,
    val qtd: Int = 1,
    val precoUnit: Double? = null,
    val lucroTipo: String = "nenhum",
    val lucroValor: Double = 0.0,
    val lucroCalculado: Double = 0.0,
    val valor: Double = 0.0,
    val aprovado: Boolean = false,
    val custoProducao: Double = 0.0,
    val filamentoId: Long? = null,
    val pesoGastoG: Double = 0.0
)

@Serializable
data class ClienteBackupDto(
    val id: Long = 0,
    val nome: String,
    val telefone: String = "",
    val notas: String = "",
    val criadoEm: Long = 0
)

@Serializable
data class MaterialPresetBackupDto(
    val id: Long = 0,
    val nome: String,
    val precoKg: Double? = null,
    val custoHora: Double? = null,
    val taxaFalha: Double? = null,
    val margemLucro: Double? = null
)

@Serializable
data class FilamentSpoolBackupDto(
    val id: Long = 0,
    val nome: String,
    val material: String = "PLA",
    val corHex: String = "#38BDF8",
    val precoKg: Double = 20.0,
    val pesoInicialG: Double = 1000.0,
    val pesoRestanteG: Double = 1000.0
)

@Serializable
data class BackupPayload(
    val version: Int = 3,
    val updatedAt: Long = 0L,
    val padroes: PadroesCalculadora = PadroesCalculadora(),
    val storeName: String = "",
    val storeWhatsapp: String = "",
    val storeInstagram: String = "",
    val storeTiktok: String = "",
    val storeFooter: String = "",
    val storeLogoBase64: String = "",
    val clientes: List<ClienteBackupDto> = emptyList(),
    val orcamentos: List<OrcamentoBackupDto> = emptyList(),
    val vendas: List<VendaBackupDto> = emptyList(),
    val presets: List<MaterialPresetBackupDto> = emptyList(),
    val filamentos: List<FilamentSpoolBackupDto> = emptyList()
)
