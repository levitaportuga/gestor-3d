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
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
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
    private val driveService: DriveBackupService
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private var autoSyncJob: Job? = null

    private val _cloudStatus = MutableStateFlow(CloudStatus.DISCONNECTED)
    val cloudStatus: StateFlow<CloudStatus> = _cloudStatus.asStateFlow()

    val vendasFlow: Flow<List<VendaEntity>> = db.vendaDao().observeAll()
    val orcamentosFlow: Flow<List<OrcamentoEntity>> = db.orcamentoDao().observeAll()
    val clientesFlow: Flow<List<ClienteEntity>> = db.clienteDao().observeAll()
    val preferencesFlow: Flow<UserPreferences> = preferences.preferencesFlow

    init {
        scope.launch {
            val prefs = preferences.getSnapshot()
            _cloudStatus.value = if (prefs.googleEmail != null) CloudStatus.OFFLINE else CloudStatus.DISCONNECTED
        }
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
            version = 2,
            updatedAt = prefs.updatedAt,
            padroes = prefs.padroes,
            clientes = db.clienteDao().getAll().map { it.toDto() },
            orcamentos = db.orcamentoDao().getAll().map { it.toDto() },
            vendas = db.vendaDao().getAll().map { it.toDto() }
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
            if (remote.updatedAt > localPrefs.updatedAt || (localEmpty && remoteHasData)) {
                applyBackupPayload(remote)
                preferences.setLastSyncAt(System.currentTimeMillis())
                _cloudStatus.value = CloudStatus.ONLINE
                Result.success("downloaded")
            } else if (localPrefs.updatedAt > remote.updatedAt) {
                val upload = driveService.uploadPrimarySync(accessToken, buildBackupPayload())
                if (upload.isSuccess) {
                    preferences.setLastSyncAt(System.currentTimeMillis())
                    _cloudStatus.value = CloudStatus.ONLINE
                    Result.success("uploaded")
                } else {
                    _cloudStatus.value = CloudStatus.OFFLINE
                    Result.failure(upload.exceptionOrNull()!!)
                }
            } else {
                preferences.setLastSyncAt(System.currentTimeMillis())
                _cloudStatus.value = CloudStatus.ONLINE
                Result.success("up_to_date")
            }
        } else {
            val upload = driveService.uploadPrimarySync(accessToken, buildBackupPayload())
            if (upload.isSuccess) {
                preferences.setLastSyncAt(System.currentTimeMillis())
                _cloudStatus.value = CloudStatus.ONLINE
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
        _cloudStatus.value = if (res.isSuccess) CloudStatus.ONLINE else CloudStatus.OFFLINE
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
        _cloudStatus.value = CloudStatus.ONLINE
        return Result.success(Unit)
    }

    private suspend fun applyBackupPayload(payload: BackupPayload) {
        db.vendaDao().deleteAll()
        db.orcamentoDao().deleteAll()
        db.clienteDao().deleteAll()

        db.vendaDao().insertAll(payload.vendas.map { VendaEntity.fromDto(it) })
        db.orcamentoDao().insertAll(payload.orcamentos.map { OrcamentoEntity.fromDto(it) })
        db.clienteDao().insertAll(payload.clientes.map { ClienteEntity.fromDto(it) })

        val ts = if (payload.updatedAt > 0) payload.updatedAt else System.currentTimeMillis()
        preferences.savePadroes(payload.padroes, ts)
    }

    suspend fun disconnectGoogle() {
        authManager.signOut()
        preferences.setGoogleAccount(null, null)
        _cloudStatus.value = CloudStatus.DISCONNECTED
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
