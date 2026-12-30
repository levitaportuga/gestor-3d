package com.alex.gestor3d.util

import com.alex.gestor3d.domain.model.Moeda
import java.util.Locale

object CurrencyFormatter {
    fun format(valor: Double, moeda: Moeda): String {
        val safeVal = if (valor.isNaN() || valor.isInfinite()) 0.0 else valor
        return "${moeda.simbolo} ${String.format(Locale.US, "%.2f", safeVal)}"
    }

    fun formatCsvNumber(valor: Double): String {
        val safeVal = if (valor.isNaN() || valor.isInfinite()) 0.0 else valor
        return String.format(Locale.US, "%.2f", safeVal).replace('.', ',')
    }
}
