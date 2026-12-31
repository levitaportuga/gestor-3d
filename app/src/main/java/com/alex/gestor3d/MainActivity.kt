package com.alex.gestor3d.ui

import android.app.Activity
import android.os.Bundle
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.enableEdgeToEdge
import androidx.activity.compose.setContent
import androidx.activity.result.IntentSenderRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Calculate
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.People
import androidx.compose.material.icons.filled.PointOfSale
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.alex.gestor3d.Gestor3DApp
import com.alex.gestor3d.R
import com.alex.gestor3d.ui.components.AdMobBannerFooter
import com.alex.gestor3d.ui.components.CloudStatusPill
import com.alex.gestor3d.ui.screens.calculator.CalculadoraScreen
import com.alex.gestor3d.ui.screens.clients.ClientesScreen
import com.alex.gestor3d.ui.screens.quotes.OrcamentosScreen
import com.alex.gestor3d.ui.screens.sales.VendasScreen
import com.alex.gestor3d.ui.screens.settings.ConfiguracoesScreen
import com.alex.gestor3d.ui.theme.Gestor3DTheme

class MainActivity : AppCompatActivity() {

    @OptIn(ExperimentalMaterial3Api::class)
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        val app = application as Gestor3DApp
        val factory = MainViewModel.Factory(app.repository)

