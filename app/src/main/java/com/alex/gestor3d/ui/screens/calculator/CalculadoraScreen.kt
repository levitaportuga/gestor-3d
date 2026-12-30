package com.alex.gestor3d.ui.screens.calculator

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.alex.gestor3d.R
import com.alex.gestor3d.data.local.entity.MaterialPresetEntity
import com.alex.gestor3d.domain.model.Moeda
import com.alex.gestor3d.domain.model.PadroesCalculadora
import com.alex.gestor3d.domain.usecase.Calculadora3DUseCase
import com.alex.gestor3d.domain.usecase.round2
import com.alex.gestor3d.ui.MainViewModel
import com.alex.gestor3d.ui.TransferDraft
import com.alex.gestor3d.ui.components.ResultLine
import com.alex.gestor3d.ui.components.ResultTotalLine
import com.alex.gestor3d.ui.theme.DangerRed
import com.alex.gestor3d.ui.theme.SuccessGreen
import com.alex.gestor3d.util.CurrencyFormatter
import java.util.Locale

@OptIn(ExperimentalFoundationApi::class, androidx.compose.material3.ExperimentalMaterial3Api::class)
@Composable
fun CalculadoraScreen(
    viewModel: MainViewModel,
    padroes: PadroesCalculadora,
    presets: List<MaterialPresetEntity>,
    filamentos: List<com.alex.gestor3d.data.local.entity.FilamentSpoolEntity>,
    moeda: Moeda
) {
    var nomePeca by rememberSaveable { mutableStateOf("") }
    var itensMesa by rememberSaveable { mutableStateOf("1") }
    var itensTotal by rememberSaveable { mutableStateOf("1") }
    var pesoG by rememberSaveable { mutableStateOf("") }
    var precoKg by rememberSaveable { mutableStateOf(padroes.precoKg.toString()) }
    var horas by rememberSaveable { mutableStateOf("") }
    var minutos by rememberSaveable { mutableStateOf("") }
    var custoHora by rememberSaveable { mutableStateOf(padroes.custoHora.toString()) }
    var extras by rememberSaveable { mutableStateOf("") }
    var taxaFalha by rememberSaveable { mutableStateOf(padroes.taxaFalha.toString()) }
    var margemLucro by rememberSaveable { mutableStateOf(padroes.margemLucro.toString()) }

    var selectedPresetId by rememberSaveable { mutableStateOf<Long?>(null) }
    var selectedSpoolId by rememberSaveable { mutableStateOf<Long?>(null) }
    var editingPreset by remember { mutableStateOf<MaterialPresetEntity?>(null) }
    var showPresetDialog by remember { mutableStateOf(false) }

    var padroesCarregados by rememberSaveable { mutableStateOf(false) }
    LaunchedEffect(padroes) {
        if (!padroesCarregados) {
            precoKg = padroes.precoKg.toString()
            custoHora = padroes.custoHora.toString()
            taxaFalha = padroes.taxaFalha.toString()
            margemLucro = padroes.margemLucro.toString()
            padroesCarregados = true
        }
    }

    val qtdMesa = (itensMesa.toIntOrNull() ?: 1).coerceAtLeast(1)
    val qtdTotal = (itensTotal.toIntOrNull() ?: 1).coerceAtLeast(1)
    val resultado = remember(
        qtdMesa, qtdTotal, pesoG, precoKg, horas, minutos, custoHora, extras, taxaFalha, margemLucro
    ) {
        Calculadora3DUseCase.calcular(
            itensPorMesa = qtdMesa,
            itensTotal = qtdTotal,
            pesoMesaG = pesoG.replace(",", ".").toDoubleOrNull() ?: 0.0,
            precoKg = precoKg.replace(",", ".").toDoubleOrNull() ?: 0.0,
            horas = horas.toIntOrNull() ?: 0,
            minutos = minutos.toIntOrNull() ?: 0,
            custoHora = custoHora.replace(",", ".").toDoubleOrNull() ?: 0.0,
            extrasMesa = extras.replace(",", ".").toDoubleOrNull() ?: 0.0,
            taxaFalhaPct = taxaFalha.replace(",", ".").toDoubleOrNull() ?: 0.0,
            margemPct = margemLucro.replace(",", ".").toDoubleOrNull() ?: 0.0
        )
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Presets Rápidos de Materiais
        Card(
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
            shape = RoundedCornerShape(14.dp)
        ) {
            Column(
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = stringResource(R.string.presets_title),
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        TextButton(onClick = { viewModel.openFilamentos() }) {
                            Text(
                                text = stringResource(R.string.filaments_manage_btn, filamentos.size),
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        val selectedPreset = presets.find { it.id == selectedPresetId }
                        if (selectedPreset != null) {
                            IconButton(
                                onClick = {
                                    editingPreset = selectedPreset
                                    showPresetDialog = true
                                },
                                modifier = Modifier.size(28.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Edit,
                                    contentDescription = stringResource(R.string.preset_edit),
                                    modifier = Modifier.size(16.dp),
                                    tint = MaterialTheme.colorScheme.primary
                                )
                            }
                        }
                    }
                }

                if (filamentos.isNotEmpty()) {
                    var spoolExpanded by remember { mutableStateOf(false) }
                    val activeSpool = filamentos.find { it.id == selectedSpoolId }
                    val spoolLabel = activeSpool?.let {
                        "${it.nome} (${it.material} - ${it.pesoRestanteG.toInt()}g)"
                    } ?: stringResource(R.string.calc_spool_none)

                    androidx.compose.material3.ExposedDropdownMenuBox(
                        expanded = spoolExpanded,
                        onExpandedChange = { spoolExpanded = !spoolExpanded },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        OutlinedTextField(
                            value = spoolLabel,
                            onValueChange = {},
                            readOnly = true,
                            label = { Text(stringResource(R.string.calc_select_spool), maxLines = 1, overflow = TextOverflow.Ellipsis) },
                            trailingIcon = { androidx.compose.material3.ExposedDropdownMenuDefaults.TrailingIcon(expanded = spoolExpanded) },
                            singleLine = true,
                            modifier = Modifier
                                .menuAnchor(androidx.compose.material3.MenuAnchorType.PrimaryNotEditable)
                                .fillMaxWidth()
                        )
                        ExposedDropdownMenu(
                            expanded = spoolExpanded,
                            onDismissRequest = { spoolExpanded = false }
                        ) {
                            androidx.compose.material3.DropdownMenuItem(
                                text = { Text(stringResource(R.string.calc_spool_none)) },
                                onClick = {
                                    selectedSpoolId = null
                                    spoolExpanded = false
                                }
                            )
                            filamentos.forEach { spool ->
                                androidx.compose.material3.DropdownMenuItem(
                                    text = { Text("${spool.nome} • ${spool.material} (${spool.pesoRestanteG.toInt()}g)") },
                                    onClick = {
                                        selectedSpoolId = spool.id
                                        selectedPresetId = null
                                        precoKg = spool.precoKg.toString()
                                        spoolExpanded = false
                                    }
                                )
                            }
                        }
                    }
                }

                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    items(presets, key = { it.id }) { preset ->
                        val isSelected = selectedPresetId == preset.id
                        val hasSaved = preset.hasSavedValues()
                        val chipLabel = if (hasSaved) "${preset.nome} ✓" else preset.nome
                        FilterChip(
                            selected = isSelected,
                            onClick = {
                                selectedPresetId = preset.id
                                if (hasSaved) {
                                    preset.precoKg?.let { precoKg = it.toString() }
                                    preset.custoHora?.let { custoHora = it.toString() }
                                    preset.taxaFalha?.let { taxaFalha = it.toString() }
                                    preset.margemLucro?.let { margemLucro = it.toString() }
                                }
                            },
                            label = {
                                Text(
                                    text = chipLabel,
                                    maxLines = 1,
                                    softWrap = false,
                                    modifier = Modifier.combinedClickable(
                                        onClick = {
                                            selectedPresetId = preset.id
                                            if (hasSaved) {
                                                preset.precoKg?.let { precoKg = it.toString() }
                                                preset.custoHora?.let { custoHora = it.toString() }
                                                preset.taxaFalha?.let { taxaFalha = it.toString() }
                                                preset.margemLucro?.let { margemLucro = it.toString() }
                                            }
                                        },
                                        onLongClick = {
                                            editingPreset = preset
                                            showPresetDialog = true
                                        }
                                    )
                                )
                            }
                        )
                    }
                    item {
                        AssistChip(
                            onClick = {
                                editingPreset = null
                                showPresetDialog = true
                            },
                            leadingIcon = {
                                Icon(
                                    Icons.Default.Add,
                                    contentDescription = stringResource(R.string.preset_add),
                                    modifier = Modifier.size(16.dp)
                                )
                            },
                            label = { Text(stringResource(R.string.preset_add), maxLines = 1, softWrap = false) }
                        )
                    }
                }

                val selectedPreset = presets.find { it.id == selectedPresetId }
                if (selectedPreset != null) {
                    OutlinedButton(
                        onClick = {
                            val kg = precoKg.replace(",", ".").toDoubleOrNull()
                            val ch = custoHora.replace(",", ".").toDoubleOrNull()
                            val tf = taxaFalha.replace(",", ".").toDoubleOrNull()
                            val ml = margemLucro.replace(",", ".").toDoubleOrNull()
                            if (kg == null || ch == null || tf == null || ml == null) {
                                viewModel.emitMessage(R.string.msg_fill_required)
                            } else {
                                viewModel.savePreset(
                                    selectedPreset.copy(
                                        precoKg = kg.coerceAtLeast(0.0),
                                        custoHora = ch.coerceAtLeast(0.0),
                                        taxaFalha = tf.coerceAtLeast(0.0),
                                        margemLucro = ml.coerceAtLeast(0.0)
                                    )
                                )
                                viewModel.emitMessage(R.string.msg_preset_saved)
                            }
                        },
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(10.dp)
                    ) {
                        Text(
                            text = "${stringResource(R.string.preset_save_current)} (${selectedPreset.nome})",
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }

        // Formulário da Calculadora
        Card(
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
            shape = RoundedCornerShape(14.dp)
        ) {
            Column(
                modifier = Modifier.padding(15.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = stringResource(R.string.calc_title),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    TextButton(onClick = {
                        val kg = precoKg.replace(",", ".").toDoubleOrNull()
                        val ch = custoHora.replace(",", ".").toDoubleOrNull()
                        val tf = taxaFalha.replace(",", ".").toDoubleOrNull()
                        val ml = margemLucro.replace(",", ".").toDoubleOrNull()
                        if (kg == null || ch == null || tf == null || ml == null) {
                            viewModel.emitMessage(R.string.msg_fill_required)
                        } else {
                            viewModel.savePadroes(
                                PadroesCalculadora(
                                    precoKg = kg.coerceAtLeast(0.0),
                                    custoHora = ch.coerceAtLeast(0.0),
                                    taxaFalha = tf.coerceAtLeast(0.0),
                                    margemLucro = ml.coerceAtLeast(0.0)
                                )
                            )
                            viewModel.emitMessage(R.string.msg_defaults_saved)
                        }
                    }) {
                        Text(stringResource(R.string.calc_save_defaults), fontWeight = FontWeight.Bold)
                    }
                }

                OutlinedTextField(
                    value = nomePeca,
                    onValueChange = { nomePeca = it },
                    label = { Text(stringResource(R.string.calc_piece_name), maxLines = 1, overflow = TextOverflow.Ellipsis) },
                    placeholder = { Text(stringResource(R.string.calc_piece_name_hint), maxLines = 1, overflow = TextOverflow.Ellipsis) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedTextField(
                        value = itensMesa,
                        onValueChange = { itensMesa = it },
                        label = { Text(stringResource(R.string.calc_items_plate), maxLines = 1, overflow = TextOverflow.Ellipsis) },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = itensTotal,
                        onValueChange = { itensTotal = it },
                        label = { Text(stringResource(R.string.calc_items_total), maxLines = 1, overflow = TextOverflow.Ellipsis) },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedTextField(
                        value = pesoG,
                        onValueChange = { pesoG = it },
                        label = { Text(stringResource(R.string.calc_plate_weight), maxLines = 1, overflow = TextOverflow.Ellipsis) },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = precoKg,
                        onValueChange = {
                            precoKg = it
                            selectedPresetId = null
                        },
                        label = { Text(stringResource(R.string.calc_filament_kg, moeda.simbolo), maxLines = 1, overflow = TextOverflow.Ellipsis) },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedTextField(
                        value = horas,
                        onValueChange = { horas = it },
                        label = { Text(stringResource(R.string.calc_time_hours), maxLines = 1, overflow = TextOverflow.Ellipsis) },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = minutos,
                        onValueChange = { minutos = it },
                        label = { Text(stringResource(R.string.calc_time_minutes), maxLines = 1, overflow = TextOverflow.Ellipsis) },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedTextField(
                        value = custoHora,
                        onValueChange = {
                            custoHora = it
                            selectedPresetId = null
                        },
                        label = { Text(stringResource(R.string.calc_cost_hour, moeda.simbolo), maxLines = 1, overflow = TextOverflow.Ellipsis) },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = extras,
                        onValueChange = { extras = it },
                        label = { Text(stringResource(R.string.calc_extras, moeda.simbolo), maxLines = 1, overflow = TextOverflow.Ellipsis) },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedTextField(
                        value = taxaFalha,
                        onValueChange = {
                            taxaFalha = it
                            selectedPresetId = null
                        },
                        label = { Text(stringResource(R.string.calc_failure_rate), maxLines = 1, overflow = TextOverflow.Ellipsis) },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = margemLucro,
                        onValueChange = { margemLucro = it },
                        label = { Text(stringResource(R.string.calc_profit_margin), maxLines = 1, overflow = TextOverflow.Ellipsis) },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }

                Text(
                    text = stringResource(R.string.calc_defaults_hint),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                // Caixa de Resultado em Tempo Real
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.35f)),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.4f)),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        ResultLine(
                            label = stringResource(R.string.calc_res_filament),
                            value = CurrencyFormatter.format(resultado.filamentoTotal, moeda)
                        )
                        ResultLine(
                            label = stringResource(R.string.calc_res_time),
                            value = CurrencyFormatter.format(resultado.tempoTotal, moeda)
                        )
                        ResultLine(
                            label = stringResource(R.string.calc_res_extras_fail),
                            value = CurrencyFormatter.format(resultado.extrasFalhaTotal, moeda)
                        )
                        ResultLine(
                            label = stringResource(R.string.calc_res_unit_cost),
                            value = CurrencyFormatter.format(resultado.custoUnitario, moeda)
                        )
                        ResultLine(
                            label = stringResource(R.string.calc_res_total_cost),
                            value = CurrencyFormatter.format(resultado.custoTotalPedido, moeda)
                        )
                        ResultLine(
                            label = stringResource(R.string.calc_res_profit),
                            value = CurrencyFormatter.format(resultado.lucroEstimado, moeda),
                            valueColor = SuccessGreen
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        HorizontalDivider(color = MaterialTheme.colorScheme.primary.copy(alpha = 0.25f))
                        ResultTotalLine(
                            label = stringResource(R.string.calc_res_sale_price),
                            value = CurrencyFormatter.format(resultado.precoVenda, moeda)
                        )
                        if (qtdTotal > 1) {
                            Text(
                                text = stringResource(
                                    R.string.calc_res_per_unit,
                                    CurrencyFormatter.format(resultado.precoVendaUnitario, moeda)
                                ),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                textAlign = TextAlign.End,
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    }
                }

                val pesoMesaNum = (pesoG.replace(",", ".").toDoubleOrNull() ?: 0.0).coerceAtLeast(0.0)
                val pesoGastoTotal = round2((pesoMesaNum / qtdMesa.toDouble()) * qtdTotal.toDouble())

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(
                        onClick = {
                            if (resultado.precoVenda <= 0.0) {
                                viewModel.emitMessage(R.string.msg_calc_first)
                            } else {
                                val unitRounded = String.format(Locale.US, "%.2f", resultado.precoVendaUnitario).toDouble()
                                viewModel.sendToQuote(
                                    TransferDraft(
                                        item = nomePeca.trim(),
                                        qtd = qtdTotal,
                                        precoUnit = unitRounded,
                                        custoProducao = round2(resultado.custoTotalPedido),
                                        filamentoId = selectedSpoolId,
                                        pesoGastoG = pesoGastoTotal
                                    )
                                )
                                viewModel.emitMessage(R.string.msg_sent_quote)
                            }
                        },
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(10.dp)
                    ) {
                        Text(stringResource(R.string.calc_send_quote), textAlign = TextAlign.Center, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }

                    Button(
                        onClick = {
                            if (resultado.precoVenda <= 0.0) {
                                viewModel.emitMessage(R.string.msg_calc_first)
                            } else {
                                val unitRounded = String.format(Locale.US, "%.2f", resultado.precoVendaUnitario).toDouble()
                                viewModel.sendToSale(
                                    TransferDraft(
                                        item = nomePeca.trim(),
                                        qtd = qtdTotal,
                                        precoUnit = unitRounded,
                                        custoProducao = round2(resultado.custoTotalPedido),
                                        filamentoId = selectedSpoolId,
                                        pesoGastoG = pesoGastoTotal
                                    )
                                )
                                viewModel.emitMessage(R.string.msg_sent_sale)
                            }
                        },
                        modifier = Modifier.weight(1f),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.secondary,
                            contentColor = MaterialTheme.colorScheme.onSecondary
                        ),
                        shape = RoundedCornerShape(10.dp)
                    ) {
                        Text(stringResource(R.string.calc_send_sale), textAlign = TextAlign.Center, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                }

                OutlinedButton(
                    onClick = {
                        nomePeca = ""
                        itensMesa = "1"
                        itensTotal = "1"
                        pesoG = ""
                        horas = ""
                        minutos = ""
                        extras = ""
                        selectedPresetId = null
                        selectedSpoolId = null
                        precoKg = padroes.precoKg.toString()
                        custoHora = padroes.custoHora.toString()
                        taxaFalha = padroes.taxaFalha.toString()
                        margemLucro = padroes.margemLucro.toString()
                    },
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(10.dp)
                ) {
                    Text(stringResource(R.string.calc_clear))
                }
            }
        }
    }

    if (showPresetDialog) {
        var pName by remember { mutableStateOf(editingPreset?.nome ?: "") }

        AlertDialog(
            onDismissRequest = { showPresetDialog = false },
            title = {
                Text(stringResource(if (editingPreset == null) R.string.preset_add else R.string.preset_edit))
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = pName,
                        onValueChange = { pName = it },
                        label = { Text(stringResource(R.string.preset_name), maxLines = 1) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    if (pName.isNotBlank()) {
                        viewModel.savePreset(
                            MaterialPresetEntity(
                                id = editingPreset?.id ?: 0L,
                                nome = pName.trim(),
                                precoKg = editingPreset?.precoKg,
                                custoHora = editingPreset?.custoHora,
                                taxaFalha = editingPreset?.taxaFalha,
                                margemLucro = editingPreset?.margemLucro
                            )
                        )
                        viewModel.emitMessage(R.string.msg_preset_saved)
                        showPresetDialog = false
                    }
                }) {
                    Text(stringResource(R.string.action_confirm))
                }
            },
            dismissButton = {
                Row {
                    if (editingPreset != null) {
                        TextButton(onClick = {
                            val target = editingPreset!!
                            viewModel.deletePreset(target.id)
                            if (selectedPresetId == target.id) selectedPresetId = null
                            viewModel.emitMessage(R.string.msg_preset_deleted)
                            showPresetDialog = false
                        }) {
                            Text(stringResource(R.string.preset_delete), color = DangerRed)
                        }
                    }
                    TextButton(onClick = { showPresetDialog = false }) {
                        Text(stringResource(R.string.action_cancel))
                    }
                }
            }
        )
    }
}
