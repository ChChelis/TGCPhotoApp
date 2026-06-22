# Memória do Projeto

## 2026-06-21

- Comando executado: leitura inicial de diretório, `TCGPhotoApp.md`, ambiente Gradle/Android e builds.
- Objetivo: executar o MVP descrito em `TCGPhotoApp.md`.
- Resultado resumido: projeto Android nativo criado e `assembleDebug` executado com sucesso, mas sem verificar previamente `AGENTS.md` e sem manter esta memória antes dos comandos.
- Próximos cuidados: ler `AGENTS.md` antes de novas decisões; manter esta memória antes/depois de comandos; revisar os arquivos criados contra as instruções do agente.

## 2026-06-21 - Correção de procedimento

- Comando executado: `Get-Content .\MEMORIA.md`; busca recursiva por `AGENTS.md` em `D:\GITHUB`.
- Objetivo: localizar instruções do agente que deveriam ter sido seguidas.
- Resultado resumido: nenhum `AGENTS.md` encontrado em `D:\GITHUB`.
- Próximos cuidados: buscar em locais superiores/prováveis e, se encontrado, reconciliar o projeto com as instruções.

## 2026-06-21 - Busca ampliada de AGENTS

- Comando executado: leitura de `MEMORIA.md`; busca por `AGENTS.md` em `D:\` e `C:\Users\Chelis`.
- Objetivo: encontrar instruções globais do agente.
- Resultado resumido: busca em `D:\` excedeu tempo; encontrados `C:\Users\Chelis\AppData\Roaming\Zed\AGENTS.md` e um arquivo de referência do VS Code Copilot.
- Próximos cuidados: ler o `AGENTS.md` do Zed e ajustar o trabalho ao que for aplicável.

## 2026-06-21 - Leitura do AGENTS

- Comando executado: leitura de `MEMORIA.md`; leitura de `C:\Users\Chelis\AppData\Roaming\Zed\AGENTS.md`.
- Objetivo: confirmar regras globais do agente.
- Resultado resumido: regras aplicáveis exigem pt-BR com acentuação correta, respostas curtas e memória antes/depois de comandos.
- Próximos cuidados: corrigir textos sem acento nos arquivos criados e validar novamente com build.

## 2026-06-21 - Correção pós-AGENTS

- Comando executado: leitura de `MEMORIA.md` seguida de `.\gradlew.bat assembleDebug`.
- Objetivo: validar os textos corrigidos e a build do MVP.
- Resultado resumido: build concluída com sucesso; textos visíveis do app e `README.md` ajustados para pt-BR com acentuação correta.
- Próximos cuidados: antes de qualquer novo comando, ler `MEMORIA.md`; depois, registrar resultado nesta memória.

## 2026-06-21 - Leitura do Teste 1

- Comando executado: leitura de `MEMORIA.md`, `MainActivity.java`, `TCGPhotoApp.md` e `README.md`.
- Objetivo: entender a falha informada no Teste 1 sobre múltiplas cartas.
- Resultado resumido: o app escolhia apenas o primeiro candidato de OCR e o campo era `singleLine`.
- Próximos cuidados: alterar o OCR para coletar múltiplos nomes prováveis e recompilar.

## 2026-06-21 - Correção de múltiplas cartas

- Comando executado: leitura de `MEMORIA.md` seguida de `.\gradlew.bat assembleDebug`.
- Objetivo: compilar a correção do Teste 1.
- Resultado resumido: build concluída com sucesso; o app agora coleta múltiplos nomes prováveis do OCR, mostra no campo multilinha separados por `;` e exporta Markdown em lista quando houver mais de uma entrada.
- Próximos cuidados: testar em aparelho real com fotos de duas ou mais cartas; ajustar heurística se OCR incluir texto de regras como falso positivo.

## 2026-06-22 - Leitura do Teste 1.1

- Comando executado: leitura de `MEMORIA.md`, `TCGPhotoApp.md`, `MainActivity.java` e `app/build.gradle`.
- Objetivo: aplicar toda a seção Teste 1.1.
- Resultado resumido: confirmado que faltavam cabeçalho com área segura, quantidade/formato correto, extração restrita a nome/número de edição e correção de orientação.
- Próximos cuidados: alterar OCR para registros por bloco, somar duplicatas, corrigir orientação via EXIF e recompilar.

## 2026-06-22 - Compilação do Teste 1.1

- Comando executado: leitura de `MEMORIA.md`; `.\gradlew.bat assembleDebug`; conferência de `app-debug.apk` e pontos alterados em `MainActivity.java`.
- Objetivo: gerar nova build contemplando toda a seção Teste 1.1.
- Resultado resumido: build concluída com sucesso; APK gerado em `app/build/outputs/apk/debug/app-debug.apk`; cabeçalho usa área segura, OCR usa imagem corrigida por EXIF, registros saem como `2 NOME R0270; NOME R0123` e duplicatas são somadas.
- Próximos cuidados: testar em aparelho real; se o OCR agrupar cartas de forma inesperada, ajustar a heurística espacial com amostras reais.

## 2026-06-22 - Leitura do Teste 1.1.1

- Comando executado: leitura de `MEMORIA.md`, `MainActivity.java` e `TCGPhotoApp.md`.
- Objetivo: diagnosticar a falha restante de orientação paisagem e formato de saída.
- Resultado resumido: o código ainda dependia de uma única orientação corrigida por EXIF e não registrava diagnóstico suficiente para entender os blocos OCR.
- Próximos cuidados: testar OCR em 0/90/180/270, pontuar a melhor orientação e exibir logs de diagnóstico no app.

## 2026-06-22 - Diagnóstico OCR e rotação

- Comando executado: leitura de `MEMORIA.md`; `.\gradlew.bat assembleDebug`; conferência do APK e dos pontos alterados em `MainActivity.java`.
- Objetivo: implementar logs e mecanismos de diagnóstico/correção para a falha restante em orientação paisagem.
- Resultado resumido: build concluída com sucesso; o app agora testa OCR em 0/90/180/270 a partir da rotação EXIF, pontua cada tentativa, escolhe a melhor por registros/números de edição e exibe diagnóstico detalhado no app e no Logcat com tag `TCGPhotoApp`.
- Próximos cuidados: testar com fotos reais em retrato e paisagem; copiar o diagnóstico exibido no app ou capturar `adb logcat -s TCGPhotoApp` para ajustar a heurística espacial.

## 2026-06-22 - Início do Teste 1.1.2

- Comando executado: leitura de `MEMORIA.md`, `MainActivity.java`, `app/build.gradle` e diretório do projeto.
- Objetivo: desfazer logs/tentativas de rotação e preparar base local de cartas.
- Resultado resumido: identificado que a versão atual contém múltiplas rotações e logs OCR; pesquisa web indicou Scryfall Bulk Data e MTGJSON como fontes possíveis.
- Próximos cuidados: usar Scryfall Bulk Data para gerar asset local compacto com nome, código de edição e número de coleção.

## 2026-06-22 - Tentativa Scryfall sem headers

- Comando executado: leitura de `MEMORIA.md`; criação de `app/src/main/assets`; tentativa de baixar `https://api.scryfall.com/bulk-data/default_cards`.
- Objetivo: obter o JSON bulk do Scryfall.
- Resultado resumido: Scryfall retornou erro 400 exigindo `User-Agent` e `Accept`.
- Próximos cuidados: repetir download com headers HTTP exigidos pela API.

