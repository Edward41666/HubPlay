# HubPlay

App Android nativo (Kotlin + Jetpack Compose + Material 3) para assistir e ler sua biblioteca local de filmes, séries, anime, mangá/manhwa e acessar sites oficiais em atalhos.

- **Sem API, sem servidor, sem login, sem chave.** Tudo roda no aparelho.
- **minSdk 26** (Android 8.0) · **compileSdk 35** · **JDK 17**
- Interface em português, tema escuro.

## Recursos

### Biblioteca local (SAF)
- Escolha pastas pelo seletor do sistema (`OpenDocumentTree`); a permissão é persistida e sobrevive a reinícios.
- Categorias automáticas por nome de pasta: **Filmes**, **Séries**, **Anime**, **Mangá/Manhwa**.
- Parser de episódios: `S01E02`, `s1e2`, `1x02`, `Temporada 2 Ep 05`, `T02 Ep 03`, `Ep 02`, `Ep. 12`, `E03`.
- Ordenação natural (`2` antes de `10`).
- Trata pasta removida, permissão revogada (aviso + re-adicionar/remover) e arquivo corrompido.
- Capas geradas a partir dos quadros dos vídeos e da primeira página das pastas de imagens.
- Gestão de pastas na própria Biblioteca (reescanear ou remover), favoritos por item/série, busca e filtro por categoria.

### Player (Media3 / ExoPlayer 1.5.1)
- MP4, MKV, WEBM e demais formatos suportados pelo aparelho.
- Troca de faixa de áudio (dublado/original) e legendas embutidas.
- Legendas externas `.srt`, `.ass`, `.ssa`, `.vtt` na mesma pasta do vídeo.
- Velocidade (0,5x a 2x), gestos (toque = controles, duplo toque = play/pause, arrastar horizontal = avançar/voltar, vertical esquerdo = brilho, vertical direito = volume).
- Picture-in-Picture, próximo episódio, overlay de fim com replay/próximo, retomada de onde parou.
- Mensagem clara em português quando o codec não é suportado ou o arquivo está corrompido.

### Leitor
- **CBZ / ZIP** de imagens, **PDF** (`PdfRenderer`) e **pastas de imagens**.
- Modo página com direção RTL (mangá) ou LTR, modo webtoon vertical, zoom.
- Progresso salvo por página, carregamento preguiçoso com cache LRU por bytes, slider de páginas e arraste/zoom por pinça.

### Aba Oficiais
- Atalhos padrão: Pluto TV, Crunchyroll, MANGA Plus, WEBTOON, Muse Asia e Ani-One (YouTube).
- Adicionar/remover atalhos próprios.
- Domínios oficiais abrem no WebView com tela cheia e mídia protegida (Widevine); links externos e bloqueios (401/403/451) caem em Custom Tabs.

### Início
- "Continuar assistindo/lendo", favoritos, busca e acesso rápido à biblioteca.

## Estrutura

```
app/src/main/java/com/anon/hubplay/
├── HubPlayApp.kt            Application (Room, prefs, repositório)
├── data/                    Entidades, DAOs, banco, prefs, atalhos padrão
├── library/                 Parser de episódios, ordem natural, scanner SAF, repositório
├── player/PlayerActivity.kt Player Media3 + controles Compose
├── reader/                  PageSource (ZIP/PDF/pasta) + ReaderActivity
├── officials/WebViewActivity.kt
└── ui/                      MainActivity, HubApp (NavHost), telas e componentes
```

## Build

O APK debug é compilado pelo GitHub Actions a cada push em `main`:

`.github/workflows/build.yml` → `./gradlew testDebugUnitTest assembleDebug` → artefato `app-debug.apk`.

Localmente (com Android SDK 35 e JDK 17):

```bash
./gradlew testDebugUnitTest assembleDebug
```

## Testes unitários

- `EpisodeParserTest` — extração de temporada/episódio e limpeza de título.
- `NaturalOrderTest` — ordenação natural (`2` antes de `10`).
