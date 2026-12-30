package com.alex.gestor3d.ui.screens.settings

import android.app.Activity
import android.content.Intent
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.content.FileProvider
import com.alex.gestor3d.R
import com.alex.gestor3d.config.AppConfig
import com.alex.gestor3d.data.local.preferences.UserPreferences
import com.alex.gestor3d.data.remote.DriveFileMeta
import com.alex.gestor3d.domain.model.IdiomaApp
import com.alex.gestor3d.domain.model.Moeda
import com.alex.gestor3d.domain.model.TemaApp
import com.alex.gestor3d.ui.MainViewModel
import com.alex.gestor3d.ui.PendingDriveAction
import com.alex.gestor3d.ui.theme.DangerRed
import com.alex.gestor3d.ui.theme.OrangeHighlight
import com.alex.gestor3d.ui.theme.SuccessGreen
import com.alex.gestor3d.ui.theme.WarningAmber
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ConfiguracoesScreen(
    viewModel: MainViewModel,
    prefs: UserPreferences,
    filamentoCount: Int,
    logoVersion: Long,
    driveBackups: List<DriveFileMeta>,
    isDriveBusy: Boolean
) {
    val context = LocalContext.current
    val activity = context as? Activity
    val scope = rememberCoroutineScope()

    val logoPickerLauncher = androidx.activity.compose.rememberLauncherForActivityResult(
        contract = androidx.activity.result.contract.ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            viewModel.saveStoreLogo(uri)
        }
    }

    val logoBitmap = androidx.compose.runtime.remember(logoVersion) {
        com.alex.gestor3d.util.StoreLogoManager.loadLogoBitmap(context)
    }

    var storeNameInput by androidx.compose.runtime.saveable.rememberSaveable(prefs.storeName) {
        androidx.compose.runtime.mutableStateOf(prefs.storeName)
    }
    var storeWhatsappInput by androidx.compose.runtime.saveable.rememberSaveable(prefs.storeWhatsapp) {
        androidx.compose.runtime.mutableStateOf(prefs.storeWhatsapp)
    }
    var storeInstagramInput by androidx.compose.runtime.saveable.rememberSaveable(prefs.storeInstagram) {
        androidx.compose.runtime.mutableStateOf(prefs.storeInstagram)
    }
    var storeTiktokInput by androidx.compose.runtime.saveable.rememberSaveable(prefs.storeTiktok) {
        androidx.compose.runtime.mutableStateOf(prefs.storeTiktok)
    }

    val lastSyncText = if (prefs.lastSyncAt > 0L) {
        SimpleDateFormat("dd/MM/yyyy HH:mm", Locale.getDefault()).format(Date(prefs.lastSyncAt))
    } else {
        stringResource(R.string.settings_google_never_synced)
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Atalho Stock de Filamentos
        Card(
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.5f)),
            shape = RoundedCornerShape(14.dp)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(15.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = stringResource(R.string.filaments_title),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
                Button(
                    onClick = { viewModel.openFilamentos() },
                    shape = RoundedCornerShape(10.dp)
                ) {
                    Text(stringResource(R.string.filaments_manage_btn, filamentoCount))
                }
            }
        }

        // Dados da Loja (PDF de Orçamento)
        Card(
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
            shape = RoundedCornerShape(14.dp)
        ) {
            Column(
                modifier = Modifier.padding(15.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = stringResource(R.string.settings_store_title),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
                androidx.compose.material3.OutlinedTextField(
                    value = storeNameInput,
                    onValueChange = { storeNameInput = it },
                    label = { Text(stringResource(R.string.settings_store_name)) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                androidx.compose.material3.OutlinedTextField(
                    value = storeWhatsappInput,
                    onValueChange = { storeWhatsappInput = it },
                    label = { Text(stringResource(R.string.settings_store_whatsapp)) },
                    keyboardOptions = androidx.compose.foundation.text.KeyboardOptions(
                        keyboardType = androidx.compose.ui.text.input.KeyboardType.Phone
                    ),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                androidx.compose.material3.OutlinedTextField(
                    value = storeInstagramInput,
                    onValueChange = { storeInstagramInput = it },
                    label = { Text(stringResource(R.string.settings_store_instagram)) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                androidx.compose.material3.OutlinedTextField(
                    value = storeTiktokInput,
                    onValueChange = { storeTiktokInput = it },
                    label = { Text(stringResource(R.string.settings_store_tiktok)) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                Text(
                    text = stringResource(R.string.settings_store_logo_title),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                if (logoBitmap != null) {
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(10.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                    ) {
                        androidx.compose.foundation.Image(
                            bitmap = logoBitmap.asImageBitmap(),
                            contentDescription = stringResource(R.string.settings_store_logo_title),
                            contentScale = androidx.compose.ui.layout.ContentScale.Fit,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(84.dp)
                                .padding(8.dp)
                        )
                    }
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(
                        onClick = { logoPickerLauncher.launch(arrayOf("image/png")) },
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(10.dp)
                    ) {
                        Text(stringResource(R.string.settings_store_logo_select))
                    }
                    if (logoBitmap != null) {
                        OutlinedButton(
                            onClick = { viewModel.removeStoreLogo() },
                            border = BorderStroke(1.dp, DangerRed),
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = DangerRed),
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(10.dp)
                        ) {
                            Text(stringResource(R.string.settings_store_logo_remove))
                        }
                    }
                }

                Button(
                    onClick = {
                        viewModel.setStoreInfo(
                            name = storeNameInput,
                            whatsapp = storeWhatsappInput,
                            instagram = storeInstagramInput,
                            tiktok = storeTiktokInput
                        )
                        viewModel.emitMessage(R.string.msg_store_saved)
                    },
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(10.dp)
                ) {
                    Text(stringResource(R.string.settings_store_save))
                }
            }
        }
        // Aparência, Moeda e Idioma
        Card(
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
            shape = RoundedCornerShape(14.dp)
        ) {
            Column(
                modifier = Modifier.padding(15.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = stringResource(R.string.settings_appearance_title),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )

                // Tema
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = stringResource(R.string.settings_theme),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilterChip(
                            selected = prefs.tema == TemaApp.SISTEMA,
                            onClick = { viewModel.setTema(TemaApp.SISTEMA) },
                            label = { Text(stringResource(R.string.theme_system)) },
                            modifier = Modifier.weight(1f)
                        )
                        FilterChip(
                            selected = prefs.tema == TemaApp.ESCURO,
                            onClick = { viewModel.setTema(TemaApp.ESCURO) },
                            label = { Text(stringResource(R.string.theme_dark)) },
                            modifier = Modifier.weight(1f)
                        )
                        FilterChip(
                            selected = prefs.tema == TemaApp.CLARO,
                            onClick = { viewModel.setTema(TemaApp.CLARO) },
                            label = { Text(stringResource(R.string.theme_light)) },
                            modifier = Modifier.weight(1f)
                        )
                    }
                }

                // Moeda
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = stringResource(R.string.settings_currency),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Moeda.entries.forEach { m ->
                            FilterChip(
                                selected = prefs.moeda == m,
                                onClick = { viewModel.setMoeda(m) },
                                label = { Text("${m.codigo} (${m.simbolo})") }
                            )
                        }
                    }
                }

                // Idioma
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = stringResource(R.string.settings_language),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        FilterChip(
                            selected = prefs.idioma == IdiomaApp.SISTEMA,
                            onClick = { viewModel.setIdioma(IdiomaApp.SISTEMA) },
                            label = { Text(stringResource(R.string.lang_system)) }
                        )
                        FilterChip(
                            selected = prefs.idioma == IdiomaApp.PT,
                            onClick = { viewModel.setIdioma(IdiomaApp.PT) },
                            label = { Text(stringResource(R.string.lang_pt)) }
                        )
                        FilterChip(
                            selected = prefs.idioma == IdiomaApp.EN,
                            onClick = { viewModel.setIdioma(IdiomaApp.EN) },
                            label = { Text(stringResource(R.string.lang_en)) }
                        )
                        FilterChip(
                            selected = prefs.idioma == IdiomaApp.ES,
                            onClick = { viewModel.setIdioma(IdiomaApp.ES) },
                            label = { Text(stringResource(R.string.lang_es)) }
                        )
                    }
                }
            }
        }

        // Conta Google & Backup na Nuvem (appDataFolder)
        Card(
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
            shape = RoundedCornerShape(14.dp)
        ) {
            Column(
                modifier = Modifier.padding(15.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = stringResource(R.string.settings_google_title),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = stringResource(R.string.settings_google_desc),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                if (!AppConfig.isGoogleClientIdConfigured()) {
                    Surface(
                        color = WarningAmber.copy(alpha = 0.14f),
                        border = BorderStroke(1.dp, WarningAmber),
                        shape = RoundedCornerShape(8.dp)
                    ) {
                        Text(
                            text = stringResource(R.string.settings_google_client_id_warning),
                            style = MaterialTheme.typography.labelSmall,
                            color = WarningAmber,
                            modifier = Modifier.padding(10.dp)
                        )
                    }
                }

                if (isDriveBusy) {
                    LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
                }

                if (prefs.googleEmail == null) {
                    Button(
                        onClick = {
                            if (activity != null) {
                                viewModel.signInWithGoogle(activity) { err ->
                                    viewModel.emitTextMessage(context.getString(R.string.msg_auth_error, err))
                                }
                            }
                        },
                        enabled = !isDriveBusy,
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(10.dp)
                    ) {
                        Text(stringResource(R.string.settings_google_signin))
                    }
                } else {
                    Text(
                        text = stringResource(R.string.settings_google_connected_as, prefs.googleEmail),
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.Bold,
                        color = SuccessGreen
                    )
                    Text(
                        text = stringResource(R.string.settings_google_last_sync, lastSyncText),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(
                            onClick = {
                                viewModel.triggerDriveAction(
                                    action = PendingDriveAction.SYNC,
                                    onSuccess = { viewModel.emitMessage(R.string.msg_sync_ok) },
                                    onError = { err -> viewModel.emitTextMessage(context.getString(R.string.msg_drive_error, err)) }
                                )
                            },
                            enabled = !isDriveBusy,
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(10.dp)
                        ) {
                            Text(stringResource(R.string.settings_google_sync))
                        }
                        Button(
                            onClick = {
                                viewModel.triggerDriveAction(
                                    action = PendingDriveAction.BACKUP,
                                    onSuccess = { viewModel.emitMessage(R.string.msg_backup_ok) },
                                    onError = { err -> viewModel.emitTextMessage(context.getString(R.string.msg_drive_error, err)) }
                                )
                            },
                            enabled = !isDriveBusy,
                            colors = ButtonDefaults.buttonColors(containerColor = SuccessGreen),
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(10.dp)
                        ) {
                            Text(stringResource(R.string.settings_google_backup))
                        }
                    }

                    OutlinedButton(
                        onClick = {
                            viewModel.triggerDriveAction(
                                action = PendingDriveAction.LIST_BACKUPS,
                                onSuccess = {},
                                onError = { err -> viewModel.emitTextMessage(context.getString(R.string.msg_drive_error, err)) }
                            )
                        },
                        enabled = !isDriveBusy,
                        border = BorderStroke(1.dp, OrangeHighlight),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = OrangeHighlight),
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(10.dp)
                    ) {
                        Text(stringResource(R.string.settings_google_restore))
                    }

                    driveBackups.forEach { file ->
                        Surface(
                            color = MaterialTheme.colorScheme.surfaceVariant,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                            shape = RoundedCornerShape(8.dp)
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(10.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(file.name, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                                    if (file.modifiedTime.isNotBlank()) {
                                        Text(file.modifiedTime, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                }
                                OutlinedButton(
                                    onClick = {
                                        viewModel.triggerDriveAction(
                                            action = PendingDriveAction.RESTORE,
                                            restoreFileId = file.id,
                                            onSuccess = { viewModel.emitMessage(R.string.msg_restore_ok) },
                                            onError = { err -> viewModel.emitTextMessage(context.getString(R.string.msg_drive_error, err)) }
                                        )
                                    },
                                    enabled = !isDriveBusy
                                ) {
                                    Text(stringResource(R.string.action_confirm))
                                }
                            }
                        }
                    }

                    OutlinedButton(
                        onClick = { viewModel.signOutGoogle() },
                        border = BorderStroke(1.dp, DangerRed),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = DangerRed),
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(10.dp)
                    ) {
                        Text(stringResource(R.string.settings_google_signout))
                    }
                }
            }
        }

        // Exportar CSV
        Card(
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
            shape = RoundedCornerShape(14.dp)
        ) {
            Column(
                modifier = Modifier.padding(15.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = stringResource(R.string.settings_export_title),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
                Button(
                    onClick = {
                        scope.launch {
                            val file = viewModel.exportSalesCsv(
                                headerTemplate = context.getString(R.string.csv_header),
                                statusPaid = context.getString(R.string.sale_status_paid),
                                statusPartial = context.getString(R.string.sale_status_partial),
                                statusPending = context.getString(R.string.sale_status_pending)
                            )
                            if (file == null) {
                                viewModel.emitMessage(R.string.msg_no_sales_export)
                            } else {
                                val uri = FileProvider.getUriForFile(
                                    context,
                                    "${context.packageName}.fileprovider",
                                    file
                                )
                                val shareIntent = Intent(Intent.ACTION_SEND).apply {
                                    type = "text/csv"
                                    putExtra(Intent.EXTRA_STREAM, uri)
                                    addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                                }
                                context.startActivity(Intent.createChooser(shareIntent, file.name))
                            }
                        }
                    },
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(10.dp)
                ) {
                    Text(stringResource(R.string.settings_export_csv))
                }
            }
        }

        Text(
            text = "${stringResource(R.string.app_name)} • ${stringResource(R.string.settings_version_label, com.alex.gestor3d.BuildConfig.VERSION_NAME)}",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 8.dp),
            textAlign = androidx.compose.ui.text.style.TextAlign.Center
        )

        Spacer(modifier = Modifier.height(12.dp))
    }
}