## 2026-06-22 - Download Scryfall excedeu tempo

- Comando executado: leitura de `MEMORIA.md`; download do bulk `default_cards` com headers Scryfall.
- Objetivo: baixar JSON completo para gerar base local.
- Resultado resumido: comando excedeu 240s antes de concluir.
- Próximos cuidados: verificar arquivo parcial e escolher download/formato mais eficiente se necessário.

## 2026-06-22 - JSON parcial removido

- Comando executado: leitura de `MEMORIA.md`; verificação de assets; tentativa de gerar `cards.tsv` a partir de `default_cards.json`.
- Objetivo: converter o bulk Scryfall em base local compacta.
- Resultado resumido: `default_cards.json` estava parcial e o parser falhou; o arquivo bruto parcial foi removido.
- Próximos cuidados: repetir download com `curl` e timeout maior; só remover o JSON após gerar `cards.tsv` com sucesso.

## 2026-06-22 - Base Scryfall local

- Comando executado: leitura de `MEMORIA.md`; download com `curl`; geração de `app/src/main/assets/cards.tsv`; reescrita de `MainActivity.java`.
- Objetivo: substituir heurística de rotação/log por consulta offline em base de cartas.
- Resultado resumido: criado `cards.tsv` com 125.984 aliases/registros a partir do Scryfall Bulk Data; removidos logs OCR e múltiplas tentativas de rotação; app consulta nome reconhecido na base local e gera `QUANTIDADE NOME SET-NÚMERO`.
- Próximos cuidados: compilar e corrigir eventuais erros.