        setContent {
            val viewModel: MainViewModel = viewModel(factory = factory)
            val prefs by viewModel.preferences.collectAsStateWithLifecycle()
            val vendas by viewModel.vendas.collectAsStateWithLifecycle()
            val orcamentos by viewModel.orcamentos.collectAsStateWithLifecycle()
            val clientes by viewModel.clientes.collectAsStateWithLifecycle()
            val presets by viewModel.presets.collectAsStateWithLifecycle()
            val filamentos by viewModel.filamentos.collectAsStateWithLifecycle()
            val cloudStatus by viewModel.cloudStatus.collectAsStateWithLifecycle()
            val isOnline by viewModel.isOnline.collectAsStateWithLifecycle()
            val logoVersion by viewModel.logoVersion.collectAsStateWithLifecycle()
            val currentTab by viewModel.currentTab.collectAsStateWithLifecycle()
            val showFilamentos by viewModel.showFilamentos.collectAsStateWithLifecycle()
            val quoteDraft by viewModel.quoteDraft.collectAsStateWithLifecycle()
            val saleDraft by viewModel.saleDraft.collectAsStateWithLifecycle()
            val driveBackups by viewModel.driveBackups.collectAsStateWithLifecycle()
            val isDriveBusy by viewModel.isDriveBusy.collectAsStateWithLifecycle()

            var showCloudDialog by androidx.compose.runtime.remember { androidx.compose.runtime.mutableStateOf(false) }

            val context = LocalContext.current
            val snackbarHostState = remember { SnackbarHostState() }

            val driveConsentLauncher = rememberLauncherForActivityResult(
                contract = ActivityResultContracts.StartIntentSenderForResult()
            ) { result ->
                if (result.resultCode == Activity.RESULT_OK) {
                    viewModel.handleDriveResolutionResult(
                        data = result.data,
                        onSuccess = { code ->
                            when (code) {
                                "backup_ok" -> viewModel.emitMessage(R.string.msg_backup_ok)
                                "restored" -> viewModel.emitMessage(R.string.msg_restore_ok)
                                "downloaded", "uploaded", "up_to_date" -> viewModel.emitMessage(R.string.msg_sync_ok)
                            }
                        },
                        onError = { err ->
                            viewModel.emitTextMessage(context.getString(R.string.msg_drive_error, err))
                        }
                    )
                }
            }

            LaunchedEffect(Unit) {
                viewModel.snackbarEvents.collect { resId ->
                    snackbarHostState.showSnackbar(context.getString(resId))
                }
            }

            LaunchedEffect(Unit) {
                viewModel.snackbarTextEvents.collect { text ->
                    snackbarHostState.showSnackbar(text)
                }
            }

            LaunchedEffect(Unit) {
                viewModel.driveResolutionRequest.collect { pendingIntent ->
                    val req = IntentSenderRequest.Builder(pendingIntent.intentSender).build()
                    driveConsentLauncher.launch(req)
                }
            }

            Gestor3DTheme(tema = prefs.tema) {
                Scaffold(
                    topBar = {
                        TopAppBar(
                            title = {
                                Text(
                                    text = stringResource(R.string.app_name).uppercase(),
                                    fontWeight = FontWeight.ExtraBold,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            },
                            actions = {
                                CloudStatusPill(
                                    status = cloudStatus,
                                    onClick = { showCloudDialog = true },
                                    modifier = Modifier.padding(end = 12.dp)
                                )
                            },
                            colors = TopAppBarDefaults.topAppBarColors(
                                containerColor = MaterialTheme.colorScheme.background
                            )
                        )
                    },
                    bottomBar = {
                        Column {
                            NavigationBar(
                                containerColor = MaterialTheme.colorScheme.surface
                            ) {
                                NavigationBarItem(
                                    selected = currentTab == AppTab.CALCULATOR,
                                    onClick = { viewModel.selectTab(AppTab.CALCULATOR) },
                                    icon = { Icon(Icons.Default.Calculate, contentDescription = null) },
                                    label = {
                                        Text(
                                            stringResource(R.string.nav_calculator),
                                            fontSize = androidx.compose.ui.unit.TextUnit(11f, androidx.compose.ui.unit.TextUnitType.Sp),
                                            maxLines = 1,
                                            softWrap = false
                                        )
                                    }
                                )
                                NavigationBarItem(
                                    selected = currentTab == AppTab.QUOTES,
                                    onClick = { viewModel.selectTab(AppTab.QUOTES) },
                                    icon = { Icon(Icons.Default.Description, contentDescription = null) },
                                    label = {
                                        Text(
                                            stringResource(R.string.nav_quotes),
                                            fontSize = androidx.compose.ui.unit.TextUnit(11f, androidx.compose.ui.unit.TextUnitType.Sp),
                                            maxLines = 1,
                                            softWrap = false
                                        )
                                    }
                                )
                                NavigationBarItem(
                                    selected = currentTab == AppTab.SALES,
                                    onClick = { viewModel.selectTab(AppTab.SALES) },
                                    icon = { Icon(Icons.Default.PointOfSale, contentDescription = null) },
                                    label = {
                                        Text(
                                            stringResource(R.string.nav_sales),
                                            fontSize = androidx.compose.ui.unit.TextUnit(11f, androidx.compose.ui.unit.TextUnitType.Sp),
                                            maxLines = 1,
                                            softWrap = false
                                        )
                                    }
                                )
                                NavigationBarItem(
                                    selected = currentTab == AppTab.CLIENTS,
                                    onClick = { viewModel.selectTab(AppTab.CLIENTS) },
                                    icon = { Icon(Icons.Default.People, contentDescription = null) },
                                    label = {
                                        Text(
                                            stringResource(R.string.nav_clients),
                                            fontSize = androidx.compose.ui.unit.TextUnit(11f, androidx.compose.ui.unit.TextUnitType.Sp),
                                            maxLines = 1,
                                            softWrap = false
                                        )
                                    }
                                )
                                NavigationBarItem(
                                    selected = currentTab == AppTab.SETTINGS,
                                    onClick = { viewModel.selectTab(AppTab.SETTINGS) },
                                    icon = { Icon(Icons.Default.Settings, contentDescription = null) },
                                    label = {
                                        Text(
                                            stringResource(R.string.nav_settings),
                                            fontSize = androidx.compose.ui.unit.TextUnit(11f, androidx.compose.ui.unit.TextUnitType.Sp),
                                            maxLines = 1,
                                            softWrap = false
                                        )
                                    }
                                )
                            }
                            AdMobBannerFooter()
                        }
                    },
                    snackbarHost = { SnackbarHost(hostState = snackbarHostState) }
                ) { innerPadding ->
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(innerPadding)
                    ) {
                        if (showFilamentos) {
                            com.alex.gestor3d.ui.screens.filaments.FilamentosScreen(
                                viewModel = viewModel,
                                filamentos = filamentos,
                                moeda = prefs.moeda
                            )
                        } else {
                            when (currentTab) {
                                AppTab.CALCULATOR -> CalculadoraScreen(
                                    viewModel = viewModel,
                                    padroes = prefs.padroes,
                                    presets = presets,
                                    filamentos = filamentos,
                                    moeda = prefs.moeda
                                )
                                AppTab.QUOTES -> OrcamentosScreen(
                                    viewModel = viewModel,
                                    orcamentos = orcamentos,
                                    filamentos = filamentos,
                                    draft = quoteDraft,
                                    moeda = prefs.moeda,
                                    storeName = prefs.storeName,
                                    storeWhatsapp = prefs.storeWhatsapp,
                                    storeInstagram = prefs.storeInstagram,
                                    storeTiktok = prefs.storeTiktok
                                )
                                AppTab.SALES -> VendasScreen(
                                    viewModel = viewModel,
                                    vendas = vendas,
                                    filamentos = filamentos,
                                    draft = saleDraft,
                                    moeda = prefs.moeda
                                )
                                AppTab.CLIENTS -> ClientesScreen(
                                    viewModel = viewModel,
                                    clientes = clientes,
                                    vendas = vendas,
                                    orcamentos = orcamentos,
                                    moeda = prefs.moeda
                                )
                                AppTab.SETTINGS -> ConfiguracoesScreen(
                                    viewModel = viewModel,
                                    prefs = prefs,
                                    filamentoCount = filamentos.size,
                                    logoVersion = logoVersion,
                                    driveBackups = driveBackups,
                                    isDriveBusy = isDriveBusy
                                )
                            }
                        }
                    }
                }

                if (showCloudDialog) {
                    val statusLabel = when (cloudStatus) {
                        com.alex.gestor3d.domain.model.CloudStatus.SYNCED -> stringResource(R.string.cloud_synced)
                        com.alex.gestor3d.domain.model.CloudStatus.SYNCING -> stringResource(R.string.cloud_syncing)
                        com.alex.gestor3d.domain.model.CloudStatus.OFFLINE -> stringResource(R.string.cloud_offline)
                        com.alex.gestor3d.domain.model.CloudStatus.LOCAL_MODE -> stringResource(R.string.cloud_local_mode)
                    }
                    val lastSyncText = if (prefs.lastSyncAt > 0L) {
                        java.text.SimpleDateFormat("dd/MM/yyyy HH:mm", java.util.Locale.getDefault())
                            .format(java.util.Date(prefs.lastSyncAt))
                    } else {
                        stringResource(R.string.settings_google_never_synced)
                    }

                    androidx.compose.material3.AlertDialog(
                        onDismissRequest = { showCloudDialog = false },
                        title = { Text(stringResource(R.string.cloud_dialog_title)) },
                        text = {
                            if (prefs.googleEmail != null) {
                                Column(verticalArrangement = androidx.compose.foundation.layout.Arrangement.spacedBy(6.dp)) {
                                    Text(
                                        text = statusLabel,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                    Text(
                                        text = stringResource(R.string.settings_google_connected_as, prefs.googleEmail!!),
                                        style = MaterialTheme.typography.bodySmall
                                    )
                                    Text(
                                        text = stringResource(R.string.settings_google_last_sync, lastSyncText),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            } else {
                                Text(
                                    text = stringResource(R.string.cloud_dialog_local_desc),
                                    style = MaterialTheme.typography.bodyMedium
                                )
                            }
                        },
                        confirmButton = {
                            if (prefs.googleEmail != null) {
                                androidx.compose.material3.TextButton(
                                    onClick = {
                                        showCloudDialog = false
                                        viewModel.triggerDriveAction(
                                            action = PendingDriveAction.SYNC,
                                            onSuccess = { viewModel.emitMessage(R.string.msg_sync_ok) },
                                            onError = { err -> viewModel.emitTextMessage(context.getString(R.string.msg_drive_error, err)) }
                                        )
                                    },
                                    enabled = isOnline && cloudStatus != com.alex.gestor3d.domain.model.CloudStatus.SYNCING
                                ) {
                                    Text(stringResource(R.string.cloud_dialog_sync_now))
                                }
                            } else {
                                androidx.compose.material3.TextButton(
                                    onClick = {
                                        showCloudDialog = false
                                        viewModel.selectTab(AppTab.SETTINGS)
                                    }
                                ) {
                                    Text(stringResource(R.string.cloud_dialog_go_settings))
                                }
                            }
                        },
                        dismissButton = {
                            androidx.compose.material3.TextButton(onClick = { showCloudDialog = false }) {
                                Text(stringResource(R.string.action_cancel))
                            }
                        }
                    )
                }
            }
        }
    }
}
