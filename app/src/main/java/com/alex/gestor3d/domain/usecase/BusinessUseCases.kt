package com.alex.gestor3d.domain.usecase

import com.alex.gestor3d.domain.model.Calculo3DResultado
import com.alex.gestor3d.domain.model.VendaNormalizada
import kotlin.math.max
import kotlin.math.roundToLong

fun round2(valor: Double): Double =
    if (valor.isNaN() || valor.isInfinite()) 0.0
    else (valor * 100.0).roundToLong() / 100.0

object Calculadora3DUseCase {
    fun calcular(
        itensPorMesa: Int,
        itensTotal: Int,
        pesoMesaG: Double,
        precoKg: Double,
        horas: Int,
        minutos: Int,
        custoHora: Double,
        extrasMesa: Double,
        taxaFalhaPct: Double,
        margemPct: Double
    ): Calculo3DResultado {
        val mesa = max(1, itensPorMesa).toDouble()
        val total = max(1, itensTotal).toDouble()
        val fatorQuantidade = total / mesa

        val peso = max(0.0, pesoMesaG)
        val kgPreco = max(0.0, precoKg)
        val hrs = max(0, horas).toDouble()
        val mins = max(0, minutos).toDouble()
        val horaCusto = max(0.0, custoHora)
        val extras = max(0.0, extrasMesa)
        val falhaPct = max(0.0, taxaFalhaPct)
        val margem = max(0.0, margemPct)

        val custoFilamentoMesa = (peso / 1000.0) * kgPreco
        val tempoTotalHoras = hrs + (mins / 60.0)
        val custoTempoMesa = tempoTotalHoras * horaCusto
        val subtotalMesa = custoFilamentoMesa + custoTempoMesa + extras
        val valorFalhaMesa = subtotalMesa * (falhaPct / 100.0)
        val custoTotalMesa = subtotalMesa + valorFalhaMesa

        val custoUnitario = custoTotalMesa / mesa
        val custoTotalPedido = custoUnitario * total

        val filamentoTotal = custoFilamentoMesa * fatorQuantidade
        val tempoTotal = custoTempoMesa * fatorQuantidade
        val extrasFalhaTotal = (extras + valorFalhaMesa) * fatorQuantidade

        val lucro = custoTotalPedido * (margem / 100.0)
        val precoVenda = custoTotalPedido + lucro
        val precoVendaUnitario = precoVenda / total

        return Calculo3DResultado(
            filamentoTotal = filamentoTotal,
            tempoTotal = tempoTotal,
            extrasFalhaTotal = extrasFalhaTotal,
            custoUnitario = custoUnitario,
            custoTotalPedido = custoTotalPedido,
            lucroEstimado = lucro,
            precoVenda = precoVenda,
            precoVendaUnitario = precoVendaUnitario
        )
    }
}

object NormalizarVendaUseCase {
    fun normalizar(
        qtdRaw: Int,
        precoUnitRaw: Double?,
        lucroCalculadoRaw: Double,
        valorRaw: Double,
        pagoMimRaw: Double?,
        pagoVendedorRaw: Double?,
        pagoFlag: Boolean
    ): VendaNormalizada {
        val qtd = max(1, qtdRaw)
        val lucroCalc = round2(lucroCalculadoRaw)
        val valorTotal = round2(valorRaw)
        val subtotal = if (precoUnitRaw != null) {
            round2(qtd * precoUnitRaw)
        } else {
            round2(max(0.0, valorTotal - lucroCalc))
        }
        val precoUnit = precoUnitRaw ?: (subtotal / qtd)

        val pagoMim = pagoMimRaw?.let { round2(it) } ?: if (pagoFlag) subtotal else 0.0
        val pagoVendedor = pagoVendedorRaw?.let { round2(it) } ?: if (pagoFlag) lucroCalc else 0.0

        val totalPago = round2(pagoMim + pagoVendedor)
        val faltaMim = round2(max(0.0, subtotal - pagoMim))
        val faltaVendedor = round2(max(0.0, lucroCalc - pagoVendedor))
        val faltaTotal = round2(max(0.0, valorTotal - totalPago))

        val estaPago = faltaTotal <= 0.009 && valorTotal > 0.0
        val ehParcial = !estaPago && totalPago > 0.009

        return VendaNormalizada(
            qtd = qtd,
            precoUnit = precoUnit,
            subtotal = subtotal,
            lucroCalc = lucroCalc,
            valorTotal = valorTotal,
            pagoMim = pagoMim,
            pagoVendedor = pagoVendedor,
            totalPago = totalPago,
            faltaMim = faltaMim,
            faltaVendedor = faltaVendedor,
            faltaTotal = faltaTotal,
            estaPago = estaPago,
            ehParcial = ehParcial
        )
    }
}