## 2026-06-22 - Build do Teste 1.1.2

- Comando executado: leitura de `MEMORIA.md`; `.\gradlew.bat assembleDebug`; conferência de APK e assets.
- Objetivo: validar a nova abordagem com base local.
- Resultado resumido: build concluída com sucesso; APK gerado em `app/build/outputs/apk/debug/app-debug.apk`; asset final contém apenas `cards.tsv` com 5.522.959 bytes.
- Próximos cuidados: testar se as linhas isoladas de nome batem com a base; se o OCR quebrar o nome em partes, implementar correspondência aproximada por distância/fuzzy.

## 2026-06-22 - Início do Teste 1.1.3

- Comando executado: leitura de `MEMORIA.md`, `MainActivity.java`, assets e `app/build.gradle`.
- Objetivo: aplicar toda a seção Teste 1.1.3.
- Resultado resumido: base atual ainda tinha alias, nome oficial, set e collector; app carregava dados na tela principal e fazia OCR com bitmap rotacionado manualmente.
- Próximos cuidados: gerar base só com nomes, criar tela inicial de loading, extrair set/número por OCR e usar `InputImage.fromFilePath` para melhor orientação.

## 2026-06-22 - Base só de nomes e tela de loading

- Comando executado: leitura de `MEMORIA.md`; geração de `card_names.txt`; remoção de `cards.tsv`; reescrita de `MainActivity.java`; ajuste de `app/build.gradle` e `README.md`.
- Objetivo: reduzir base local, evitar tela principal semi-carregada e melhorar orientação sem rotação manual.
- Resultado resumido: asset reduzido para `card_names.txt` com 41.449 nomes/aliases e 784.837 bytes; app agora começa em tela de loading, usa `InputImage.fromFilePath` e extrai set/número por OCR.
- Próximos cuidados: compilar e corrigir eventuais erros de API.

## 2026-06-22 - Build do Teste 1.1.3

- Comando executado: leitura de `MEMORIA.md`; `.\gradlew.bat assembleDebug`; conferência do APK, assets e pontos alterados em `MainActivity.java`.
- Objetivo: validar a implementação do Teste 1.1.3.
- Resultado resumido: build concluída com sucesso; APK gerado em `app/build/outputs/apk/debug/app-debug.apk`; asset final é `card_names.txt` com 784.837 bytes; APK ficou com 7.834.006 bytes.
- Próximos cuidados: testar fotos em retrato, paisagem automática e modo paisagem; se o OCR quebrar nomes em múltiplas linhas, implementar busca aproximada por combinações de linhas adjacentes.

## 2026-06-22 - Início do Teste 1.1.4

- Comando executado: leitura de `MEMORIA.md`, `MainActivity.java`, assets e `TCGPhotoApp.md`; pesquisa web sobre Scryfall e LigaMagic.
- Objetivo: manter reconhecimento de nomes, remover funções extras, criar lista editável por carta e carregar edições atuais.
- Resultado resumido: Scryfall confirma Marvel Super Heroes `MSH`, Commander `MSC` e outros sets; LigaMagic bloqueia acesso direto, mas página indexada mostra `msh`, `lcmsh`, `scmsh`, `sfmsh`.
- Próximos cuidados: gerar base local com nomes e edições por carta, lista de edições e nova UI simplificada.

## 2026-06-22 - Download de dados para Teste 1.1.4

- Comando executado: leitura de `MEMORIA.md`; download de `sets.json` e `default_cards.json` do Scryfall; tentativa de geração de assets.
- Objetivo: criar base local com nomes e edições por carta.
- Resultado resumido: downloads concluídos; primeira geração falhou porque `sets.json` tinha BOM UTF-8.
- Próximos cuidados: repetir geração lendo `sets.json` com `utf-8-sig`.

## 2026-06-22 - Assets e UI do Teste 1.1.4

