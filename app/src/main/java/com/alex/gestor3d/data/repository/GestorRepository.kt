package com.alex.gestor3d.data.repository

import android.content.Context
import com.alex.gestor3d.data.local.AppDatabase
import com.alex.gestor3d.data.local.entity.ClienteEntity
import com.alex.gestor3d.data.local.entity.OrcamentoEntity
import com.alex.gestor3d.data.local.entity.VendaEntity
import com.alex.gestor3d.data.local.preferences.UserPreferences
import com.alex.gestor3d.data.local.preferences.UserPreferencesRepository
import com.alex.gestor3d.data.remote.DriveAuthState
import com.alex.gestor3d.data.remote.DriveBackupService
import com.alex.gestor3d.data.remote.DriveFileMeta
import com.alex.gestor3d.data.remote.GoogleAuthManager
import com.alex.gestor3d.domain.model.BackupPayload
import com.alex.gestor3d.domain.model.CloudStatus
import com.alex.gestor3d.domain.model.IdiomaApp
import com.alex.gestor3d.domain.model.Moeda
import com.alex.gestor3d.domain.model.PadroesCalculadora
import com.alex.gestor3d.domain.model.TemaApp
import com.alex.gestor3d.domain.usecase.NormalizarVendaUseCase
import com.alex.gestor3d.util.CurrencyFormatter
import com.alex.gestor3d.util.NetworkMonitor
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.launch
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class GestorRepository(
    private val context: Context,
    private val db: AppDatabase,
    val preferences: UserPreferencesRepository,
    val authManager: GoogleAuthManager,
    private val driveService: DriveBackupService,
    private val networkMonitor: NetworkMonitor
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private var autoSyncJob: Job? = null

    private val _cloudStatus = MutableStateFlow(CloudStatus.LOCAL_MODE)
    val cloudStatus: StateFlow<CloudStatus> = _cloudStatus.asStateFlow()

    val isOnline: StateFlow<Boolean> = networkMonitor.isOnline

    private val _logoVersion = MutableStateFlow(0L)
    val logoVersion: StateFlow<Long> = _logoVersion.asStateFlow()

    val vendasFlow: Flow<List<VendaEntity>> = db.vendaDao().observeAll()
    val orcamentosFlow: Flow<List<OrcamentoEntity>> = db.orcamentoDao().observeAll()
    val clientesFlow: Flow<List<ClienteEntity>> = db.clienteDao().observeAll()
    val presetsFlow: Flow<List<com.alex.gestor3d.data.local.entity.MaterialPresetEntity>> = db.materialPresetDao().observeAll()
    val filamentosFlow: Flow<List<com.alex.gestor3d.data.local.entity.FilamentSpoolEntity>> = db.filamentSpoolDao().observeAll()
    val preferencesFlow: Flow<UserPreferences> = preferences.preferencesFlow

    init {
        scope.launch {
            seedDefaultPresetsIfEmpty()
        }
        scope.launch {
            combine(
                networkMonitor.isOnline,
                preferences.preferencesFlow
            ) { online, prefs ->
                Pair(online, prefs.googleEmail)
            }
                .distinctUntilChanged()
                .collect { (online, email) ->
                    if (email == null) {
                        _cloudStatus.value = CloudStatus.LOCAL_MODE
                    } else if (!online) {
                        _cloudStatus.value = CloudStatus.OFFLINE
                    } else {
                        val authState = authManager.authorizeDriveAppData()
                        if (authState is DriveAuthState.Authorized) {
                            syncWithToken(authState.accessToken)
                        } else {
                            _cloudStatus.value = CloudStatus.OFFLINE
                        }
                    }
                }
        }
    }

    private suspend fun seedDefaultPresetsIfEmpty() {
        if (db.materialPresetDao().getAll().isEmpty()) {
            db.materialPresetDao().insertAll(
                listOf(
                    com.alex.gestor3d.data.local.entity.MaterialPresetEntity(nome = "PLA"),
                    com.alex.gestor3d.data.local.entity.MaterialPresetEntity(nome = "PETG"),
                    com.alex.gestor3d.data.local.entity.MaterialPresetEntity(nome = "ABS"),
                    com.alex.gestor3d.data.local.entity.MaterialPresetEntity(nome = "TPU"),
                    com.alex.gestor3d.data.local.entity.MaterialPresetEntity(nome = "Silk")
                )
            )
        }
    }

    suspend fun upsertPreset(preset: com.alex.gestor3d.data.local.entity.MaterialPresetEntity) {
        db.materialPresetDao().upsert(preset)
        markDirtyAndScheduleSync()
    }

    suspend fun deletePreset(id: Long) {
        db.materialPresetDao().deleteById(id)
        markDirtyAndScheduleSync()
    }

    suspend fun upsertFilamento(spool: com.alex.gestor3d.data.local.entity.FilamentSpoolEntity) {
        db.filamentSpoolDao().upsert(spool)
        markDirtyAndScheduleSync()
    }

    suspend fun deleteFilamento(id: Long) {
        db.filamentSpoolDao().deleteById(id)
        markDirtyAndScheduleSync()
    }

    suspend fun deductFilamentStock(filamentoId: Long, pesoGastoG: Double) {
        if (pesoGastoG <= 0.0) return
        val spool = db.filamentSpoolDao().findById(filamentoId) ?: return
        val novoRestante = (spool.pesoRestanteG - pesoGastoG).coerceAtLeast(0.0)
        db.filamentSpoolDao().upsert(spool.copy(pesoRestanteG = novoRestante))
        markDirtyAndScheduleSync()
    }

    suspend fun setStoreInfo(
        name: String,
        whatsapp: String,
        instagram: String,
        tiktok: String,
        footer: String = ""
    ) {
        preferences.setStoreInfo(name, whatsapp, instagram, tiktok, footer, System.currentTimeMillis())
        scheduleAutoSync()
    }

    suspend fun saveStoreLogo(uri: android.net.Uri): Boolean {
        val ok = com.alex.gestor3d.util.StoreLogoManager.saveResizedPngFromUri(context, uri)
        if (ok) {
            _logoVersion.value = System.currentTimeMillis()
            markDirtyAndScheduleSync()
        }
        return ok
    }

    suspend fun removeStoreLogo() {
        com.alex.gestor3d.util.StoreLogoManager.deleteLogo(context)
        _logoVersion.value = System.currentTimeMillis()
        markDirtyAndScheduleSync()
    }

    suspend fun upsertOrcamento(orcamento: OrcamentoEntity) {
        db.orcamentoDao().upsert(orcamento)
        ensureClientExists(orcamento.cliente)
        markDirtyAndScheduleSync()
    }

    suspend fun deleteOrcamento(id: Long) {
        db.orcamentoDao().deleteById(id)
        markDirtyAndScheduleSync()
    }

    suspend fun upsertVenda(venda: VendaEntity) {
        db.vendaDao().upsert(venda)
        ensureClientExists(venda.cliente)
        markDirtyAndScheduleSync()
    }

    suspend fun deleteVenda(id: Long) {
        db.vendaDao().deleteById(id)
        markDirtyAndScheduleSync()
    }

    suspend fun upsertCliente(cliente: ClienteEntity) {
        if (cliente.id == 0L) {
            val existing = db.clienteDao().findByName(cliente.nome.trim())
            if (existing != null) {
                db.clienteDao().update(
                    existing.copy(
                        telefone = cliente.telefone.ifBlank { existing.telefone },
                        notas = cliente.notas.ifBlank { existing.notas }
                    )
                )
            } else {
                db.clienteDao().insert(cliente.copy(nome = cliente.nome.trim()))
            }
        } else {
            db.clienteDao().update(cliente.copy(nome = cliente.nome.trim()))
        }
        markDirtyAndScheduleSync()
    }

    suspend fun deleteCliente(id: Long) {
        db.clienteDao().deleteById(id)
        markDirtyAndScheduleSync()
    }

    private suspend fun ensureClientExists(nomeRaw: String) {
        val nome = nomeRaw.trim()
        if (nome.isBlank()) return
        if (db.clienteDao().findByName(nome) == null) {
            db.clienteDao().insert(ClienteEntity(nome = nome))
        }
    }

    suspend fun savePadroes(padroes: PadroesCalculadora) {
        preferences.savePadroes(padroes, System.currentTimeMillis())
        scheduleAutoSync()
    }

    suspend fun setMoeda(moeda: Moeda) = preferences.setMoeda(moeda)
    suspend fun setIdioma(idioma: IdiomaApp) = preferences.setIdioma(idioma)
    suspend fun setTema(tema: TemaApp) = preferences.setTema(tema)

    private suspend fun markDirtyAndScheduleSync() {
        preferences.setUpdatedAt(System.currentTimeMillis())
        scheduleAutoSync()
    }

    private fun scheduleAutoSync() {
        autoSyncJob?.cancel()
        autoSyncJob = scope.launch {
            delay(2500L)
            val prefs = preferences.getSnapshot()
            if (prefs.googleEmail != null) {
                val authState = authManager.authorizeDriveAppData()
                if (authState is DriveAuthState.Authorized) {
                    syncWithToken(authState.accessToken)
                }
            }
        }
    }

    suspend fun buildBackupPayload(): BackupPayload {
        val prefs = preferences.getSnapshot()
        return BackupPayload(
            version = 3,
            updatedAt = prefs.updatedAt,
            padroes = prefs.padroes,
            storeName = prefs.storeName,
            storeWhatsapp = prefs.storeWhatsapp,
            storeInstagram = prefs.storeInstagram,
            storeTiktok = prefs.storeTiktok,
            storeFooter = prefs.storeFooter,
            storeLogoBase64 = com.alex.gestor3d.util.StoreLogoManager.encodeLogoToBase64(context),
            clientes = db.clienteDao().getAll().map { it.toDto() },
            orcamentos = db.orcamentoDao().getAll().map { it.toDto() },
            vendas = db.vendaDao().getAll().map { it.toDto() },
            presets = db.materialPresetDao().getAll().map { it.toDto() },
            filamentos = db.filamentSpoolDao().getAll().map { it.toDto() }
        )
    }

    suspend fun syncWithToken(accessToken: String): Result<String> {
        _cloudStatus.value = CloudStatus.SYNCING
        val localPrefs = preferences.getSnapshot()
        val localVendas = db.vendaDao().getAll()
        val localOrcamentos = db.orcamentoDao().getAll()
        val localEmpty = localVendas.isEmpty() && localOrcamentos.isEmpty()

        val remoteResult = driveService.downloadPrimarySync(accessToken)
        if (remoteResult.isFailure) {
            _cloudStatus.value = CloudStatus.OFFLINE
            return Result.failure(remoteResult.exceptionOrNull()!!)
        }

        val remote = remoteResult.getOrNull()
        return if (remote != null) {
            val remoteHasData = remote.vendas.isNotEmpty() || remote.orcamentos.isNotEmpty()
            if (remote.updatedAt > localPrefs.updatedAt || (localEmpty && localPrefs.updatedAt == 0L && remoteHasData)) {
                applyBackupPayload(remote)
                preferences.setLastSyncAt(System.currentTimeMillis())
                _cloudStatus.value = CloudStatus.SYNCED
                Result.success("downloaded")
            } else if (localPrefs.updatedAt > remote.updatedAt) {
                val upload = driveService.uploadPrimarySync(accessToken, buildBackupPayload())
                if (upload.isSuccess) {
                    preferences.setLastSyncAt(System.currentTimeMillis())
                    _cloudStatus.value = CloudStatus.SYNCED
                    Result.success("uploaded")
                } else {
                    _cloudStatus.value = CloudStatus.OFFLINE
                    Result.failure(upload.exceptionOrNull()!!)
                }
            } else {
                preferences.setLastSyncAt(System.currentTimeMillis())
                _cloudStatus.value = CloudStatus.SYNCED
                Result.success("up_to_date")
            }
        } else {
            val upload = driveService.uploadPrimarySync(accessToken, buildBackupPayload())
            if (upload.isSuccess) {
                preferences.setLastSyncAt(System.currentTimeMillis())
                _cloudStatus.value = CloudStatus.SYNCED
                Result.success("uploaded")
            } else {
                _cloudStatus.value = CloudStatus.OFFLINE
                Result.failure(upload.exceptionOrNull()!!)
            }
        }
    }

    suspend fun createSnapshotBackup(accessToken: String): Result<Unit> {
        _cloudStatus.value = CloudStatus.SYNCING
        val stamp = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US).format(Date())
        val fileName = "gestor3d_snapshot_$stamp.json"
        val res = driveService.createSnapshotBackup(accessToken, buildBackupPayload(), fileName)
        _cloudStatus.value = if (res.isSuccess) CloudStatus.SYNCED else CloudStatus.OFFLINE
        return res
    }

    suspend fun listDriveBackups(accessToken: String): Result<List<DriveFileMeta>> =
        driveService.listAppDataFiles(accessToken)

    suspend fun restoreBackupFile(accessToken: String, fileId: String): Result<Unit> {
        _cloudStatus.value = CloudStatus.SYNCING
        val download = driveService.downloadBackup(accessToken, fileId)
        if (download.isFailure) {
            _cloudStatus.value = CloudStatus.OFFLINE
            return Result.failure(download.exceptionOrNull()!!)
        }
        val payload = download.getOrNull()!!
        applyBackupPayload(payload)
        preferences.setLastSyncAt(System.currentTimeMillis())
        _cloudStatus.value = CloudStatus.SYNCED
        return Result.success(Unit)
    }

    private suspend fun applyBackupPayload(payload: BackupPayload) {
        db.vendaDao().deleteAll()
        db.orcamentoDao().deleteAll()
        db.clienteDao().deleteAll()

        db.vendaDao().insertAll(payload.vendas.map { VendaEntity.fromDto(it) })
        db.orcamentoDao().insertAll(payload.orcamentos.map { OrcamentoEntity.fromDto(it) })
        db.clienteDao().insertAll(payload.clientes.map { ClienteEntity.fromDto(it) })

        if (payload.presets.isNotEmpty()) {
            db.materialPresetDao().deleteAll()
            db.materialPresetDao().insertAll(
                payload.presets.map { com.alex.gestor3d.data.local.entity.MaterialPresetEntity.fromDto(it) }
            )
        }

        if (payload.filamentos.isNotEmpty()) {
            db.filamentSpoolDao().deleteAll()
            db.filamentSpoolDao().insertAll(
                payload.filamentos.map { com.alex.gestor3d.data.local.entity.FilamentSpoolEntity.fromDto(it) }
            )
        }

        val ts = if (payload.updatedAt > 0) payload.updatedAt else System.currentTimeMillis()
        preferences.savePadroes(payload.padroes, ts)
        if (payload.storeName.isNotBlank() || payload.storeWhatsapp.isNotBlank() ||
            payload.storeInstagram.isNotBlank() || payload.storeTiktok.isNotBlank() ||
            payload.storeFooter.isNotBlank()
        ) {
            preferences.setStoreInfo(
                payload.storeName,
                payload.storeWhatsapp,
                payload.storeInstagram,
                payload.storeTiktok,
                payload.storeFooter,
                ts
            )
        }
        if (payload.storeLogoBase64.isNotBlank()) {
            com.alex.gestor3d.util.StoreLogoManager.restoreLogoFromBase64(context, payload.storeLogoBase64)
            _logoVersion.value = System.currentTimeMillis()
        }
    }

    suspend fun disconnectGoogle() {
        authManager.signOut()
        preferences.setGoogleAccount(null, null)
        _cloudStatus.value = CloudStatus.LOCAL_MODE
    }

    suspend fun exportSalesCsv(
        headerTemplate: String,
        statusPaid: String,
        statusPartial: String,
        statusPending: String,
        moeda: Moeda
    ): File? {
        val vendas = db.vendaDao().getAll()
        if (vendas.isEmpty()) return null

        val header = String.format(Locale.US, headerTemplate, moeda.codigo)
        val lines = mutableListOf(header)

        vendas.forEach { v ->
            val n = NormalizarVendaUseCase.normalizar(
                qtdRaw = v.qtd,
                precoUnitRaw = v.precoUnit,
                lucroCalculadoRaw = v.lucroCalculado,
                valorRaw = v.valor,
                pagoMimRaw = v.pagoMim,
                pagoVendedorRaw = v.pagoVendedor,
                pagoFlag = v.pago
            )
            val cli = v.cliente.replace(";", ",")
            val it = v.item.replace(";", ",")
            val status = when {
                n.estaPago -> statusPaid
                n.ehParcial -> statusPartial
                else -> statusPending
            }
            lines.add(
                listOf(
                    v.data,
                    cli,
                    it,
                    n.qtd.toString(),
                    CurrencyFormatter.formatCsvNumber(n.precoUnit),
                    CurrencyFormatter.formatCsvNumber(n.subtotal),
                    CurrencyFormatter.formatCsvNumber(n.lucroCalc),
                    CurrencyFormatter.formatCsvNumber(n.valorTotal),
                    CurrencyFormatter.formatCsvNumber(n.pagoMim),
                    CurrencyFormatter.formatCsvNumber(n.pagoVendedor),
                    CurrencyFormatter.formatCsvNumber(n.faltaTotal),
                    status
                ).joinToString(";")
            )
        }

        val today = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())
        val outFile = File(context.cacheDir, "gestor_3d_vendas_$today.csv")
        outFile.writeText("\uFEFF" + lines.joinToString("\r\n"), Charsets.UTF_8)
        return outFile
    }
}
