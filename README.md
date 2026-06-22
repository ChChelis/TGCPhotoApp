# TCG Photo App

MVP Android nativo para fotografar uma carta, reconhecer texto no aparelho e exportar o nome detectado em Markdown.

## Arquitetura escolhida

- Android nativo em Java, sem framework híbrido, para manter o aplicativo menor e reduzir camadas.
- Captura via `MediaStore.ACTION_IMAGE_CAPTURE`, abrindo o app de camera do telefone e salvando a imagem original em arquivo do app.
- OCR com ML Kit Text Recognition via Google Play Services (`play-services-mlkit-text-recognition`), que aumenta pouco o APK e baixa o modelo no dispositivo quando necessário.
- Base local `card_names.txt` gerada a partir do Scryfall Bulk Data `default_cards`, mantendo nomes, aliases e edições em que cada carta aparece.
- Lista local `editions.tsv` com edições oficiais do Scryfall e variações LigaMagic encontradas em páginas indexadas.
- UI programática simples em uma `Activity`, suficiente para o MVP e fácil de migrar para telas separadas quando entrarem log, QR Code, CSV/TXT/ZIP e base de cartas.
- Compartilhamento e acesso a arquivos por `FileProvider`, preparado para anexar Markdown agora e ZIP no futuro.

## MVP implementado

- Botao para tirar foto usando o app de camera do telefone.
- Leitura OCR da foto capturada.
- Consulta offline na base local para validar nomes reconhecidos pelo OCR.
- Lista editável por carta com nome, quantidade, qualidade, extra Foil e edição.
- Saída operacional simplificada para `QUANTIDADE NOME`, separando múltiplas entradas com `;`.
- Resultados compactos em linha; o botão `+` duplica uma entrada para separar cópias com edição, qualidade ou Foil diferentes.
- Após a foto, `Girar foto e reler` permite corrigir cartas que estão deitadas dentro de uma foto em retrato.
- Exportacao de um arquivo `.md` com o nome da carta.
- Compartilhamento do `.md` pelo seletor nativo do Android.

## Build

```powershell
$env:JAVA_HOME='C:\Program Files\Android\Android Studio\jbr'
.\gradlew.bat assembleDebug
```

O APK debug fica em `app/build/outputs/apk/debug/app-debug.apk`.