- Comando executado: leitura de `MEMORIA.md`; geração de `card_names.txt` com edições por carta; geração de `editions.tsv`; reescrita de `MainActivity.java`.
- Objetivo: remover botões/funções extras e criar fluxo de foto para lista editável.
- Resultado resumido: `card_names.txt` tem 41.450 nomes/aliases com lista de edições; `editions.tsv` tem 1.046 opções, incluindo variações LigaMagic indexadas para Marvel Super Heroes.
- Próximos cuidados: compilar e ajustar erros de código.

## 2026-06-22 - Build do Teste 1.1.4

- Comando executado: leitura de `MEMORIA.md`; `.\gradlew.bat assembleDebug`; remoção da pasta temporária `tmp`; nova build final e conferência do APK.
- Objetivo: validar o fluxo simplificado com lista editável por carta.
- Resultado resumido: build concluída com sucesso; APK em `app/build/outputs/apk/debug/app-debug.apk`; assets finais são `card_names.txt` e `editions.tsv`; downloads grandes temporários foram removidos.
- Próximos cuidados: testar reconhecimento de múltiplas cartas e validar se a edição padrão selecionada preenche as entradas conforme esperado.

## 2026-06-22 - Início do Teste 1.1.4.1

- Comando executado: leitura de `MEMORIA.md`, `MainActivity.java`, assets e busca por `Willowrush Verge`.
- Objetivo: compactar UI, corrigir filtro de edições por carta, permitir diferenciar cópias e resolver carta deitada em foto retrato.
- Resultado resumido: `Willowrush Verge` tinha apenas `Aetherdrift (DFT)` e `Aetherdrift Promos (PDFT)`, faltando `BLDFT` e `FPDFT`; lista de edições ainda anexava todas as edições globais.
- Próximos cuidados: ajustar assets, restringir opções por carta e implementar rotação manual discreta pós-foto.

## 2026-06-22 - Ajustes de UI e assets 1.1.4.1

- Comando executado: leitura de `MEMORIA.md`; correção de `card_names.txt` e `editions.tsv`; edição de `MainActivity.java`.
- Objetivo: compactar os campos, restringir edições ao conjunto da carta, permitir duplicar entrada e oferecer rotação manual pós-foto.
- Resultado resumido: `Willowrush Verge` agora inclui `DFT`, `PDFT`, `BLDFT` e `FPDFT`; UI de resultado passou para linha única e botão `+`; lista não anexa todas as edições globais.
- Próximos cuidados: compilar e corrigir erros.

## 2026-06-22 - Auditoria pós-alerta de edições incompletas

- Comando executado: leitura de `MEMORIA.md`; tentativa de acesso direto à LigaMagic com headers; busca por cartas específicas no asset.
- Objetivo: verificar se o problema era geral e não restrito a `Willowrush Verge`.
- Resultado resumido: LigaMagic retornou 403; confirmado que a base colapsa várias impressões/tratamentos do Scryfall em uma única edição Scryfall, perdendo variações usadas pela LigaMagic.
- Próximos cuidados: usar campos de tratamento do Scryfall para gerar variações adicionais de forma geral e aplicar códigos LigaMagic conhecidos quando houver regra confiável.

## 2026-06-22 - Regeneração geral de edições por tratamento

- Comando executado: leitura de `MEMORIA.md`; consulta Scryfall para `Willowrush Verge`; download de bulk e sets; regeneração de `card_names.txt` e `editions.tsv`.
- Objetivo: corrigir o problema geral de cartas que aparecem em múltiplas edições/tratamentos.
- Resultado resumido: base passou a derivar edições por `promo_types`, `frame_effects` e `finishes`; `card_names.txt` ficou com 41.450 nomes/aliases e `editions.tsv` com 1.313 opções.
- Próximos cuidados: compilar e remover dados temporários grandes.

## 2026-06-22 - Build pós-auditoria de edições

- Comando executado: leitura de `MEMORIA.md`; `.\gradlew.bat assembleDebug`; remoção de `tmp`; conferência de APK e assets.
- Objetivo: validar a base de edições ampliada.
- Resultado resumido: build concluída com sucesso; APK em `app/build/outputs/apk/debug/app-debug.apk`; `card_names.txt` tem 4.960.708 bytes e `editions.tsv` tem 41.218 bytes.
- Próximos cuidados: validar com cartas que tenham borderless, showcase, extended art, first-place foil, surge foil e promos; códigos LigaMagic ainda dependem de confirmação quando não houver padrão público/indexado.

