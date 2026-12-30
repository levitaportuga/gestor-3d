package com.alex.gestor3d.ui.screens.calculator

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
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
import androidx.compose.ui.unit.dp
import com.alex.gestor3d.R
import com.alex.gestor3d.domain.model.Moeda
import com.alex.gestor3d.domain.model.PadroesCalculadora
import com.alex.gestor3d.domain.usecase.Calculadora3DUseCase
import com.alex.gestor3d.ui.MainViewModel
import com.alex.gestor3d.ui.TransferDraft
import com.alex.gestor3d.ui.components.ResultLine
import com.alex.gestor3d.ui.components.ResultTotalLine
import com.alex.gestor3d.ui.theme.SuccessGreen
import com.alex.gestor3d.util.CurrencyFormatter
import java.util.Locale

@Composable
fun CalculadoraScreen(
    viewModel: MainViewModel,
    padroes: PadroesCalculadora,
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
                    label = { Text(stringResource(R.string.calc_piece_name)) },
                    placeholder = { Text(stringResource(R.string.calc_piece_name_hint)) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = itensMesa,
                        onValueChange = { itensMesa = it },
                        label = { Text(stringResource(R.string.calc_items_plate)) },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = itensTotal,
                        onValueChange = { itensTotal = it },
                        label = { Text(stringResource(R.string.calc_items_total)) },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }

                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = pesoG,
                        onValueChange = { pesoG = it },
                        label = { Text(stringResource(R.string.calc_plate_weight)) },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = precoKg,
                        onValueChange = { precoKg = it },
                        label = { Text(stringResource(R.string.calc_filament_kg, moeda.simbolo)) },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }

                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = horas,
                        onValueChange = { horas = it },
                        label = { Text(stringResource(R.string.calc_time_hours)) },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = minutos,
                        onValueChange = { minutos = it },
                        label = { Text(stringResource(R.string.calc_time_minutes)) },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }

                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = custoHora,
                        onValueChange = { custoHora = it },
                        label = { Text(stringResource(R.string.calc_cost_hour, moeda.simbolo)) },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = extras,
                        onValueChange = { extras = it },
                        label = { Text(stringResource(R.string.calc_extras, moeda.simbolo)) },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }

                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = taxaFalha,
                        onValueChange = { taxaFalha = it },
                        label = { Text(stringResource(R.string.calc_failure_rate)) },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = margemLucro,
                        onValueChange = { margemLucro = it },
                        label = { Text(stringResource(R.string.calc_profit_margin)) },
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
                                        precoUnit = unitRounded
                                    )
                                )
                                viewModel.emitMessage(R.string.msg_sent_quote)
                            }
                        },
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(10.dp)
                    ) {
                        Text(stringResource(R.string.calc_send_quote), textAlign = TextAlign.Center)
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
                                        precoUnit = unitRounded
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
                        Text(stringResource(R.string.calc_send_sale), textAlign = TextAlign.Center)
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
}
