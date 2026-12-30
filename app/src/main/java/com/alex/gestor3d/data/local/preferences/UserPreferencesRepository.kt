package com.alex.gestor3d.data.local.preferences

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.doublePreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.alex.gestor3d.domain.model.IdiomaApp
import com.alex.gestor3d.domain.model.Moeda
import com.alex.gestor3d.domain.model.PadroesCalculadora
import com.alex.gestor3d.domain.model.TemaApp
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "gestor3d_prefs")

data class UserPreferences(
    val moeda: Moeda = Moeda.EUR,
    val idioma: IdiomaApp = IdiomaApp.SISTEMA,
    val tema: TemaApp = TemaApp.ESCURO,
    val padroes: PadroesCalculadora = PadroesCalculadora(),
    val storeName: String = "",
    val storeWhatsapp: String = "",
    val storeInstagram: String = "",
    val storeTiktok: String = "",
    val storeFooter: String = "",
    val updatedAt: Long = 0L,
    val googleEmail: String? = null,
    val googleDisplayName: String? = null,
    val lastSyncAt: Long = 0L
)

class UserPreferencesRepository(private val context: Context) {
    private object Keys {
        val MOEDA = stringPreferencesKey("moeda")
        val IDIOMA = stringPreferencesKey("idioma")
        val TEMA = stringPreferencesKey("tema")
        val PRECO_KG = doublePreferencesKey("padrao_preco_kg")
        val CUSTO_HORA = doublePreferencesKey("padrao_custo_hora")
        val TAXA_FALHA = doublePreferencesKey("padrao_taxa_falha")
        val MARGEM_LUCRO = doublePreferencesKey("padrao_margem_lucro")
        val STORE_NAME = stringPreferencesKey("store_name")
        val STORE_WHATSAPP = stringPreferencesKey("store_whatsapp")
        val STORE_INSTAGRAM = stringPreferencesKey("store_instagram")
        val STORE_TIKTOK = stringPreferencesKey("store_tiktok")
        val STORE_FOOTER = stringPreferencesKey("store_footer")
        val UPDATED_AT = longPreferencesKey("updated_at")
        val GOOGLE_EMAIL = stringPreferencesKey("google_email")
        val GOOGLE_NAME = stringPreferencesKey("google_name")
        val LAST_SYNC_AT = longPreferencesKey("last_sync_at")
    }

    val preferencesFlow: Flow<UserPreferences> = context.dataStore.data.map { prefs ->
        UserPreferences(
            moeda = Moeda.fromCodigo(prefs[Keys.MOEDA] ?: Moeda.EUR.codigo),
            idioma = IdiomaApp.fromTag(prefs[Keys.IDIOMA] ?: IdiomaApp.SISTEMA.tag),
            tema = TemaApp.fromKey(prefs[Keys.TEMA] ?: TemaApp.ESCURO.key),
            padroes = PadroesCalculadora(
                precoKg = prefs[Keys.PRECO_KG] ?: 20.0,
                custoHora = prefs[Keys.CUSTO_HORA] ?: 0.50,
                taxaFalha = prefs[Keys.TAXA_FALHA] ?: 10.0,
                margemLucro = prefs[Keys.MARGEM_LUCRO] ?: 100.0
            ),
            storeName = prefs[Keys.STORE_NAME] ?: "",
            storeWhatsapp = prefs[Keys.STORE_WHATSAPP] ?: "",
            storeInstagram = prefs[Keys.STORE_INSTAGRAM] ?: "",
            storeTiktok = prefs[Keys.STORE_TIKTOK] ?: "",
            storeFooter = prefs[Keys.STORE_FOOTER] ?: "",
            updatedAt = prefs[Keys.UPDATED_AT] ?: 0L,
            googleEmail = prefs[Keys.GOOGLE_EMAIL],
            googleDisplayName = prefs[Keys.GOOGLE_NAME],
            lastSyncAt = prefs[Keys.LAST_SYNC_AT] ?: 0L
        )
    }

    suspend fun getSnapshot(): UserPreferences = preferencesFlow.first()

    suspend fun setMoeda(moeda: Moeda) {
        context.dataStore.edit { it[Keys.MOEDA] = moeda.codigo }
    }

    suspend fun setIdioma(idioma: IdiomaApp) {
        context.dataStore.edit { it[Keys.IDIOMA] = idioma.tag }
    }

    suspend fun setTema(tema: TemaApp) {
        context.dataStore.edit { it[Keys.TEMA] = tema.key }
    }

    suspend fun setStoreInfo(
        name: String,
        whatsapp: String,
        instagram: String,
        tiktok: String,
        footer: String,
        updatedAt: Long
    ) {
        context.dataStore.edit {
            it[Keys.STORE_NAME] = name
            it[Keys.STORE_WHATSAPP] = whatsapp
            it[Keys.STORE_INSTAGRAM] = instagram
            it[Keys.STORE_TIKTOK] = tiktok
            it[Keys.STORE_FOOTER] = footer
            it[Keys.UPDATED_AT] = updatedAt
        }
    }

    suspend fun savePadroes(padroes: PadroesCalculadora, updatedAt: Long) {
        context.dataStore.edit {
            it[Keys.PRECO_KG] = padroes.precoKg
            it[Keys.CUSTO_HORA] = padroes.custoHora
            it[Keys.TAXA_FALHA] = padroes.taxaFalha
            it[Keys.MARGEM_LUCRO] = padroes.margemLucro
            it[Keys.UPDATED_AT] = updatedAt
        }
    }

    suspend fun setUpdatedAt(timestamp: Long) {
        context.dataStore.edit { it[Keys.UPDATED_AT] = timestamp }
    }

    suspend fun setGoogleAccount(email: String?, displayName: String?) {
        context.dataStore.edit {
            if (email != null) it[Keys.GOOGLE_EMAIL] = email else it.remove(Keys.GOOGLE_EMAIL)
            if (displayName != null) it[Keys.GOOGLE_NAME] = displayName else it.remove(Keys.GOOGLE_NAME)
        }
    }

    suspend fun setLastSyncAt(timestamp: Long) {
        context.dataStore.edit { it[Keys.LAST_SYNC_AT] = timestamp }
    }
}