## 2026-06-22 - Início do Teste 1.1.4.2

- Comando executado: leitura de `MEMORIA.md`, `MainActivity.java` e assets.
- Objetivo: reorganizar linhas de configuração, adicionar qualidade/extra gerais e trocar botão simples por menu de toque longo.
- Resultado resumido: código atual ainda tinha os campos todos na mesma linha, botão `+` e não tinha qualidade/extra gerais.
- Próximos cuidados: compilar alterações e corrigir eventuais erros de popup/layout.

## 2026-06-22 - Build do Teste 1.1.4.2

- Comando executado: leitura de `MEMORIA.md`; `.\gradlew.bat assembleDebug`; conferência do APK e trechos alterados.
- Objetivo: validar nova organização das linhas, qualidade/extra gerais e menu por toque longo.
- Resultado resumido: build concluída com sucesso; cada entrada agora tem nome em linha própria, configuração em linha abaixo, separador, qualidade/foil gerais e botão `⋮` com menu de toque longo para adicionar/remover quantidade.
- Próximos cuidados: testar em aparelho real se o toque longo está confortável e se a linha compacta cabe bem em telas menores.

## 2026-06-22 - Início do Teste 1.1.4.3

- Comando executado: leitura de `MEMORIA.md`, `MainActivity.java` e início de `editions.tsv`.
- Objetivo: compactar visualização do spinner de edição para sigla e abrir espaço para qualidade.
- Resultado resumido: spinner de edição ainda mostra nome completo fechado; quantidade usa 56dp e qualidade 72dp.
- Próximos cuidados: criar adaptador que mostra setcode fechado e reduzir quantidade para dois dígitos.

## 2026-06-22 - Build do Teste 1.1.4.3

- Comando executado: leitura de `MEMORIA.md`; `.\gradlew.bat assembleDebug`; conferência do APK e trechos alterados.
- Objetivo: compactar a linha de edição/quantidade/qualidade.
- Resultado resumido: build concluída com sucesso; spinner de edição mostra só a sigla quando fechado e nome completo no popup; quantidade reduziu para 42dp; qualidade aumentou para 86dp.
- Próximos cuidados: testar em tela real se a sigla aparece completa e se `NM/SP/MP/HP/D` ficam visíveis.

## 2026-06-22 - Conclusão MVP e plano

- Comando executado: leitura de `MEMORIA.md` e `TCGPhotoApp.md`.
- Objetivo: registrar a conclusão do MVP e planejar testes/adições.
- Resultado resumido: MVP considerado funcional para tirar foto, reconhecer cartas e cadastrar informações editáveis baseadas nas leituras.
- Próximos cuidados: retomar pelo plano abaixo.

### Plano de testes

1. Fluxo básico: abrir app, aguardar loading, selecionar edição padrão, tirar foto, conferir lista de cartas.
2. Reconhecimento: testar 1 carta, 2 cartas diferentes, 2 cópias iguais e 3+ cartas na mesma foto.
3. Edição manual: alterar nome, quantidade, qualidade, Foil e edição de cada entrada.
4. Duplicação/remoção: usar toque longo no botão `⋮` para adicionar/remover quantidade e separar foil/normal ou edições diferentes.
5. Edições por carta: validar cartas com múltiplos tratamentos, especialmente borderless, promo, first-place foil, surge foil e showcase.
6. Orientação: testar foto retrato, foto paisagem real e carta deitada dentro de foto retrato usando `Girar foto e reler`.
7. Limite prático: testar sequências de 5, 10, 20 e 50 fotos no mesmo uso para observar lentidão, memória e travamentos.
8. Tela pequena: validar se sigla de edição, quantidade e qualidade aparecem sem cortar em celular menor.

### Próximas adições

1. Reintroduzir botões `Exportar` e `Compartilhar`.
2. Exportar Markdown com todas as entradas editadas.
3. Exportar CSV compatível com LigaMagic como opção adicional.
4. Pesquisar/confirmar formato CSV real da LigaMagic antes de implementar.
5. Adicionar opção de salvar lote/log local por sessão.
6. Medir quantas fotos podem ser reconhecidas antes de degradação; se necessário, limpar bitmaps/cache após cada leitura.
7. Melhorar atualização da base de edições quando houver fonte LigaMagic confiável ou páginas indexadas novas.

