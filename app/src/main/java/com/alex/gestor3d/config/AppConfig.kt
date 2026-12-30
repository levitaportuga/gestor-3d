package com.alex.gestor3d.config

import com.alex.gestor3d.BuildConfig

/**
 * Configurações globais do Gestor 3D.
 */
object AppConfig {
    /**
     * Controla a exibição do banner fixo do AdMob no rodapé do app.
     * Altere para `false` caso deseje desativar os anúncios em uma build específica.
     */
    const val mostrarAnuncios: Boolean = true

    /**
     * ID oficial de teste do Google AdMob para Banner.
     * Substitua pelo seu ID de bloco de anúncios real antes de publicar na Play Store.
     */
    const val ADMOB_BANNER_ID: String = "ca-app-pub-3940256099942544/6300978111"

    /**
     * Web Client ID do Google Cloud OAuth 2.0 configurado via BuildConfig.
     */
    val GOOGLE_WEB_CLIENT_ID: String
        get() = BuildConfig.GOOGLE_WEB_CLIENT_ID

    fun isGoogleClientIdConfigured(): Boolean =
        GOOGLE_WEB_CLIENT_ID.isNotBlank() &&
            !GOOGLE_WEB_CLIENT_ID.startsWith("SEU_WEB_CLIENT_ID")
}
