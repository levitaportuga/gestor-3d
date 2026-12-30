package com.alex.gestor3d.config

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
     * IMPORTANTE — Configuração para Login com Conta Google em produção:
     * 1. Acesse o Google Cloud Console -> APIs e Serviços -> Credenciais.
     * 2. Crie um ID do cliente OAuth do tipo "Aplicativo da Web" (Web application)
     *    e também um do tipo "Android" com o package `com.alex.gestor3d` + SHA-1 do seu keystore.
     * 3. Cole abaixo o Client ID do "Aplicativo da Web" (termina em .apps.googleusercontent.com).
     * 4. Ative a "Google Drive API" no mesmo projeto do Google Cloud.
     */
    const val GOOGLE_WEB_CLIENT_ID: String = "SEU_WEB_CLIENT_ID.apps.googleusercontent.com"

    fun isGoogleClientIdConfigured(): Boolean =
        GOOGLE_WEB_CLIENT_ID.isNotBlank() &&
            !GOOGLE_WEB_CLIENT_ID.startsWith("SEU_WEB_CLIENT_ID")
}