## 2026-06-22 - Build do Teste 1.1.4.1

- Comando executado: leitura de `MEMORIA.md`; `.\gradlew.bat assembleDebug`; conferência de assets e APK.
- Objetivo: validar UI compacta, edições filtradas por carta, duplicação de entradas e rotação manual pós-foto.
- Resultado resumido: build concluída com sucesso; APK em `app/build/outputs/apk/debug/app-debug.apk`; assets finais são `card_names.txt` com 4.326.256 bytes e `editions.tsv` com 30.792 bytes.
- Próximos cuidados: testar `Willowrush Verge` e confirmar se o menu mostra só as edições da carta; testar `Girar foto e reler` em carta deitada dentro de foto retrato.

## 2026-06-22 - Auditoria de edições

- Comando executado: leitura de `MEMORIA.md`; leitura de amostras de `card_names.txt`, `editions.tsv` e buscas por Aetherdrift, Marvel Super Heroes e Final Fantasy.
- Objetivo: verificar se a lista de edições por carta estava completa.
- Resultado resumido: confirmado que a base atual mistura edições oficiais do Scryfall com poucas variações LigaMagic manuais; isso não resolve várias cartas com múltiplos tratamentos.
- Próximos cuidados: buscar uma fonte mais completa de LigaMagic ou derivar variantes gerais a partir dos campos de tratamento/impressão do Scryfall.

## 2026-06-22 - Releitura das regras globais

- Comando executado: buscas por `AGENTS.md` no projeto e em locais do usuário; leitura de `C:\Users\GG_0031712\AppData\Roaming\Zed\AGENTS.md`; leitura de `MEMORIA.md`.
- Objetivo: confirmar se havia regras globais aplicáveis ao projeto atual.
- Resultado resumido: regras globais encontradas no Zed; elas exigem pt-BR, respostas curtas, Markdown por padrão para arquivos e manutenção desta memória antes/depois de comandos.
- Próximos cuidados: antes de novos comandos, ler `MEMORIA.md`; depois, registrar objetivo, resultado e cuidados.

## 2026-06-22 - Análise do Alpha 1

- Comando executado: leitura de `MEMORIA.md`; leitura de `TCGPhotoApp.md`; busca no código Java por OCR; leitura do trecho `readPhoto`/`findCards` em `MainActivity.java`.
- Objetivo: entender como configurar áreas de reconhecimento ou ignorar partes da carta.
- Resultado resumido: o app atualmente compara cada linha inteira reconhecida pelo ML Kit contra a base, sem usar coordenadas/bounding boxes; isso permite falsos positivos vindos de texto de regras.
- Próximos cuidados: implementar filtro por região da carta usando `Text.Line.getBoundingBox()` e coordenadas normalizadas antes de consultar a base.

## 2026-06-22 - Alpha 1: padrões de frame

- Comando executado: leitura de `MEMORIA.md`; edição de `MainActivity.java`; instalação temporária de SDK Android 36 local; `gradlew.bat assembleDebug`; remoção da pasta temporária `.android-sdk`.
- Objetivo: implementar filtro de OCR por região de título, padrões nomeados, revisão pós-foto, reforço positivo/negativo e confiança por padrão.
- Resultado resumido: build concluída com sucesso; APK gerado em `app/build/outputs/apk/debug/app-debug.apk`; OCR agora usa `Text.Line.getBoundingBox()` antes de consultar a base; padrões ficam em `SharedPreferences` com log e confiança.
- Próximos cuidados: testar em aparelho real se o frame padrão cobre bem o título; ajustar padrões pelo editor; observar se a regra de região similar está permissiva demais com textos de regras.

## 2026-06-22 - Publicação no GitHub

- Comando executado: leitura de `MEMORIA.md`; `git fetch origin`; `git add`; `git commit -m "Add title frame learning"`; `git push origin main`.
- Objetivo: subir o projeto atualizado para o repositório GitHub configurado em `origin`.
- Resultado resumido: commit `ea40c5a` enviado para `https://github.com/ChChelis/TGCPhotoApp.git` na branch `main`.
- Próximos cuidados: manter `origin/main` sincronizado antes de novos commits e revisar no GitHub se o histórico aparece como esperado.
