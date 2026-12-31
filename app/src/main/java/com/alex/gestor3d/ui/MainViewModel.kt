package com.alex.gestor3d.ui

import android.app.Activity
import android.app.PendingIntent
import android.content.Intent
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.alex.gestor3d.data.local.entity.ClienteEntity
import com.alex.gestor3d.data.local.entity.OrcamentoEntity
import com.alex.gestor3d.data.local.entity.VendaEntity
import com.alex.gestor3d.data.local.preferences.UserPreferences
import com.alex.gestor3d.data.remote.DriveAuthState
import com.alex.gestor3d.data.remote.DriveFileMeta
import com.alex.gestor3d.data.repository.GestorRepository
import com.alex.gestor3d.domain.model.CloudStatus
import com.alex.gestor3d.domain.model.IdiomaApp
import com.alex.gestor3d.domain.model.Moeda
import com.alex.gestor3d.domain.model.PadroesCalculadora
import com.alex.gestor3d.domain.model.TemaApp
import com.alex.gestor3d.domain.usecase.NormalizarVendaUseCase
import com.alex.gestor3d.domain.usecase.round2
import com.alex.gestor3d.util.LocaleHelper
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

data class TransferDraft(
    val item: String,
    val qtd: Int,
    val precoUnit: Double,
    val custoProducao: Double = 0.0,
    val filamentoId: Long? = null,
    val pesoGastoG: Double = 0.0
)

enum class AppTab {
    CALCULATOR, QUOTES, SALES, CLIENTS, SETTINGS
}

enum class PendingDriveAction {
    SYNC, BACKUP, LIST_BACKUPS, RESTORE
}

