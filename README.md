# HubPlay

App Android nativo (Kotlin + Jetpack Compose + Material 3) para assistir e ler sua biblioteca local de filmes, séries, anime, mangá/manhwa e acessar sites oficiais em atalhos.

- **Sem API, sem servidor, sem login, sem chave.** Tudo roda no aparelho.
- **minSdk 26** (Android 8.0+) · **compileSdk 35** · **JDK 17**
- Interface em português, tema escuro.

## Baixar e instalar

1. Baixe o APK mais recente em **[Releases](https://github.com/Edward41666/HubPlay/releases/latest)** (`HubPlay.apk`).
2. No Android, permita instalar aplicativos de fontes desconhecidas para o navegador ou gerenciador de arquivos.
3. Instale e abra o HubPlay. O APK é assinado em modo debug, pronto para uso pessoal.

## Conteúdo que já vem no app

A aba **Explorar** traz um catálogo inicial grátis e legal, sem login:

- **Filmes**: Big Buck Bunny, Sintel, Elephants Dream, Tears of Steel (Creative Commons), The General (1926) e His Girl Friday (1940) (domínio público).
- **Séries**: episódios clássicos de The Beverly Hillbillies e The Dick Van Dyke Show.
- **Anime**: episódios clássicos de Gigantor e Prince Planet, mais atalhos oficiais para Muse Asia, Ani-One, Crunchyroll e Pluto TV.
- **Mangá/Manhwa**: leitores oficiais MANGA Plus, WEBTOON e Tapas.

Os vídeos tocam direto no player do HubPlay (streaming) e os sites abrem no WebView/Custom Tabs.

## Como usar

### 1. Biblioteca
- Abra **Biblioteca** → **Adicionar pasta** e escolha a pasta com seus arquivos (o seletor do sistema SAF pede a permissão e ela fica salva).
- Organize por pastas com nomes como `Filmes`, `Séries`, `Anime`, `Mangá` ou `Manhwa`; o app classifica automaticamente.
- O título da série/anime é agrupado pelo prefixo do arquivo (`Show.S01E02.mkv`) ou pela pasta (`Show/Season 1/S01E02.mkv`).
- Episódios reconhecidos: `S01E02`, `s1e2`, `1x02`, `Temporada 2 Ep 05`, `T02 Ep 03`, `Ep 02`, `Ep. 12`, `E03`.
- Toque nos chips de pastas para reescanear ou remover uma pasta; use a busca, o filtro por categoria e o filtro **Favoritos**.

### 2. Assistir
- Toque em um filme ou episódio para abrir o player.
- Faixas de áudio: toque em **Áudio** para escolher dublado/original/outras faixas do arquivo.
- Legendas: embutidas no vídeo ou externas (`.srt`, `.ass`, `.ssa`, `.vtt`) na mesma pasta do vídeo.
- Controles: toque para mostrar/ocultar; duplo toque pausa/retoma; arrastar horizontal avança/volta; arrastar vertical no lado esquerdo ajusta brilho e no direito o volume.
- Extras: velocidade (0,5x–2x), modo de exibição (ajustar/zoom/preencher), Picture-in-Picture, próximo episódio, retomada automática e overlay de fim com replay/próximo.
- Se o aparelho não suportar o codec ou o arquivo estiver corrompido, o app mostra o motivo em português.

### 3. Ler
- Abra um **CBZ/ZIP**, **PDF** ou uma **pasta de imagens**.
- Modo página com direção RTL (mangá) ou LTR, modo webtoon vertical, zoom por pinça, duplo toque para zoom e slider para pular páginas.
- O progresso é salvo por página e aparece em **Continuar lendo**.

### 4. Oficiais
- Atalhos padrão: Pluto TV, Crunchyroll, MANGA Plus, WEBTOON, Muse Asia e Ani-One (YouTube).
- Domínios oficiais abrem no WebView com tela cheia e mídia protegida (Widevine); links externos, downloads e bloqueios (401/403/451) abrem em Custom Tabs.
- Adicione ou remova atalhos na própria aba.

## Recursos

- **Biblioteca SAF**: permissão persistente, scanner recursivo, categorias Filmes/Séries/Anime/Mangá/Manhwa, parser de episódios e ordenação natural (`2` antes de `10`).
- **Capas**: quadro do vídeo (Coil VideoFrameDecoder) e primeira página de pastas de imagens, com fallback de ícone.
- **Player Media3 1.5.1**: MP4/MKV/WEBM, troca de áudio, legendas embutidas/externas, velocidade, gestos, PiP, próximo episódio, retomada, modo de exibição e mensagens de erro de codec.
- **Leitor**: CBZ, ZIP, PDF (`PdfRenderer`), pasta de imagens; página RTL/LTR, webtoon, zoom, slider, cache LRU por bytes e carregamento preguiçoso.
- **Oficiais**: WebView com JS/DOM, popups redirecionados, fullscreen, permissão de mídia protegida só em domínios oficiais, fallback Custom Tabs e atalhos editáveis.
- **Explorar**: catálogo inicial com filmes/séries/anime em domínio público ou Creative Commons, links oficiais de anime e leitores oficiais de mangá/manhwa.
- **Início**: Continuar assistindo, Continuar lendo, Favoritos, busca e seções por categoria.
- **Persistência**: Room (pastas, itens, progresso, atalhos) + SharedPreferences.
- **Tratamento de falhas**: pasta removida, permissão revogada, arquivo corrompido, rotação de tela e retomada de estado.

## Estrutura

```
app/src/main/java/com/anon/hubplay/
├── HubPlayApp.kt            Application (Room, prefs, repositório, ImageLoader)
├── data/                    Entidades, DAOs, banco, prefs, atalhos e domínios oficiais
├── library/                 Parser de episódios, ordem natural, scanner SAF, repositório
├── player/PlayerActivity.kt Player Media3 + controles Compose
├── reader/                  PageSource (ZIP/PDF/pasta) + ReaderActivity
├── officials/WebViewActivity.kt
└── ui/                      MainActivity, HubApp (NavHost), telas e componentes
```

## Build e releases

- Cada push em `main` roda [`.github/workflows/build.yml`](.github/workflows/build.yml): testes unitários + `assembleDebug` + artefato `HubPlay-debug-<sha>`.
- Tags `v*` (ou execução manual) rodam [`.github/workflows/release.yml`](.github/workflows/release.yml): testes + APK `HubPlay.apk` anexado à release do GitHub.
- Localmente (Android SDK 35 e JDK 17):

```bash
./gradlew testDebugUnitTest assembleDebug
```

## Testes unitários

- `EpisodeParserTest` — extração de temporada/episódio, `showName` e limpeza de título.
- `NaturalOrderTest` — ordenação natural (`2` antes de `10`, zeros à esquerda, caminhos).

## Privacidade

Nenhum dado sai do aparelho. A biblioteca é lida apenas das pastas autorizadas via SAF; a aba Oficiais acessa somente os sites escolhidos por você.

## Limitações conhecidas

- O APK é assinado em modo debug (instalação pessoal; não é publicação na Play Store).
- Widevine, DRM e codecs dependem do aparelho e do WebView instalado; quando um site bloqueia o WebView, o app abre em Custom Tabs.
- O comportamento de provedores SAF e codecs específicos só pode ser validado no aparelho.
