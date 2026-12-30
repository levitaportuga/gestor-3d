# Especificação Técnica — Gestor 3D v2 (Android Nativo)

> **Status:** Aguardando aprovação  
> **Branch:** `v2-nativo` (código HTML/JS legado preservado intacto na raiz e na branch `main`)  
> **Objetivo:** Migrar o aplicativo **Gestor 3D** (atualmente em HTML/CSS/JS empacotado com Apache Cordova) para um aplicativo Android 100% nativo, moderno e offline-first usando **Kotlin**, **Jetpack Compose**, **Material 3** e **Room Database**, mantendo toda a lógica de negócios existente e adicionando 4 novas funcionalidades.

---

## 1. Análise do Projeto Atual (Versão Legada)

### 1.1 Arquivos Analisados
- [index.html](file:///home/antigravity/levitaportuga/gestor-3d/index.html) (2.194 linhas contendo HTML, CSS e toda a lógica JS + `localStorage` + integração com Google Apps Script).
- [.github/workflows/build.yml](file:///home/antigravity/levitaportuga/gestor-3d/.github/workflows/build.yml) (pipeline de build Cordova + assinatura APK).
- [icone.png](file:///home/antigravity/levitaportuga/gestor-3d/icone.png) e [icone3.png](file:///home/antigravity/levitaportuga/gestor-3d/icone3.png) (ativos visuais do aplicativo).

### 1.2 Identidade, Build e Assinatura (GitHub Actions)
Conforme definido em `.github/workflows/build.yml`:
- **`applicationId` / Package Name:** `com.alex.gestor3d`
- **Nome do App:** `Gestor 3D`
- **SDK / Ambiente atual:** `ubuntu-24.04`, Java 17 (Temurin), Android SDK 34 (`platforms;android-34`, `build-tools;34.0.0`).
- **Tema base / Splash:** Fundo escuro `#121212` com ícone centralizado.
- **Assinatura de Release:**
  - `KEYSTORE_BASE64` (decodificado para `app.keystore`)
  - `KEYSTORE_PASSWORD`
  - `KEY_ALIAS`
  - `KEY_PASSWORD`
- **Artefato gerado:** `Gestor-3D-APK` (`*.apk` de release assinado).

> **Diretriz para a v2:** O novo projeto Gradle nativo manterá exatamente o mesmo `applicationId = "com.alex.gestor3d"` e os mesmos 4 *secrets* no GitHub Actions para garantir compatibilidade de atualização (*upgrade in-place*) sobre instalações existentes.

---

## 2. Lógica de Negócio Atual a Ser Preservada

### 2.1 Identidade Visual (Tema Escuro)
A paleta atual será traduzida para um tema **Material 3** fiel ao visual já utilizado pelos usuários:
- **Background:** `#121212`
- **Surface / Cards:** `#1C1F24` e `#252A32`
- **Outline / Borders:** `#2E3540`
- **Primary / Accent:** `#38BDF8` (ciano claro) / `#0284C7`
- **Secondary / Destaque:** `#EA862A` (laranja)
- **Success:** `#22C55E` | **Warning:** `#F59E0B` | **Error:** `#EF4444` | **WhatsApp:** `#25D366`

### 2.2 Calculadora 3D
**Entradas:**
- `nomePeca` (opcional)
- `itensPorMesa` (inteiro >= 1, padrão `1`)
- `itensTotal` (inteiro >= 1, padrão `1`)
- `pesoMesaG` (decimal, em gramas)
- `precoKg` * (decimal, preço do filamento por kg)
- `horas` e `minutos` (inteiros >= 0; `minutos` 0..59)
- `custoHora` * (decimal, energia/desgaste por hora)
- `extrasMesa` (decimal, custos adicionais da mesa)
- `taxaFalhaPct` * (decimal, %)
- `margemLucroPct` * (decimal, %)

**Padrões salvos (`*`):**
- Valores iniciais padrão: `precoKg = 20.0`, `custoHora = 0.50`, `taxaFalha = 10.0`, `margemLucro = 100.0`.
- Ação **"Guardar Padrão"** persiste esses 4 valores localmente (e no backup na nuvem).

**Fórmulas exatas (cálculo em tempo real):**
```text
fatorQuantidade     = itensTotal / itensPorMesa
custoFilamentoMesa  = (pesoMesaG / 1000.0) * precoKg
tempoTotalHoras     = horas + (minutos / 60.0)
custoTempoMesa      = tempoTotalHoras * custoHora
subtotalMesa        = custoFilamentoMesa + custoTempoMesa + extrasMesa
valorFalhaMesa      = subtotalMesa * (taxaFalhaPct / 100.0)
custoTotalMesa      = subtotalMesa + valorFalhaMesa

custoUnitario       = custoTotalMesa / itensPorMesa
custoTotalPedido    = custoUnitario * itensTotal

filamentoTotal      = custoFilamentoMesa * fatorQuantidade
tempoTotal          = custoTempoMesa * fatorQuantidade
extrasFalhaTotal    = (extrasMesa + valorFalhaMesa) * fatorQuantidade

lucro               = custoTotalPedido * (margemPct / 100.0)
precoVenda          = custoTotalPedido + lucro
precoVendaUnitario  = precoVenda / itensTotal
```

**Ações:**
- **Enviar p/ Orçamento:** Preenche quantidade (`itensTotal`), preço unitário (`precoVendaUnitario`) e nome do item no formulário de Novo Orçamento e navega para a aba Orçamentos.
- **Enviar p/ Venda:** Preenche os mesmos dados no formulário de Nova Venda e navega para a aba Vendas.
- **Limpar Calculadora:** Limpa nome, peso, tempo e extras; restaura quantidades para `1` e reaplica os padrões salvos.

### 2.3 Fluxo de Orçamentos
- **KPIs no topo:** Contagem e soma financeira de **Orçamentos Pendentes** e **Orçamentos Aprovados**.
- **Campos do formulário:** `data` (padrão hoje), `cliente`, `item`, `qtd` (>= 1), `precoUnit`, `lucroTipo` (`nenhum`, `percentual`, `fixo`), `lucroValor`.
- **Cálculo:**
  - `subtotal = round2(qtd * precoUnit)` ("Minha Parte")
  - `lucroCalculado`: `0` (se `nenhum`), `round2(subtotal * (lucroValor / 100))` (se `percentual`), ou `round2(lucroValor)` (se `fixo`) ("Parte do Vendedor")
  - `valorTotal = round2(subtotal + lucroCalculado)`
- **Filtros e Busca:** Abas `Todos`, `Pendentes`, `Aprovados` + campo de pesquisa por cliente ou item. Ordenação por data decrescente e depois ID decrescente.
- **Ações por orçamento:**
  - **WhatsApp:** Copia mensagem formatada (com saudação, item, quantidade, valor unitário quando `qtd > 1`, e valor total na moeda ativa) para a área de transferência (com opção de compartilhamento nativo).
  - **Enviar p/ Vendas (Aprovar):** Pede confirmação (inclusive se já aprovado anteriormente, permitindo reenvio), marca `aprovado = true`, cria uma nova venda com `pagoMim = 0`, `pagoVendedor = 0`, `pago = false`, e abre a aba Vendas.
  - **Editar / Apagar:** Edição no formulário com destaque visual e botão de cancelar; exclusão com confirmação.

### 2.4 Registro de Vendas, Comissões e Pagamentos Parciais
- **KPIs no topo (4 cartões):**
  1. `A Receber (Total)` (`totalPendente`)
  2. `Recebido (Total)` (`totalPago`)
  3. `Para Mim` (`mimPago` + subtítulo `Falta: mimFalta`)
  4. `Para o Vendedor` (`vendPago` + subtítulo `Falta: vendFalta`)
- **Campos do formulário:** `data`, `cliente`, `item`, `qtd`, `precoUnit`, `lucroTipo`, `lucroValor`, checkbox `Pago integralmente` e campos opcionais de sinal inicial (`pagoMim` e `pagoVendedor`).
- **Regras de normalização e quitação (`normalizarVenda`):**
  - `subtotal = round2(qtd * precoUnit)`
  - `totalPago = round2(pagoMim + pagoVendedor)`
  - `faltaMim = round2(max(0, subtotal - pagoMim))`
  - `faltaVendedor = round2(max(0, lucroCalc - pagoVendedor))`
  - `faltaTotal = round2(max(0, valorTotal - totalPago))`
  - `estaPago = faltaTotal <= 0.009 && valorTotal > 0`
  - `ehParcial = !estaPago && totalPago > 0.009`
- **Ações por venda:**
  - **+ Pagamento:** Expande painel inline para abater valores parciais (`addMim` e `addVend`), somando aos montantes já pagos e recalculando o status (`Pendente` -> `Parcial` -> `Pago`).
  - **Alternar Status (Badge):** Se pendente ou parcial, quita 100% (`pagoMim = subtotal`, `pagoVendedor = lucroCalc`, `pago = true`). Se já quitado, solicita confirmação para zerar os pagamentos e voltar para `Pendente`.
  - **Editar / Apagar:** Com confirmação para exclusão.
  - **Filtros e Busca:** `Todas`, `Pendentes`, `Pagas` + pesquisa por cliente ou item.
- **Exportação CSV:**
  - Gera arquivo CSV delimitado por `;` com BOM UTF-8 contendo todas as vendas ordenadas por data (`Data;Cliente;Item;Qtd;Preco Unit;Minha Parte;Parte Vendedor;Valor Total;Pago Mim;Pago Vendedor;Falta Pagar;Estado`) e compartilha/salva via `FileProvider` + Sharesheet nativo do Android.

### 2.5 Estrutura de Dados Atual
Originalmente armazenada em `localStorage` (`g3d_vendas`, `g3d_orcamentos`, `g3d_padroes`, `g3d_updated`), será migrada para entidades Room e serializada em JSON para o backup na nuvem.

---

## 3. Arquitetura Nativa (Kotlin + Jetpack Compose + Material 3 + Room)

### 3.1 Stack Tecnológica
- **Linguagem:** Kotlin
- **UI:** Jetpack Compose + Material 3 (`Scaffold` com `NavigationBar` de 4 destinos: *Calculadora*, *Orçamentos*, *Vendas*, *Configurações/Nuvem*).
- **Arquitetura:** MVVM com fluxo unidirecional de estado (`StateFlow` / `ViewModel` + `Repository` + `DataSource`).
- **Banco de Dados Local:** **Room Database** (`gestor3d_db`) para operação 100% offline-first.
- **Preferências Locais:** **Jetpack DataStore (Preferences)** para moeda, idioma, padrões da calculadora, timestamp `updatedAt` e metadados da conta Google conectada.
- **Rede / Serialização:** `kotlinx.serialization` + `OkHttp` / `Retrofit` para chamadas à API REST do Google Drive (`appDataFolder`).

### 3.2 Estrutura de Pacotes Sugerida (`com.alex.gestor3d`)
```text
com.alex.gestor3d/
├── config/
│   └── AppConfig.kt               # Flag mostrarAnuncios = true e constantes globais
├── data/
│   ├── local/
│   │   ├── AppDatabase.kt         # Room Database
│   │   ├── dao/                   # VendaDao, OrcamentoDao, ClienteDao
│   │   ├── entity/                # VendaEntity, OrcamentoEntity, ClienteEntity
│   │   └── preferences/           # UserPreferencesRepository (DataStore)
│   ├── remote/
│   │   ├── GoogleAuthManager.kt   # Credential Manager + AuthorizationClient (Drive appDataFolder)
│   │   └── DriveBackupService.kt  # Upload/Download/Listagem JSON na pasta appDataFolder
│   └── repository/                # BackupRepository, VendaRepository, OrcamentoRepository, ClienteRepository
├── domain/
│   ├── model/                     # Modelos de domínio, enums Moeda, Idioma, TipoLucro
│   └── usecase/                   # Calculadora3DUseCase, NormalizarVendaUseCase, ExportarCsvUseCase
├── ui/
│   ├── theme/                     # Color.kt, Theme.kt (paleta Gestor 3D em Material 3)
│   ├── components/                # AdMobBannerFooter, ResultBox, KpiCard, SaleCard, QuoteCard
│   ├── navigation/                # NavGraph + BottomNavigationBar
│   └── screens/
│       ├── calculator/            # CalculadoraScreen + CalculadoraViewModel
│       ├── quotes/                # OrcamentosScreen + OrcamentosViewModel
│       ├── sales/                 # VendasScreen + VendasViewModel
│       └── settings/              # ConfiguracoesScreen + ConfiguracoesViewModel (Moeda, Idioma, Google Drive, CSV)
└── util/
    ├── CurrencyFormatter.kt       # Formatação automática conforme moeda selecionada
    └── LocaleHelper.kt            # Troca de idioma in-app via AppCompatDelegate
```

### 3.3 Modelagem do Room Database
1. **`vendas` (`VendaEntity`)**:
   - `id: Long` (PrimaryKey)
   - `data: String` (`YYYY-MM-DD`)
   - `cliente: String`
   - `item: String`
   - `qtd: Int`
   - `precoUnit: Double`
   - `lucroTipo: String` (`"nenhum"`, `"percentual"`, `"fixo"`)
   - `lucroValor: Double`
   - `lucroCalculado: Double`
   - `valor: Double`
   - `pagoMim: Double`
   - `pagoVendedor: Double`
   - `pago: Boolean`
2. **`orcamentos` (`OrcamentoEntity`)**:
   - `id: Long` (PrimaryKey)
   - `data: String` (`YYYY-MM-DD`)
   - `cliente: String`
   - `item: String`
   - `qtd: Int`
   - `precoUnit: Double`
   - `lucroTipo: String`
   - `lucroValor: Double`
   - `lucroCalculado: Double`
   - `valor: Double`
   - `aprovado: Boolean`
3. **`clientes` (`ClienteEntity`)**:
   - `id: Long` (PrimaryKey, autoGenerate = true)
   - `nome: String` (único / indexado)
   - `telefone: String?` (opcional)
   - `criadoEm: Long`
   - *Uso:* Alimentado automaticamente ao salvar orçamentos/vendas para oferecer sugestões (autocomplete) e incluído no backup JSON na nuvem.

---

## 4. Especificação das 4 Novas Funcionalidades

### 4.1 Monetização (AdMob)
- **Dependência:** `com.google.android.gms:play-services-ads`.
- **Configuração no `AndroidManifest.xml`:**
  - `<meta-data android:name="com.google.android.gms.ads.APPLICATION_ID" android:value="ca-app-pub-3940256099942544~3347511713" />`
- **ID do Banner de Teste:** `ca-app-pub-3940256099942544/6300978111`.
- **Controle por variável simples:**
  ```kotlin
  object AppConfig {
      const val mostrarAnuncios: Boolean = true
      const val ADMOB_BANNER_ID: String = "ca-app-pub-3940256099942544/6300978111"
  }
  ```
- **Posicionamento na UI:**
  - Banner fixo no rodapé do `Scaffold` principal (acima ou integrado ao `bottomBar`), exibido apenas quando `AppConfig.mostrarAnuncios == true`.
  - Quando `mostrarAnuncios == false`, o componente não é renderizado e não ocupa espaço na tela.

### 4.2 Múltiplas Moedas
- **Moedas suportadas (`enum class Moeda`):**
  - `EUR` — Euro (`€`) *(padrão inicial)*
  - `BRL` — Real (`R$`)
  - `USD` — Dólar (`$`)
  - `GBP` — Libra (`£`)
- **Seletor:** Disponível na aba **Configurações / Nuvem**, salvo no `DataStore`.
- **Aplicação automática:**
  - Todos os textos monetários (KPIs, resultados da calculadora, cards de orçamentos/vendas, rótulos de inputs como `Filamento (€/kg)` -> `Filamento (R$/kg)`, mensagens copiadas para WhatsApp e cabeçalho/valores da exportação CSV) usam o `CurrencyFormatter` reativo ligado ao estado da moeda selecionada.

### 4.3 Múltiplos Idiomas
- **Idiomas suportados:**
  - Português (`values/strings.xml` — padrão)
  - Inglês (`values-en/strings.xml`)
  - Espanhol (`values-es/strings.xml`)
- **Seletor no App:**
  - Disponível na aba **Configurações / Nuvem** (`Português`, `English`, `Español`, além da opção `Idioma do sistema`).
  - Utiliza `AppCompatDelegate.setApplicationLocales(LocaleListCompat.forLanguageTags(tag))` + `locales_config.xml` (`android:localeConfig`), garantindo funcionamento imediato dentro do próprio app em qualquer versão do Android suportada sem depender apenas da configuração global do aparelho.
- **Cobertura:** 100% dos textos de interface, toasts, confirmações, filtros, status e mensagens de WhatsApp estarão externalizados nos arquivos `strings.xml`.

### 4.4 Login com Conta Google e Backup na Nuvem (`appDataFolder`)
Substitui a antiga configuração manual de URL do Google Apps Script + senha secreta por autenticação oficial por usuário:
- **Autenticação:**
  1. **Credential Manager** (`androidx.credentials:credentials` + `com.google.android.libraries.identity.googleid:googleid`) para login com a Conta Google do usuário (exibindo nome, e-mail e avatar na tela de Configurações e indicador de status no cabeçalho).
  2. **Autorização de Drive:** `Identity.getAuthorizationClient(context)` solicitando o escopo `https://www.googleapis.com/auth/drive.appdata` (`DriveScopes.DRIVE_APPDATA`), que concede acesso **exclusivo** à pasta privada oculta do app no Google Drive do usuário (`appDataFolder`), sem acesso a outros arquivos pessoais do usuário.
- **Formato do Backup JSON (`gestor3d_backup.json`):**
  ```json
  {
    "version": 2,
    "updatedAt": 1735580000000,
    "padroes": { "precoKg": 20.0, "custoHora": 0.5, "taxaFalha": 10.0, "margemLucro": 100.0 },
    "clientes": [ ... ],
    "orcamentos": [ ... ],
    "vendas": [ ... ]
  }
  ```
- **Funcionamento Offline-First e Sincronização Automática:**
  - O aplicativo funciona integralmente offline lendo e gravando no **Room Database**.
  - Se o usuário estiver logado e conectado à internet:
    - Ao abrir o app: compara o `updatedAt` local com o `gestor3d_backup.json` no `appDataFolder` e atualiza o lado mais antigo (se local vazio e nuvem com dados, restaura automaticamente).
    - Ao criar/editar/apagar vendas, orçamentos, clientes ou padrões: agenda upload automático em segundo plano (com *debounce* para evitar requisições excessivas).
    - Na aba Configurações/Nuvem: permite **Sincronizar agora**, **Criar cópia de backup**, **Listar/Restaurar backups** salvos no `appDataFolder` e **Desconectar conta Google**.

---

## 5. Novo Pipeline de Build (GitHub Actions)
Após a implementação do código nativo, o arquivo `.github/workflows/build.yml` será atualizado para:
1. Remover a instalação de Node.js, ImageMagick e Cordova.
2. Configurar **Java 17** e cache do **Gradle**.
3. Decodificar `KEYSTORE_BASE64` e configurar as variáveis `KEYSTORE_PASSWORD`, `KEY_ALIAS`, `KEY_PASSWORD` no `signingConfigs` do `app/build.gradle.kts`.
4. Executar `./gradlew assembleRelease`.
5. Publicar o APK assinado via `actions/upload-artifact@v4`.