class MainViewModel(
    private val repository: GestorRepository
) : ViewModel() {

    val preferences: StateFlow<UserPreferences> = repository.preferencesFlow
        .stateIn(viewModelScope, SharingStarted.Eagerly, UserPreferences())

    val vendas: StateFlow<List<VendaEntity>> = repository.vendasFlow
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    val orcamentos: StateFlow<List<OrcamentoEntity>> = repository.orcamentosFlow
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    val clientes: StateFlow<List<ClienteEntity>> = repository.clientesFlow
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    val presets: StateFlow<List<com.alex.gestor3d.data.local.entity.MaterialPresetEntity>> = repository.presetsFlow
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    val filamentos: StateFlow<List<com.alex.gestor3d.data.local.entity.FilamentSpoolEntity>> = repository.filamentosFlow
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    val cloudStatus: StateFlow<CloudStatus> = repository.cloudStatus
    val isOnline: StateFlow<Boolean> = repository.isOnline
    val logoVersion: StateFlow<Long> = repository.logoVersion

    private val _currentTab = MutableStateFlow(AppTab.CALCULATOR)
    val currentTab: StateFlow<AppTab> = _currentTab.asStateFlow()

    private val _showFilamentos = MutableStateFlow(false)
    val showFilamentos: StateFlow<Boolean> = _showFilamentos.asStateFlow()

    private val _quoteDraft = MutableStateFlow<TransferDraft?>(null)
    val quoteDraft: StateFlow<TransferDraft?> = _quoteDraft.asStateFlow()

    private val _saleDraft = MutableStateFlow<TransferDraft?>(null)
    val saleDraft: StateFlow<TransferDraft?> = _saleDraft.asStateFlow()

    private val _driveBackups = MutableStateFlow<List<DriveFileMeta>>(emptyList())
    val driveBackups: StateFlow<List<DriveFileMeta>> = _driveBackups.asStateFlow()

    private val _isDriveBusy = MutableStateFlow(false)
    val isDriveBusy: StateFlow<Boolean> = _isDriveBusy.asStateFlow()

    private val _snackbarEvents = MutableSharedFlow<Int>()
    val snackbarEvents = _snackbarEvents.asSharedFlow()

    private val _snackbarTextEvents = MutableSharedFlow<String>()
    val snackbarTextEvents = _snackbarTextEvents.asSharedFlow()

    private val _driveResolutionRequest = MutableSharedFlow<PendingIntent>()
    val driveResolutionRequest = _driveResolutionRequest.asSharedFlow()

    private var pendingDriveAction: PendingDriveAction? = null
    private var pendingRestoreFileId: String? = null

    fun selectTab(tab: AppTab) {
        _showFilamentos.value = false
        _currentTab.value = tab
    }

    fun openFilamentos() {
        _showFilamentos.value = true
    }

    fun closeFilamentos() {
        _showFilamentos.value = false
    }

    fun emitMessage(resId: Int) {
        viewModelScope.launch { _snackbarEvents.emit(resId) }
    }

    fun emitTextMessage(text: String) {
        viewModelScope.launch { _snackbarTextEvents.emit(text) }
    }

    fun todayDate(): String =
        SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())

    // === Calculadora ===
    fun savePadroes(padroes: PadroesCalculadora) {
        viewModelScope.launch {
            repository.savePadroes(padroes)
        }
    }

    fun sendToQuote(draft: TransferDraft) {
        _quoteDraft.value = draft
        _showFilamentos.value = false
        _currentTab.value = AppTab.QUOTES
    }

    fun consumeQuoteDraft() {
        _quoteDraft.value = null
    }

    fun sendToSale(draft: TransferDraft) {
        _saleDraft.value = draft
        _showFilamentos.value = false
        _currentTab.value = AppTab.SALES
    }

    fun consumeSaleDraft() {
        _saleDraft.value = null
    }

    // === Presets de Materiais ===
    fun savePreset(preset: com.alex.gestor3d.data.local.entity.MaterialPresetEntity) {
        viewModelScope.launch(kotlinx.coroutines.Dispatchers.IO) { repository.upsertPreset(preset) }
    }

    fun deletePreset(id: Long) {
        viewModelScope.launch(kotlinx.coroutines.Dispatchers.IO) { repository.deletePreset(id) }
    }

    // === Filamentos (Stock) ===
    fun saveFilamento(spool: com.alex.gestor3d.data.local.entity.FilamentSpoolEntity) {
        viewModelScope.launch(kotlinx.coroutines.Dispatchers.IO) { repository.upsertFilamento(spool) }
    }

    fun deleteFilamento(id: Long) {
        viewModelScope.launch(kotlinx.coroutines.Dispatchers.IO) { repository.deleteFilamento(id) }
    }

    fun setStoreInfo(name: String, whatsapp: String, instagram: String, tiktok: String) {
        val normIg = normalizeSocialHandle(instagram)
        val normTt = normalizeSocialHandle(tiktok)
        viewModelScope.launch(kotlinx.coroutines.Dispatchers.IO) {
            repository.setStoreInfo(name.trim(), whatsapp.trim(), normIg, normTt)
        }
    }

    private fun normalizeSocialHandle(raw: String): String {
        val t = raw.trim()
        if (t.isBlank()) return ""
        return if (t.startsWith("@")) t else "@$t"
    }

    fun saveStoreLogo(uri: android.net.Uri) {
        viewModelScope.launch(kotlinx.coroutines.Dispatchers.IO) {
            val ok = repository.saveStoreLogo(uri)
            emitMessage(if (ok) com.alex.gestor3d.R.string.msg_logo_saved else com.alex.gestor3d.R.string.msg_logo_error)
        }
    }

    fun removeStoreLogo() {
        viewModelScope.launch(kotlinx.coroutines.Dispatchers.IO) {
            repository.removeStoreLogo()
            emitMessage(com.alex.gestor3d.R.string.msg_logo_removed)
        }
    }

    // === Orçamentos ===
    fun saveOrcamento(orcamento: OrcamentoEntity) {
        viewModelScope.launch(kotlinx.coroutines.Dispatchers.IO) {
            repository.upsertOrcamento(orcamento)
        }
    }

    fun deleteOrcamento(id: Long) {
        viewModelScope.launch(kotlinx.coroutines.Dispatchers.IO) {
            repository.deleteOrcamento(id)
        }
    }

    fun approveOrcamentoToSale(orcamento: OrcamentoEntity, deductStock: Boolean = true) {
        viewModelScope.launch(kotlinx.coroutines.Dispatchers.IO) {
            repository.upsertOrcamento(orcamento.copy(aprovado = true))
            val novaVenda = VendaEntity(
                id = System.currentTimeMillis(),
                data = todayDate(),
                cliente = orcamento.cliente,
                item = orcamento.item,
                qtd = orcamento.qtd.coerceAtLeast(1),
                precoUnit = orcamento.precoUnit,
                lucroTipo = orcamento.lucroTipo,
                lucroValor = orcamento.lucroValor,
                lucroCalculado = round2(orcamento.lucroCalculado),
                valor = round2(orcamento.valor),
                pagoMim = 0.0,
                pagoVendedor = 0.0,
                pago = false,
                statusProducao = com.alex.gestor3d.domain.model.StatusProducao.NA_FILA.key,
                custoProducao = round2(orcamento.custoProducao),
                filamentoId = orcamento.filamentoId,
                pesoGastoG = orcamento.pesoGastoG
            )
            repository.upsertVenda(novaVenda)
            if (deductStock && orcamento.filamentoId != null && orcamento.pesoGastoG > 0.0) {
                repository.deductFilamentStock(orcamento.filamentoId, orcamento.pesoGastoG)
            }
            _currentTab.value = AppTab.SALES
        }
    }

    // === Vendas ===
    fun saveVenda(venda: VendaEntity, deductStock: Boolean = false) {
        viewModelScope.launch(kotlinx.coroutines.Dispatchers.IO) {
            repository.upsertVenda(venda)
            if (deductStock && venda.filamentoId != null && venda.pesoGastoG > 0.0) {
                repository.deductFilamentStock(venda.filamentoId, venda.pesoGastoG)
            }
        }
    }

    fun deleteVenda(id: Long) {
        viewModelScope.launch(kotlinx.coroutines.Dispatchers.IO) {
            repository.deleteVenda(id)
        }
    }

    fun updateVendaStatusProducao(
        venda: VendaEntity,
        status: com.alex.gestor3d.domain.model.StatusProducao
    ) {
        viewModelScope.launch(kotlinx.coroutines.Dispatchers.IO) {
            repository.upsertVenda(venda.copy(statusProducao = status.key))
        }
    }

    fun applyPartialPayment(venda: VendaEntity, addMim: Double, addVend: Double): Boolean {
        val n = NormalizarVendaUseCase.normalizar(
            venda.qtd, venda.precoUnit, venda.lucroCalculado, venda.valor,
            venda.pagoMim, venda.pagoVendedor, venda.pago
        )
        val newMim = round2(n.pagoMim + addMim)
        val newVend = round2(n.pagoVendedor + addVend)
        val updatedNorm = NormalizarVendaUseCase.normalizar(
            venda.qtd, venda.precoUnit, venda.lucroCalculado, venda.valor,
            newMim, newVend, false
        )
        viewModelScope.launch(kotlinx.coroutines.Dispatchers.IO) {
            repository.upsertVenda(
                venda.copy(
                    pagoMim = newMim,
                    pagoVendedor = newVend,
                    pago = updatedNorm.estaPago
                )
            )
        }
        return updatedNorm.estaPago
    }

    fun toggleFullPayment(venda: VendaEntity, markPaid: Boolean) {
        val n = NormalizarVendaUseCase.normalizar(
            venda.qtd, venda.precoUnit, venda.lucroCalculado, venda.valor,
            venda.pagoMim, venda.pagoVendedor, venda.pago
        )
        val updated = if (markPaid) {
            venda.copy(pagoMim = n.subtotal, pagoVendedor = n.lucroCalc, pago = true)
        } else {
            venda.copy(pagoMim = 0.0, pagoVendedor = 0.0, pago = false)
        }
        viewModelScope.launch(kotlinx.coroutines.Dispatchers.IO) {
            repository.upsertVenda(updated)
        }
    }

    // === Clientes ===
    fun saveCliente(cliente: ClienteEntity) {
        viewModelScope.launch(kotlinx.coroutines.Dispatchers.IO) {
            repository.upsertCliente(cliente)
        }
    }

    fun deleteCliente(id: Long) {
        viewModelScope.launch(kotlinx.coroutines.Dispatchers.IO) {
            repository.deleteCliente(id)
        }
    }

    // === Configurações ===
    fun setMoeda(moeda: Moeda) {
        viewModelScope.launch { repository.setMoeda(moeda) }
    }

    fun setIdioma(idioma: IdiomaApp) {
        viewModelScope.launch {
            repository.setIdioma(idioma)
            LocaleHelper.applyLanguage(idioma)
        }
    }

    fun setTema(tema: TemaApp) {
        viewModelScope.launch { repository.setTema(tema) }
    }

    // === Google Auth & Drive ===
    fun signInWithGoogle(activity: Activity, onError: (String) -> Unit) {
        viewModelScope.launch {
            _isDriveBusy.value = true
            val signInResult = repository.authManager.signInWithGoogle(activity)
            if (signInResult.isFailure) {
                _isDriveBusy.value = false
                onError(signInResult.exceptionOrNull()?.message ?: "Auth error")
                return@launch
            }
            val user = signInResult.getOrNull()!!
            repository.preferences.setGoogleAccount(user.email, user.displayName)
            _isDriveBusy.value = false
            triggerDriveAction(PendingDriveAction.SYNC, onSuccess = {}, onError = onError)
        }
    }

    fun signOutGoogle() {
        viewModelScope.launch {
            repository.disconnectGoogle()
            _driveBackups.value = emptyList()
        }
    }

    fun triggerDriveAction(
        action: PendingDriveAction,
        restoreFileId: String? = null,
        onSuccess: (String) -> Unit,
        onError: (String) -> Unit
    ) {
        viewModelScope.launch {
            _isDriveBusy.value = true
            pendingDriveAction = action
            pendingRestoreFileId = restoreFileId

            when (val auth = repository.authManager.authorizeDriveAppData()) {
                is DriveAuthState.Authorized -> {
                    executeDriveWithToken(auth.accessToken, action, restoreFileId, onSuccess, onError)
                }
                is DriveAuthState.NeedsResolution -> {
                    _isDriveBusy.value = false
                    _driveResolutionRequest.emit(auth.intentSender)
                }
                is DriveAuthState.Error -> {
                    _isDriveBusy.value = false
                    onError(auth.message)
                }
            }
        }
    }

    fun handleDriveResolutionResult(
        data: Intent?,
        onSuccess: (String) -> Unit,
        onError: (String) -> Unit
    ) {
        val token = repository.authManager.extractTokenFromActivityResult(data)
        val action = pendingDriveAction
        val restoreId = pendingRestoreFileId
        if (token != null && action != null) {
            viewModelScope.launch {
                _isDriveBusy.value = true
                executeDriveWithToken(token, action, restoreId, onSuccess, onError)
            }
        } else {
            _isDriveBusy.value = false
        }
    }

    private suspend fun executeDriveWithToken(
        token: String,
        action: PendingDriveAction,
        restoreFileId: String?,
        onSuccess: (String) -> Unit,
        onError: (String) -> Unit
    ) {
        try {
            when (action) {
                PendingDriveAction.SYNC -> {
                    val res = repository.syncWithToken(token)
                    if (res.isSuccess) onSuccess(res.getOrNull() ?: "ok")
                    else onError(res.exceptionOrNull()?.message ?: "Sync error")
                }
                PendingDriveAction.BACKUP -> {
                    val res = repository.createSnapshotBackup(token)
                    if (res.isSuccess) {
                        val list = repository.listDriveBackups(token).getOrNull()
                        if (list != null) _driveBackups.value = list
                        onSuccess("backup_ok")
                    } else {
                        onError(res.exceptionOrNull()?.message ?: "Backup error")
                    }
                }
                PendingDriveAction.LIST_BACKUPS -> {
                    val res = repository.listDriveBackups(token)
                    if (res.isSuccess) {
                        _driveBackups.value = res.getOrNull().orEmpty()
                        onSuccess("listed")
                    } else {
                        onError(res.exceptionOrNull()?.message ?: "List error")
                    }
                }
                PendingDriveAction.RESTORE -> {
                    if (restoreFileId != null) {
                        val res = repository.restoreBackupFile(token, restoreFileId)
                        if (res.isSuccess) onSuccess("restored")
                        else onError(res.exceptionOrNull()?.message ?: "Restore error")
                    }
                }
            }
        } finally {
            _isDriveBusy.value = false
        }
    }

    suspend fun exportSalesCsv(
        headerTemplate: String,
        statusPaid: String,
        statusPartial: String,
        statusPending: String
    ): File? = repository.exportSalesCsv(
        headerTemplate = headerTemplate,
        statusPaid = statusPaid,
        statusPartial = statusPartial,
        statusPending = statusPending,
        moeda = preferences.value.moeda
    )

    class Factory(private val repository: GestorRepository) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return MainViewModel(repository) as T
        }
    }
}
