package com.alex.gestor3d.ui.screens.filaments

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.alex.gestor3d.R
import com.alex.gestor3d.data.local.entity.FilamentSpoolEntity
import com.alex.gestor3d.domain.model.Moeda
import com.alex.gestor3d.ui.MainViewModel
import com.alex.gestor3d.ui.theme.DangerRed
import com.alex.gestor3d.ui.theme.SuccessGreen
import com.alex.gestor3d.ui.theme.WarningAmber
import com.alex.gestor3d.util.CurrencyFormatter

private val SPOOL_COLOR_PALETTE = listOf(
    "#38BDF8",
    "#EA862A",
    "#22C55E",
    "#EF4444",
    "#F59E0B",
    "#A855F7",
    "#EC4899",
    "#F8FAFC",
    "#1E293B",
    "#64748B"
)

fun parseHexColor(hex: String): Color {
    return try {
        Color(android.graphics.Color.parseColor(hex))
    } catch (_: Exception) {
        Color(0xFF38BDF8)
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun FilamentosScreen(
    viewModel: MainViewModel,
    filamentos: List<FilamentSpoolEntity>,
    moeda: Moeda
) {
    var showFormDialog by remember { mutableStateOf(false) }
    var editingSpool by remember { mutableStateOf<FilamentSpoolEntity?>(null) }
    var deleteTarget by remember { mutableStateOf<FilamentSpoolEntity?>(null) }

    Scaffold(
        floatingActionButton = {
            FloatingActionButton(
                onClick = {
                    editingSpool = null
                    showFormDialog = true
                },
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary
            ) {
                Icon(Icons.Default.Add, contentDescription = stringResource(R.string.filament_add))
            }
        }
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(horizontal = 14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(onClick = { viewModel.closeFilamentos() }) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = null
                        )
                    }
                    Text(
                        text = stringResource(R.string.filaments_title),
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            if (filamentos.isEmpty()) {
                item {
                    Text(
                        text = stringResource(R.string.filament_empty),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(vertical = 16.dp)
                    )
                }
            } else {
                items(filamentos, key = { it.id }) { spool ->
                    val isLowStock = spool.pesoRestanteG < 150.0
                    val progress = if (spool.pesoInicialG > 0) {
                        (spool.pesoRestanteG / spool.pesoInicialG).toFloat().coerceIn(0f, 1f)
                    } else 0f
                    val barColor = when {
                        isLowStock -> DangerRed
                        progress < 0.35f -> WarningAmber
                        else -> SuccessGreen
                    }

                    Card(
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        border = BorderStroke(
                            width = if (isLowStock) 1.5.dp else 1.dp,
                            color = if (isLowStock) DangerRed.copy(alpha = 0.75f) else MaterialTheme.colorScheme.outline
                        ),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Column(
                            modifier = Modifier.padding(13.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(
                                    modifier = Modifier.weight(1f),
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(28.dp)
                                            .clip(CircleShape)
                                            .background(parseHexColor(spool.corHex))
                                            .border(1.5.dp, MaterialTheme.colorScheme.outline, CircleShape)
                                    )
                                    Column {
                                        Text(
                                            text = spool.nome,
                                            fontWeight = FontWeight.Bold,
                                            style = MaterialTheme.typography.titleSmall
                                        )
                                        Text(
                                            text = "${spool.material} • ${CurrencyFormatter.format(spool.precoKg, moeda)}/kg",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }

                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    IconButton(onClick = {
                                        editingSpool = spool
                                        showFormDialog = true
                                    }) {
                                        Icon(Icons.Default.Edit, contentDescription = stringResource(R.string.action_edit), tint = MaterialTheme.colorScheme.primary)
                                    }
                                    IconButton(onClick = { deleteTarget = spool }) {
                                        Icon(Icons.Default.Delete, contentDescription = stringResource(R.string.action_delete), tint = DangerRed)
                                    }
                                }
                            }

                            LinearProgressIndicator(
                                progress = { progress },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(8.dp)
                                    .clip(RoundedCornerShape(4.dp)),
                                color = barColor,
                                trackColor = MaterialTheme.colorScheme.surfaceVariant
                            )

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = stringResource(
                                        R.string.filament_remaining_label,
                                        spool.pesoRestanteG.toInt(),
                                        spool.pesoInicialG.toInt()
                                    ),
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = barColor
                                )

                                if (isLowStock) {
                                    Surface(
                                        shape = RoundedCornerShape(12.dp),
                                        color = DangerRed.copy(alpha = 0.16f),
                                        border = BorderStroke(1.dp, DangerRed)
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                                        ) {
                                            Icon(
                                                Icons.Default.Warning,
                                                contentDescription = null,
                                                tint = DangerRed,
                                                modifier = Modifier.size(13.dp)
                                            )
                                            Text(
                                                text = stringResource(R.string.filament_low_stock),
                                                color = DangerRed,
                                                style = MaterialTheme.typography.labelSmall,
                                                fontWeight = FontWeight.Bold
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            item { Spacer(modifier = Modifier.height(72.dp)) }
        }
    }

    if (showFormDialog) {
        var nome by remember { mutableStateOf(editingSpool?.nome ?: "") }
        var material by remember { mutableStateOf(editingSpool?.material ?: "PLA") }
        var corHex by remember { mutableStateOf(editingSpool?.corHex ?: SPOOL_COLOR_PALETTE.first()) }
        var precoKg by remember { mutableStateOf((editingSpool?.precoKg ?: 20.0).toString()) }
        var pesoInicial by remember { mutableStateOf((editingSpool?.pesoInicialG ?: 1000.0).toInt().toString()) }
        var pesoRestante by remember { mutableStateOf((editingSpool?.pesoRestanteG ?: 1000.0).toInt().toString()) }

        AlertDialog(
            onDismissRequest = { showFormDialog = false },
            title = {
                Text(stringResource(if (editingSpool == null) R.string.filament_add else R.string.filament_edit))
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = nome,
                        onValueChange = { nome = it },
                        label = { Text(stringResource(R.string.filament_name), maxLines = 1) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = material,
                        onValueChange = { material = it },
                        label = { Text(stringResource(R.string.filament_material), maxLines = 1) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Text(
                        text = stringResource(R.string.filament_color),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        SPOOL_COLOR_PALETTE.forEach { hex ->
                            val selected = corHex.equals(hex, ignoreCase = true)
                            Box(
                                modifier = Modifier
                                    .size(28.dp)
                                    .clip(CircleShape)
                                    .background(parseHexColor(hex))
                                    .border(
                                        width = if (selected) 3.dp else 1.dp,
                                        color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline,
                                        shape = CircleShape
                                    )
                                    .clickable { corHex = hex }
                            )
                        }
                    }
                    OutlinedTextField(
                        value = precoKg,
                        onValueChange = { precoKg = it },
                        label = { Text(stringResource(R.string.filament_price_kg, moeda.simbolo), maxLines = 1) },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = pesoInicial,
                            onValueChange = {
                                pesoInicial = it
                                if (editingSpool == null) pesoRestante = it
                            },
                            label = { Text(stringResource(R.string.filament_initial_g), maxLines = 1) },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = pesoRestante,
                            onValueChange = { pesoRestante = it },
                            label = { Text(stringResource(R.string.filament_remaining_g), maxLines = 1) },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    val kg = precoKg.replace(",", ".").toDoubleOrNull() ?: 20.0
                    val ini = (pesoInicial.replace(",", ".").toDoubleOrNull() ?: 1000.0).coerceAtLeast(1.0)
                    val rest = (pesoRestante.replace(",", ".").toDoubleOrNull() ?: ini).coerceAtLeast(0.0)
                    if (nome.isNotBlank()) {
                        viewModel.saveFilamento(
                            FilamentSpoolEntity(
                                id = editingSpool?.id ?: 0L,
                                nome = nome.trim(),
                                material = material.trim().ifBlank { "PLA" },
                                corHex = corHex,
                                precoKg = kg.coerceAtLeast(0.0),
                                pesoInicialG = ini,
                                pesoRestanteG = rest
                            )
                        )
                        viewModel.emitMessage(R.string.msg_filament_saved)
                        showFormDialog = false
                    }
                }) {
                    Text(stringResource(R.string.action_confirm))
                }
            },
            dismissButton = {
                TextButton(onClick = { showFormDialog = false }) {
                    Text(stringResource(R.string.action_cancel))
                }
            }
        )
    }

    deleteTarget?.let { target ->
        AlertDialog(
            onDismissRequest = { deleteTarget = null },
            title = { Text(stringResource(R.string.action_delete)) },
            text = { Text(stringResource(R.string.filament_confirm_delete)) },
            confirmButton = {
                TextButton(onClick = {
                    viewModel.deleteFilamento(target.id)
                    viewModel.emitMessage(R.string.msg_filament_deleted)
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
}
