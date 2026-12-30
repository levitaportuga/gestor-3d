package com.alex.gestor3d.ui.screens.sales

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuAnchorType
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.alex.gestor3d.R
import com.alex.gestor3d.data.local.entity.VendaEntity
import com.alex.gestor3d.domain.model.Moeda
import com.alex.gestor3d.domain.model.TipoLucro
import com.alex.gestor3d.domain.usecase.NormalizarVendaUseCase
import com.alex.gestor3d.domain.usecase.round2
import com.alex.gestor3d.ui.MainViewModel
import com.alex.gestor3d.ui.TransferDraft
import com.alex.gestor3d.ui.components.KpiCard
import com.alex.gestor3d.ui.components.ResultLine
import com.alex.gestor3d.ui.components.ResultTotalLine
import com.alex.gestor3d.ui.theme.DangerRed
import com.alex.gestor3d.ui.theme.OrangeHighlight
import com.alex.gestor3d.ui.theme.SuccessGreen
import com.alex.gestor3d.ui.theme.WarningAmber
import com.alex.gestor3d.util.CurrencyFormatter
import java.util.Locale

private enum class FiltroVenda { TODAS, PENDENTES, PAGAS }

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun VendasScreen(
    viewModel: MainViewModel,
    vendas: List<VendaEntity>,
    draft: TransferDraft?,
    moeda: Moeda
) {
    var editingId by rememberSaveable { mutableStateOf<Long?>(null) }
    var data by rememberSaveable { mutableStateOf(viewModel.todayDate()) }
    var cliente by rememberSaveable { mutableStateOf("") }
    var item by rememberSaveable { mutableStateOf("") }
    var qtd by rememberSaveable { mutableStateOf("1") }
    var precoUnit by rememberSaveable { mutableStateOf("") }
    var lucroTipo by rememberSaveable { mutableStateOf(TipoLucro.NENHUM.key) }
    var lucroValor by rememberSaveable { mutableStateOf("") }
    var pagoTotalCheck by rememberSaveable { mutableStateOf(false) }
    var pagoMimInput by rememberSaveable { mutableStateOf("") }
    var pagoVendInput by rememberSaveable { mutableStateOf("") }

    var filtro by rememberSaveable { mutableStateOf(FiltroVenda.TODAS) }
    var busca by rememberSaveable { mutableStateOf("") }

    val openPayBoxes = remember { mutableStateMapOf<Long, Boolean>() }
    val partialMimInputs = remember { mutableStateMapOf<Long, String>() }
    val partialVendInputs = remember { mutableStateMapOf<Long, String>() }

    var deleteTarget by remember { mutableStateOf<VendaEntity?>(null) }
    var unpayTarget by remember { mutableStateOf<VendaEntity?>(null) }

    LaunchedEffect(draft) {
        if (draft != null) {
            editingId = null
            data = viewModel.todayDate()
            if (draft.item.isNotBlank()) item = draft.item
            qtd = draft.qtd.toString()
            precoUnit = String.format(Locale.US, "%.2f", draft.precoUnit)
            viewModel.consumeSaleDraft()
        }
    }

    val qtdNum = (qtd.toIntOrNull() ?: 1).coerceAtLeast(1)
    val unitNum = (precoUnit.replace(",", ".").toDoubleOrNull() ?: 0.0).coerceAtLeast(0.0)
    val tipoEnum = TipoLucro.fromKey(lucroTipo)
    val lValNum = (lucroValor.replace(",", ".").toDoubleOrNull() ?: 0.0).coerceAtLeast(0.0)

    val subtotal = round2(qtdNum * unitNum)
    val lucroCalculado = when (tipoEnum) {
        TipoLucro.NENHUM -> 0.0
        TipoLucro.PERCENTUAL -> round2(subtotal * (lValNum / 100.0))
        TipoLucro.FIXO -> round2(lValNum)
    }
    val valorTotal = round2(subtotal + lucroCalculado)

    val pMim = round2((pagoMimInput.replace(",", ".").toDoubleOrNull() ?: 0.0).coerceAtLeast(0.0))
    val pVend = round2((pagoVendInput.replace(",", ".").toDoubleOrNull() ?: 0.0).coerceAtLeast(0.0))
    val totalPago = round2(pMim + pVend)
    val faltaPagar = round2((valorTotal - totalPago).coerceAtLeast(0.0))

    // KPIs globais
    var kpiPendente = 0.0
    var kpiPago = 0.0
    var kpiMimPago = 0.0
    var kpiMimFalta = 0.0
    var kpiVendPago = 0.0
    var kpiVendFalta = 0.0

    vendas.forEach { v ->
        val n = NormalizarVendaUseCase.normalizar(
            v.qtd, v.precoUnit, v.lucroCalculado, v.valor, v.pagoMim, v.pagoVendedor, v.pago
        )
        kpiPendente += n.faltaTotal
        kpiPago += n.totalPago
        kpiMimPago += n.pagoMim
        kpiMimFalta += n.faltaMim
        kpiVendPago += n.pagoVendedor
        kpiVendFalta += n.faltaVendedor
    }

    val filtradas = remember(vendas, filtro, busca) {
        val q = busca.trim().lowercase()
        vendas.filter { v ->
            val n = NormalizarVendaUseCase.normalizar(
                v.qtd, v.precoUnit, v.lucroCalculado, v.valor, v.pagoMim, v.pagoVendedor, v.pago
            )
            val passFilter = when (filtro) {
                FiltroVenda.TODAS -> true
                FiltroVenda.PENDENTES -> !n.estaPago
                FiltroVenda.PAGAS -> n.estaPago
            }
            val passSearch = q.isEmpty() || "${v.cliente} ${v.item}".lowercase().contains(q)
            passFilter && passSearch
        }
    }

    fun clearForm() {
        editingId = null
        data = viewModel.todayDate()
        cliente = ""
        item = ""
        qtd = "1"
        precoUnit = ""
        lucroTipo = TipoLucro.NENHUM.key
        lucroValor = ""
        pagoTotalCheck = false
        pagoMimInput = ""
        pagoVendInput = ""
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item { Spacer(modifier = Modifier.height(4.dp)) }

        // KPIs 2x2
        item {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    KpiCard(
                        title = stringResource(R.string.sales_kpi_receivable),
                        value = CurrencyFormatter.format(kpiPendente, moeda),
                        valueColor = WarningAmber,
                        modifier = Modifier.weight(1f)
                    )
                    KpiCard(
                        title = stringResource(R.string.sales_kpi_received),
                        value = CurrencyFormatter.format(kpiPago, moeda),
                        valueColor = SuccessGreen,
                        modifier = Modifier.weight(1f)
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    KpiCard(
                        title = stringResource(R.string.sales_kpi_for_me),
                        value = CurrencyFormatter.format(kpiMimPago, moeda),
                        valueColor = MaterialTheme.colorScheme.primary,
                        subtitle = stringResource(R.string.sales_kpi_missing, CurrencyFormatter.format(kpiMimFalta, moeda)),
                        modifier = Modifier.weight(1f)
                    )
                    KpiCard(
                        title = stringResource(R.string.sales_kpi_for_seller),
                        value = CurrencyFormatter.format(kpiVendPago, moeda),
                        valueColor = OrangeHighlight,
                        subtitle = stringResource(R.string.sales_kpi_missing, CurrencyFormatter.format(kpiVendFalta, moeda)),
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }

        // Formulário Nova/Editar Venda
        item {
            val isEditing = editingId != null
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(
                    width = if (isEditing) 2.dp else 1.dp,
                    color = if (isEditing) WarningAmber else MaterialTheme.colorScheme.outline
                ),
                shape = RoundedCornerShape(14.dp)
            ) {
                Column(
                    modifier = Modifier.padding(15.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = stringResource(if (isEditing) R.string.sale_edit_title else R.string.sale_new_title),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )

                    OutlinedTextField(
                        value = data,
                        onValueChange = { data = it },
                        label = { Text(stringResource(R.string.field_date)) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = cliente,
                        onValueChange = { cliente = it },
                        label = { Text(stringResource(R.string.field_client_name)) },
                        placeholder = { Text(stringResource(R.string.field_client_hint)) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = item,
                        onValueChange = { item = it },
                        label = { Text(stringResource(R.string.field_item)) },
                        placeholder = { Text(stringResource(R.string.field_item_hint)) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )

                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        OutlinedTextField(
                            value = qtd,
                            onValueChange = { qtd = it },
                            label = { Text(stringResource(R.string.field_qty)) },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = precoUnit,
                            onValueChange = { precoUnit = it },
                            label = { Text(stringResource(R.string.field_unit_price, moeda.simbolo)) },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        var expanded by remember { mutableStateOf(false) }
                        val tipoLabel = when (tipoEnum) {
                            TipoLucro.NENHUM -> stringResource(R.string.profit_none)
                            TipoLucro.PERCENTUAL -> stringResource(R.string.profit_percent)
                            TipoLucro.FIXO -> stringResource(R.string.profit_fixed, moeda.simbolo)
                        }
                        ExposedDropdownMenuBox(
                            expanded = expanded,
                            onExpandedChange = { expanded = !expanded },
                            modifier = Modifier.weight(1f)
                        ) {
                            OutlinedTextField(
                                value = tipoLabel,
                                onValueChange = {},
                                readOnly = true,
                                label = { Text(stringResource(R.string.field_seller_profit)) },
                                trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = expanded) },
                                modifier = Modifier
                                    .menuAnchor(MenuAnchorType.PrimaryNotEditable)
                                    .fillMaxWidth()
                            )
                            ExposedDropdownMenu(
                                expanded = expanded,
                                onDismissRequest = { expanded = false }
                            ) {
                                DropdownMenuItem(
                                    text = { Text(stringResource(R.string.profit_none)) },
                                    onClick = {
                                        lucroTipo = TipoLucro.NENHUM.key
                                        lucroValor = ""
                                        expanded = false
                                    }
                                )
                                DropdownMenuItem(
                                    text = { Text(stringResource(R.string.profit_percent)) },
                                    onClick = {
                                        lucroTipo = TipoLucro.PERCENTUAL.key
                                        expanded = false
                                    }
                                )
                                DropdownMenuItem(
                                    text = { Text(stringResource(R.string.profit_fixed, moeda.simbolo)) },
                                    onClick = {
                                        lucroTipo = TipoLucro.FIXO.key
                                        expanded = false
                                    }
                                )
                            }
                        }

                        if (tipoEnum != TipoLucro.NENHUM) {
                            OutlinedTextField(
                                value = lucroValor,
                                onValueChange = { lucroValor = it },
                                label = {
                                    Text(
                                        if (tipoEnum == TipoLucro.PERCENTUAL)
                                            stringResource(R.string.field_addition_percent)
                                        else
                                            stringResource(R.string.field_addition_fixed, moeda.simbolo)
                                    )
                                },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                singleLine = true,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }

                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                val next = !pagoTotalCheck
                                pagoTotalCheck = next
                                if (next) {
                                    pagoMimInput = String.format(Locale.US, "%.2f", subtotal)
                                    pagoVendInput = String.format(Locale.US, "%.2f", lucroCalculado)
                                } else {
                                    pagoMimInput = ""
                                    pagoVendInput = ""
                                }
                            },
                        shape = RoundedCornerShape(10.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Checkbox(
                                checked = pagoTotalCheck,
                                onCheckedChange = { next ->
                                    pagoTotalCheck = next
                                    if (next) {
                                        pagoMimInput = String.format(Locale.US, "%.2f", subtotal)
                                        pagoVendInput = String.format(Locale.US, "%.2f", lucroCalculado)
                                    } else {
                                        pagoMimInput = ""
                                        pagoVendInput = ""
                                    }
                                }
                            )
                            Column {
                                Text(stringResource(R.string.sale_paid_full), fontWeight = FontWeight.Bold, style = MaterialTheme.typography.bodyMedium)
                                Text(
                                    stringResource(R.string.sale_paid_full_hint),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        OutlinedTextField(
                            value = pagoMimInput,
                            onValueChange = {
                                pagoMimInput = it
                                val m = it.replace(",", ".").toDoubleOrNull() ?: 0.0
                                pagoTotalCheck = valorTotal > 0 && (m + pVend) >= (valorTotal - 0.009)
                            },
                            label = { Text(stringResource(R.string.sale_paid_me, moeda.simbolo)) },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = pagoVendInput,
                            onValueChange = {
                                pagoVendInput = it
                                val v = it.replace(",", ".").toDoubleOrNull() ?: 0.0
                                pagoTotalCheck = valorTotal > 0 && (pMim + v) >= (valorTotal - 0.009)
                            },
                            label = { Text(stringResource(R.string.sale_paid_seller, moeda.simbolo)) },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                    }

                    Card(
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.35f)),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.4f)),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Column(modifier = Modifier.padding(12.dp)) {
                            ResultLine(
                                label = stringResource(R.string.summary_my_part),
                                value = CurrencyFormatter.format(subtotal, moeda)
                            )
                            if (tipoEnum != TipoLucro.NENHUM && lucroCalculado > 0) {
                                val suffix = if (tipoEnum == TipoLucro.PERCENTUAL) " (${lValNum}%)" else ""
                                ResultLine(
                                    label = stringResource(R.string.summary_seller_part),
                                    value = "+ ${CurrencyFormatter.format(lucroCalculado, moeda)}$suffix",
                                    valueColor = OrangeHighlight
                                )
                            }
                            ResultTotalLine(
                                label = stringResource(R.string.sale_final_value),
                                value = CurrencyFormatter.format(valorTotal, moeda)
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.5f))
                            Spacer(modifier = Modifier.height(4.dp))
                            ResultLine(
                                label = stringResource(R.string.sale_already_paid),
                                value = CurrencyFormatter.format(totalPago, moeda),
                                valueColor = SuccessGreen
                            )
                            ResultLine(
                                label = stringResource(R.string.sale_remaining),
                                value = CurrencyFormatter.format(faltaPagar, moeda),
                                valueColor = WarningAmber
                            )
                        }
                    }

                    Button(
                        onClick = {
                            if (data.isBlank() || cliente.isBlank() || item.isBlank() || valorTotal <= 0.0) {
                                viewModel.emitMessage(R.string.msg_fill_required)
                            } else {
                                viewModel.saveVenda(
                                    VendaEntity(
                                        id = editingId ?: System.currentTimeMillis(),
                                        data = data.trim(),
                                        cliente = cliente.trim(),
                                        item = item.trim(),
                                        qtd = qtdNum,
                                        precoUnit = unitNum,
                                        lucroTipo = lucroTipo,
                                        lucroValor = lValNum,
                                        lucroCalculado = lucroCalculado,
                                        valor = valorTotal,
                                        pagoMim = pMim,
                                        pagoVendedor = pVend,
                                        pago = faltaPagar <= 0.009
                                    )
                                )
                                viewModel.emitMessage(if (isEditing) R.string.msg_sale_updated else R.string.msg_sale_saved)
                                clearForm()
                            }
                        },
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(10.dp)
                    ) {
                        Text(stringResource(if (isEditing) R.string.sale_update_btn else R.string.sale_save_btn))
                    }

                    if (isEditing) {
                        OutlinedButton(
                            onClick = { clearForm() },
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(10.dp)
                        ) {
                            Text(stringResource(R.string.action_cancel_edit))
                        }
                    }
                }
            }
        }

        // Filtros e Busca
        item {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(
                        selected = filtro == FiltroVenda.TODAS,
                        onClick = { filtro = FiltroVenda.TODAS },
                        label = { Text(stringResource(R.string.sale_filter_all)) },
                        modifier = Modifier.weight(1f)
                    )
                    FilterChip(
                        selected = filtro == FiltroVenda.PENDENTES,
                        onClick = { filtro = FiltroVenda.PENDENTES },
                        label = { Text(stringResource(R.string.sale_filter_pending)) },
                        modifier = Modifier.weight(1f)
                    )
                    FilterChip(
                        selected = filtro == FiltroVenda.PAGAS,
                        onClick = { filtro = FiltroVenda.PAGAS },
                        label = { Text(stringResource(R.string.sale_filter_paid)) },
                        modifier = Modifier.weight(1f)
                    )
                }

                OutlinedTextField(
                    value = busca,
                    onValueChange = { busca = it },
                    placeholder = { Text(stringResource(R.string.sale_search_hint)) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }

        if (filtradas.isEmpty()) {
            item {
                Text(
                    text = stringResource(R.string.sale_empty),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    style = MaterialTheme.typography.bodyMedium,
                    modifier = Modifier.padding(vertical = 16.dp)
                )
            }
        } else {
            items(filtradas, key = { it.id }) { v ->
                val n = NormalizarVendaUseCase.normalizar(
                    v.qtd, v.precoUnit, v.lucroCalculado, v.valor, v.pagoMim, v.pagoVendedor, v.pago
                )
                val statusColor = when {
                    n.estaPago -> SuccessGreen
                    n.ehParcial -> MaterialTheme.colorScheme.primary
                    else -> WarningAmber
                }
                val statusLabel = when {
                    n.estaPago -> stringResource(R.string.sale_status_paid)
                    n.ehParcial -> stringResource(R.string.sale_status_partial)
                    else -> stringResource(R.string.sale_status_pending)
                }
                val payBoxOpen = openPayBoxes[v.id] == true

                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, statusColor.copy(alpha = 0.65f)),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Column(modifier = Modifier.padding(13.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.Top
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(v.cliente, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleSmall)
                                Text(v.item, color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodySmall)
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = stringResource(R.string.label_qty_unit, n.qtd, CurrencyFormatter.format(n.precoUnit, moeda)),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                if (n.lucroCalc > 0) {
                                    Text(
                                        text = stringResource(R.string.label_seller_tag, CurrencyFormatter.format(n.lucroCalc, moeda)),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = SuccessGreen,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                }
                            }
                            Column(horizontalAlignment = Alignment.End) {
                                Text(
                                    text = CurrencyFormatter.format(n.valorTotal, moeda),
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = MaterialTheme.colorScheme.primary
                                )
                                if (!n.estaPago) {
                                    Text(
                                        text = stringResource(R.string.sale_missing_tag, CurrencyFormatter.format(n.faltaTotal, moeda)),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = WarningAmber,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                        }

                        // Divisão de pagamentos
                        Spacer(modifier = Modifier.height(8.dp))
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 10.dp, vertical = 8.dp),
                                verticalArrangement = Arrangement.spacedBy(3.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(stringResource(R.string.sale_split_mine), style = MaterialTheme.typography.labelSmall)
                                    Text(
                                        stringResource(
                                            R.string.sale_split_progress,
                                            CurrencyFormatter.format(n.pagoMim, moeda),
                                            CurrencyFormatter.format(n.subtotal, moeda)
                                        ),
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                                if (n.lucroCalc > 0 || n.pagoVendedor > 0) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Text(stringResource(R.string.sale_split_seller), style = MaterialTheme.typography.labelSmall)
                                        Text(
                                            stringResource(
                                                R.string.sale_split_progress,
                                                CurrencyFormatter.format(n.pagoVendedor, moeda),
                                                CurrencyFormatter.format(n.lucroCalc, moeda)
                                            ),
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.Bold,
                                            color = OrangeHighlight
                                        )
                                    }
                                }
                            }
                        }

                        // Painel de abatimento parcial
                        if (payBoxOpen) {
                            Spacer(modifier = Modifier.height(8.dp))
                            Card(
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.3f)),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.5f)),
                                shape = RoundedCornerShape(10.dp)
                            ) {
                                Column(
                                    modifier = Modifier.padding(10.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Text(
                                        stringResource(R.string.sale_partial_title),
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        OutlinedTextField(
                                            value = partialMimInputs[v.id] ?: "",
                                            onValueChange = { partialMimInputs[v.id] = it },
                                            label = { Text(stringResource(R.string.sale_partial_me, moeda.simbolo)) },
                                            placeholder = { Text(String.format(Locale.US, "%.2f", n.faltaMim)) },
                                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                            singleLine = true,
                                            modifier = Modifier.weight(1f)
                                        )
                                        OutlinedTextField(
                                            value = partialVendInputs[v.id] ?: "",
                                            onValueChange = { partialVendInputs[v.id] = it },
                                            label = { Text(stringResource(R.string.sale_partial_seller, moeda.simbolo)) },
                                            placeholder = { Text(String.format(Locale.US, "%.2f", n.faltaVendedor)) },
                                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                            singleLine = true,
                                            modifier = Modifier.weight(1f)
                                        )
                                    }
                                    Button(
                                        onClick = {
                                            val addM = round2((partialMimInputs[v.id] ?: "").replace(",", ".").toDoubleOrNull() ?: 0.0).coerceAtLeast(0.0)
                                            val addV = round2((partialVendInputs[v.id] ?: "").replace(",", ".").toDoubleOrNull() ?: 0.0).coerceAtLeast(0.0)
                                            if (addM <= 0.0 && addV <= 0.0) {
                                                viewModel.emitMessage(R.string.msg_pay_enter_value)
                                            } else {
                                                val quitou = viewModel.applyPartialPayment(v, addM, addV)
                                                partialMimInputs[v.id] = ""
                                                partialVendInputs[v.id] = ""
                                                openPayBoxes[v.id] = false
                                                viewModel.emitMessage(if (quitou) R.string.msg_pay_full_ok else R.string.msg_pay_partial_ok)
                                            }
                                        },
                                        colors = ButtonDefaults.buttonColors(containerColor = SuccessGreen),
                                        modifier = Modifier.fillMaxWidth(),
                                        shape = RoundedCornerShape(8.dp)
                                    ) {
                                        Text(stringResource(R.string.sale_partial_confirm))
                                    }
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(8.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = v.data,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                if (!n.estaPago) {
                                    OutlinedButton(
                                        onClick = { openPayBoxes[v.id] = !payBoxOpen },
                                        border = BorderStroke(1.dp, OrangeHighlight),
                                        colors = ButtonDefaults.outlinedButtonColors(contentColor = OrangeHighlight),
                                        shape = RoundedCornerShape(20.dp)
                                    ) {
                                        Text(stringResource(R.string.sale_btn_add_pay), style = MaterialTheme.typography.labelSmall)
                                    }
                                }

                                OutlinedButton(
                                    onClick = {
                                        if (n.estaPago) {
                                            unpayTarget = v
                                        } else {
                                            viewModel.toggleFullPayment(v, markPaid = true)
                                            viewModel.emitMessage(R.string.msg_pay_full_ok)
                                        }
                                    },
                                    border = BorderStroke(1.dp, statusColor),
                                    colors = ButtonDefaults.outlinedButtonColors(contentColor = statusColor),
                                    shape = RoundedCornerShape(20.dp)
                                ) {
                                    Text(statusLabel, style = MaterialTheme.typography.labelSmall)
                                }

                                IconButton(onClick = {
                                    editingId = v.id
                                    data = v.data
                                    cliente = v.cliente
                                    item = v.item
                                    qtd = n.qtd.toString()
                                    precoUnit = String.format(Locale.US, "%.2f", n.precoUnit)
                                    lucroTipo = v.lucroTipo
                                    lucroValor = if (v.lucroTipo == TipoLucro.NENHUM.key) "" else v.lucroValor.toString()
                                    pagoMimInput = if (n.pagoMim > 0) String.format(Locale.US, "%.2f", n.pagoMim) else ""
                                    pagoVendInput = if (n.pagoVendedor > 0) String.format(Locale.US, "%.2f", n.pagoVendedor) else ""
                                    pagoTotalCheck = n.estaPago
                                }) {
                                    Icon(Icons.Default.Edit, contentDescription = stringResource(R.string.action_edit), tint = MaterialTheme.colorScheme.primary)
                                }

                                IconButton(onClick = { deleteTarget = v }) {
                                    Icon(Icons.Default.Delete, contentDescription = stringResource(R.string.action_delete), tint = DangerRed)
                                }
                            }
                        }
                    }
                }
            }
        }

        item { Spacer(modifier = Modifier.height(16.dp)) }
    }

    deleteTarget?.let { target ->
        AlertDialog(
            onDismissRequest = { deleteTarget = null },
            title = { Text(stringResource(R.string.sale_confirm_delete_title)) },
            text = { Text(stringResource(R.string.sale_confirm_delete_msg)) },
            confirmButton = {
                TextButton(onClick = {
                    if (editingId == target.id) clearForm()
                    viewModel.deleteVenda(target.id)
                    viewModel.emitMessage(R.string.msg_sale_deleted)
                    deleteTarget = null
                }) {
                    Text(stringResource(R.string.action_confirm), color = DangerRed)
                }
            },
            dismissButton = {
                TextButton(onClick = { deleteTarget = null }) {
                    Text(stringResource(R.string.action_cancel))
                }
            }
        )
    }

    unpayTarget?.let { target ->
        AlertDialog(
            onDismissRequest = { unpayTarget = null },
            title = { Text(stringResource(R.string.sale_confirm_unpay_title)) },
            text = { Text(stringResource(R.string.sale_confirm_unpay_msg)) },
            confirmButton = {
                TextButton(onClick = {
                    viewModel.toggleFullPayment(target, markPaid = false)
                    viewModel.emitMessage(R.string.msg_sale_marked_pending)
                    unpayTarget = null
                }) {
                    Text(stringResource(R.string.action_confirm), color = WarningAmber)
                }
            },
            dismissButton = {
                TextButton(onClick = { unpayTarget = null }) {
                    Text(stringResource(R.string.action_cancel))
                }
            }
        )
    }
}
