package com.alex.gestor3d.ui.screens.clients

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
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Person
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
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
import androidx.compose.ui.unit.dp
import com.alex.gestor3d.R
import com.alex.gestor3d.data.local.entity.ClienteEntity
import com.alex.gestor3d.data.local.entity.OrcamentoEntity
import com.alex.gestor3d.data.local.entity.VendaEntity
import com.alex.gestor3d.domain.model.Moeda
import com.alex.gestor3d.ui.MainViewModel
import com.alex.gestor3d.ui.theme.DangerRed
import com.alex.gestor3d.util.CurrencyFormatter

@Composable
fun ClientesScreen(
    viewModel: MainViewModel,
    clientes: List<ClienteEntity>,
    vendas: List<VendaEntity>,
    orcamentos: List<OrcamentoEntity>,
    moeda: Moeda
) {
    var busca by rememberSaveable { mutableStateOf("") }
    var showFormDialog by remember { mutableStateOf(false) }
    var editingClient by remember { mutableStateOf<ClienteEntity?>(null) }
    var deleteTarget by remember { mutableStateOf<ClienteEntity?>(null) }

    val filtrados = remember(clientes, busca) {
        val q = busca.trim().lowercase()
        if (q.isEmpty()) clientes
        else clientes.filter {
            it.nome.lowercase().contains(q) || it.telefone.lowercase().contains(q)
        }
    }

    Scaffold(
        floatingActionButton = {
            FloatingActionButton(
                onClick = {
                    editingClient = null
                    showFormDialog = true
                },
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary
            ) {
                Icon(Icons.Default.Add, contentDescription = stringResource(R.string.clients_add))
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
            item { Spacer(modifier = Modifier.height(4.dp)) }

            item {
                OutlinedTextField(
                    value = busca,
                    onValueChange = { busca = it },
                    placeholder = { Text(stringResource(R.string.clients_search_hint)) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }

            if (filtrados.isEmpty()) {
                item {
                    Text(
                        text = stringResource(R.string.clients_empty),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(vertical = 16.dp)
                    )
                }
            } else {
                items(filtrados, key = { it.id }) { c ->
                    val clientSales = vendas.filter { it.cliente.equals(c.nome, ignoreCase = true) }
                    val clientQuotes = orcamentos.filter { it.cliente.equals(c.nome, ignoreCase = true) }
                    val totalSales = clientSales.sumOf { it.valor }

                    Card(
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(13.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                modifier = Modifier.weight(1f),
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Person,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary
                                )
                                Column {
                                    Text(c.nome, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleSmall)
                                    if (c.telefone.isNotBlank()) {
                                        Text(c.telefone, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                    if (c.notas.isNotBlank()) {
                                        Text(c.notas, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                    Spacer(modifier = Modifier.height(2.dp))
                                    Text(
                                        text = stringResource(
                                            R.string.clients_stats,
                                            clientSales.size,
                                            clientQuotes.size,
                                            CurrencyFormatter.format(totalSales, moeda)
                                        ),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                }
                            }
                            Row {
                                IconButton(onClick = {
                                    editingClient = c
                                    showFormDialog = true
                                }) {
                                    Icon(Icons.Default.Edit, contentDescription = stringResource(R.string.action_edit), tint = MaterialTheme.colorScheme.primary)
                                }
                                IconButton(onClick = { deleteTarget = c }) {
                                    Icon(Icons.Default.Delete, contentDescription = stringResource(R.string.action_delete), tint = DangerRed)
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
        var nome by remember { mutableStateOf(editingClient?.nome ?: "") }
        var telefone by remember { mutableStateOf(editingClient?.telefone ?: "") }
        var notas by remember { mutableStateOf(editingClient?.notas ?: "") }

        AlertDialog(
            onDismissRequest = { showFormDialog = false },
            title = {
                Text(stringResource(if (editingClient == null) R.string.clients_add else R.string.clients_edit))
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = nome,
                        onValueChange = { nome = it },
                        label = { Text(stringResource(R.string.field_client_name)) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = telefone,
                        onValueChange = { telefone = it },
                        label = { Text(stringResource(R.string.clients_phone)) },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = notas,
                        onValueChange = { notas = it },
                        label = { Text(stringResource(R.string.clients_notes)) },
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    if (nome.isNotBlank()) {
                        viewModel.saveCliente(
                            ClienteEntity(
                                id = editingClient?.id ?: 0L,
                                nome = nome.trim(),
                                telefone = telefone.trim(),
                                notas = notas.trim(),
                                criadoEm = editingClient?.criadoEm ?: System.currentTimeMillis()
                            )
                        )
                        viewModel.emitMessage(R.string.msg_client_saved)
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
            text = { Text(stringResource(R.string.clients_confirm_delete)) },
            confirmButton = {
                TextButton(onClick = {
                    viewModel.deleteCliente(target.id)
                    viewModel.emitMessage(R.string.msg_client_deleted)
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
