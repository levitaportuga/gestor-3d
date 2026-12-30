package com.alex.gestor3d.ui.screens.quotes

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.FilterChip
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
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.alex.gestor3d.R
import com.alex.gestor3d.data.local.entity.OrcamentoEntity
import com.alex.gestor3d.domain.model.Moeda
import com.alex.gestor3d.domain.model.TipoLucro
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
import com.alex.gestor3d.ui.theme.WhatsAppGreen
import com.alex.gestor3d.util.CurrencyFormatter
import java.util.Locale

private enum class FiltroOrcamento { TODOS, PENDENTES, APROVADOS }

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun OrcamentosScreen(
    viewModel: MainViewModel,
    orcamentos: List<OrcamentoEntity>,
    filamentos: List<com.alex.gestor3d.data.local.entity.FilamentSpoolEntity>,
    draft: TransferDraft?,
    moeda: Moeda,
    storeName: String,
    storeWhatsapp: String,
    storeInstagram: String,
    storeTiktok: String
) {
    val context = LocalContext.current

    var editingId by rememberSaveable { mutableStateOf<Long?>(null) }
    var data by rememberSaveable { mutableStateOf(viewModel.todayDate()) }
    var cliente by rememberSaveable { mutableStateOf("") }
    var item by rememberSaveable { mutableStateOf("") }
    var qtd by rememberSaveable { mutableStateOf("1") }
    var precoUnit by rememberSaveable { mutableStateOf("") }
    var lucroTipo by rememberSaveable { mutableStateOf(TipoLucro.NENHUM.key) }
    var lucroValor by rememberSaveable { mutableStateOf("") }
    var custoProducao by rememberSaveable { mutableStateOf(0.0) }
    var filamentoId by rememberSaveable { mutableStateOf<Long?>(null) }
    var pesoGastoG by rememberSaveable { mutableStateOf(0.0) }

    var filtro by rememberSaveable { mutableStateOf(FiltroOrcamento.TODOS) }
    var busca by rememberSaveable { mutableStateOf("") }

    var deleteTarget by remember { mutableStateOf<OrcamentoEntity?>(null) }
    var approveTarget by remember { mutableStateOf<OrcamentoEntity?>(null) }

    LaunchedEffect(draft) {
        if (draft != null) {
            editingId = null
            data = viewModel.todayDate()
            if (draft.item.isNotBlank()) item = draft.item
            qtd = draft.qtd.toString()
            precoUnit = String.format(Locale.US, "%.2f", draft.precoUnit)
            custoProducao = draft.custoProducao
            filamentoId = draft.filamentoId
            pesoGastoG = draft.pesoGastoG
            viewModel.consumeQuoteDraft()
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

    val pendentesList = orcamentos.filter { !it.aprovado }
    val aprovadosList = orcamentos.filter { it.aprovado }
    val pendentesVal = pendentesList.sumOf { it.valor }
    val aprovadosVal = aprovadosList.sumOf { it.valor }

    val filtrados = remember(orcamentos, filtro, busca) {
        val q = busca.trim().lowercase()
        orcamentos.filter { o ->
            val passFilter = when (filtro) {
                FiltroOrcamento.TODOS -> true
                FiltroOrcamento.PENDENTES -> !o.aprovado
                FiltroOrcamento.APROVADOS -> o.aprovado
            }
            val passSearch = q.isEmpty() || "${o.cliente} ${o.item}".lowercase().contains(q)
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
        custoProducao = 0.0
        filamentoId = null
        pesoGastoG = 0.0
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item { Spacer(modifier = Modifier.height(4.dp)) }

        // KPIs
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                KpiCard(
                    title = stringResource(R.string.quote_kpi_pending),
                    value = pendentesList.size.toString(),
                    valueColor = WarningAmber,
                    subtitle = CurrencyFormatter.format(pendentesVal, moeda),
                    modifier = Modifier.weight(1f)
                )
                KpiCard(
                    title = stringResource(R.string.quote_kpi_approved),
                    value = aprovadosList.size.toString(),
                    valueColor = SuccessGreen,
                    subtitle = CurrencyFormatter.format(aprovadosVal, moeda),
                    modifier = Modifier.weight(1f)
                )
            }
        }

        // Formulário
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
                        text = stringResource(if (isEditing) R.string.quote_edit_title else R.string.quote_new_title),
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

                    // Resumo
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
                                label = stringResource(R.string.quote_total_label),
                                value = CurrencyFormatter.format(valorTotal, moeda)
                            )
                        }
                    }

                    Button(
                        onClick = {
                            if (data.isBlank() || cliente.isBlank() || item.isBlank() || valorTotal <= 0.0) {
                                viewModel.emitMessage(R.string.msg_fill_required)
                            } else {
                                val existingApproved = editingId?.let { id ->
                                    orcamentos.find { it.id == id }?.aprovado
                                } ?: false
                                viewModel.saveOrcamento(
                                    OrcamentoEntity(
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
                                        aprovado = existingApproved,
                                        custoProducao = custoProducao,
                                        filamentoId = filamentoId,
                                        pesoGastoG = pesoGastoG
                                    )
                                )
                                viewModel.emitMessage(if (isEditing) R.string.msg_quote_updated else R.string.msg_quote_saved)
                                clearForm()
                            }
                        },
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(10.dp)
                    ) {
                        Text(stringResource(if (isEditing) R.string.quote_update_btn else R.string.quote_save_btn))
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
                        selected = filtro == FiltroOrcamento.TODOS,
                        onClick = { filtro = FiltroOrcamento.TODOS },
                        label = { Text(stringResource(R.string.quote_filter_all)) },
                        modifier = Modifier.weight(1f)
                    )
                    FilterChip(
                        selected = filtro == FiltroOrcamento.PENDENTES,
                        onClick = { filtro = FiltroOrcamento.PENDENTES },
                        label = { Text(stringResource(R.string.quote_filter_pending)) },
                        modifier = Modifier.weight(1f)
                    )
                    FilterChip(
                        selected = filtro == FiltroOrcamento.APROVADOS,
                        onClick = { filtro = FiltroOrcamento.APROVADOS },
                        label = { Text(stringResource(R.string.quote_filter_approved)) },
                        modifier = Modifier.weight(1f)
                    )
                }

                OutlinedTextField(
                    value = busca,
                    onValueChange = { busca = it },
                    placeholder = { Text(stringResource(R.string.quote_search_hint)) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }

        if (filtrados.isEmpty()) {
            item {
                Text(
                    text = stringResource(R.string.quote_empty),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    style = MaterialTheme.typography.bodyMedium,
                    modifier = Modifier.padding(vertical = 16.dp)
                )
            }
        } else {
            items(filtrados, key = { it.id }) { o ->
                val borderColor = if (o.aprovado) SuccessGreen else WarningAmber
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, borderColor.copy(alpha = 0.65f)),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Column(modifier = Modifier.padding(13.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.Top
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(o.cliente, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleSmall)
                                Text(o.item, color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodySmall)
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = stringResource(R.string.label_qty_unit, o.qtd, CurrencyFormatter.format(o.precoUnit, moeda)),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                if (o.lucroCalculado > 0) {
                                    Text(
                                        text = stringResource(R.string.label_seller_tag, CurrencyFormatter.format(o.lucroCalculado, moeda)),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = SuccessGreen,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                }
                            }
                            Column(horizontalAlignment = Alignment.End) {
                                Text(
                                    text = CurrencyFormatter.format(o.valor, moeda),
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = MaterialTheme.colorScheme.primary
                                )
                                Text(
                                    text = o.data,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                if (o.aprovado) {
                                    Spacer(modifier = Modifier.height(3.dp))
                                    Surface(
                                        shape = RoundedCornerShape(12.dp),
                                        color = SuccessGreen.copy(alpha = 0.16f),
                                        border = BorderStroke(1.dp, SuccessGreen)
                                    ) {
                                        Text(
                                            text = stringResource(R.string.quote_badge_approved),
                                            color = SuccessGreen,
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.Bold,
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                                        )
                                    }
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(10.dp))
                        androidx.compose.material3.HorizontalDivider(
                            color = MaterialTheme.colorScheme.outline.copy(alpha = 0.4f)
                        )
                        Spacer(modifier = Modifier.height(8.dp))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                OutlinedButton(
                                    onClick = {
                                        val unitCliente = o.valor / o.qtd.coerceAtLeast(1)
                                        val unitLine = if (o.qtd > 1) {
                                            context.getString(R.string.whatsapp_quote_unit_line, CurrencyFormatter.format(unitCliente, moeda))
                                        } else ""
                                        val msg = context.getString(
                                            R.string.whatsapp_quote_template,
                                            o.cliente,
                                            o.item,
                                            o.qtd,
                                            unitLine,
                                            CurrencyFormatter.format(o.valor, moeda)
                                        )
                                        val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                                        clipboard.setPrimaryClip(ClipData.newPlainText("Gestor 3D", msg))
                                        viewModel.emitMessage(R.string.msg_quote_copied)
                                    },
                                    contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                                    border = BorderStroke(1.dp, WhatsAppGreen),
                                    colors = ButtonDefaults.outlinedButtonColors(contentColor = WhatsAppGreen),
                                    shape = RoundedCornerShape(20.dp)
                                ) {
                                    Text(
                                        stringResource(R.string.quote_btn_whatsapp),
                                        style = MaterialTheme.typography.labelSmall,
                                        maxLines = 1,
                                        softWrap = false
                                    )
                                }

                                OutlinedButton(
                                    onClick = {
                                        try {
                                            val pdfFile = com.alex.gestor3d.util.PdfQuoteGenerator.generateQuotePdf(
                                                context = context,
                                                orcamento = o,
                                                moeda = moeda,
                                                storeName = storeName,
                                                storeWhatsapp = storeWhatsapp,
                                                storeInstagram = storeInstagram,
                                                storeTiktok = storeTiktok
                                            )
                                            val uri = androidx.core.content.FileProvider.getUriForFile(
                                                context,
                                                "${context.packageName}.fileprovider",
                                                pdfFile
                                            )
                                            val shareIntent = android.content.Intent(android.content.Intent.ACTION_SEND).apply {
                                                type = "application/pdf"
                                                putExtra(android.content.Intent.EXTRA_STREAM, uri)
                                                addFlags(android.content.Intent.FLAG_GRANT_READ_URI_PERMISSION)
                                            }
                                            context.startActivity(android.content.Intent.createChooser(shareIntent, pdfFile.name))
                                        } catch (e: Exception) {
                                            viewModel.emitTextMessage(context.getString(R.string.pdf_error, e.message ?: "error"))
                                        }
                                    },
                                    contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary),
                                    colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.primary),
                                    shape = RoundedCornerShape(20.dp)
                                ) {
                                    Text(
                                        stringResource(R.string.quote_btn_pdf),
                                        style = MaterialTheme.typography.labelSmall,
                                        maxLines = 1,
                                        softWrap = false
                                    )
                                }

                                OutlinedButton(
                                    onClick = { approveTarget = o },
                                    contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                                    border = BorderStroke(1.dp, OrangeHighlight),
                                    colors = ButtonDefaults.outlinedButtonColors(contentColor = OrangeHighlight),
                                    shape = RoundedCornerShape(20.dp)
                                ) {
                                    Text(
                                        stringResource(if (o.aprovado) R.string.quote_btn_resend_sales else R.string.quote_btn_send_sales),
                                        style = MaterialTheme.typography.labelSmall,
                                        maxLines = 1,
                                        softWrap = false
                                    )
                                }
                            }

                            Row(verticalAlignment = Alignment.CenterVertically) {
                                IconButton(onClick = {
                                    editingId = o.id
                                    data = o.data
                                    cliente = o.cliente
                                    item = o.item
                                    qtd = o.qtd.toString()
                                    precoUnit = String.format(Locale.US, "%.2f", o.precoUnit)
                                    lucroTipo = o.lucroTipo
                                    lucroValor = if (o.lucroTipo == TipoLucro.NENHUM.key) "" else o.lucroValor.toString()
                                    custoProducao = o.custoProducao
                                    filamentoId = o.filamentoId
                                    pesoGastoG = o.pesoGastoG
                                }) {
                                    Icon(Icons.Default.Edit, contentDescription = stringResource(R.string.action_edit), tint = MaterialTheme.colorScheme.primary)
                                }

                                IconButton(onClick = { deleteTarget = o }) {
                                    Icon(
                                        Icons.Default.Delete,
                                        contentDescription = stringResource(R.string.action_delete),
                                        tint = DangerRed.copy(alpha = 0.85f)
                                    )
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
            title = { Text(stringResource(R.string.quote_confirm_delete_title)) },
            text = { Text(stringResource(R.string.quote_confirm_delete_msg)) },
            confirmButton = {
                TextButton(onClick = {
                    if (editingId == target.id) clearForm()
                    viewModel.deleteOrcamento(target.id)
                    viewModel.emitMessage(R.string.msg_quote_deleted)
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

    approveTarget?.let { target ->
        val spool = target.filamentoId?.let { id -> filamentos.find { it.id == id } }
        var deductStock by remember(target.id) {
            mutableStateOf(spool != null && target.pesoGastoG > 0.0)
        }
        AlertDialog(
            onDismissRequest = { approveTarget = null },
            title = { Text(stringResource(R.string.quote_confirm_approve_title)) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        if (target.aprovado) stringResource(R.string.quote_confirm_reapprove_msg)
                        else stringResource(R.string.quote_confirm_approve_msg, target.cliente, CurrencyFormatter.format(target.valor, moeda))
                    )
                    if (spool != null && target.pesoGastoG > 0.0) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            androidx.compose.material3.Checkbox(
                                checked = deductStock,
                                onCheckedChange = { deductStock = it }
                            )
                            Text(
                                text = stringResource(R.string.stock_deduct_option, target.pesoGastoG.toInt(), spool.nome),
                                style = MaterialTheme.typography.bodySmall
                            )
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    viewModel.approveOrcamentoToSale(target, deductStock)
                    viewModel.emitMessage(R.string.msg_quote_approved)
                    approveTarget = null
                }) {
                    Text(stringResource(R.string.action_confirm))
                }
            },
            dismissButton = {
                TextButton(onClick = { approveTarget = null }) {
                    Text(stringResource(R.string.action_cancel))
                }
            }
        )
    }
}
