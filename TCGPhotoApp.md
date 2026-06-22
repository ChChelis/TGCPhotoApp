## Christmas Land:
Quero um aplicativo de Android que use as ferramentas de reconhecimento de texto do aparelho + uma IA local ou uma base de dados tão gigante que consiga reconhecer qualquer carta de Magic: The Gathering (doravante chamado de Magic ou MTG) por uma foto, registrar Nome, Edição, Idioma e Quantidade, no caso de repetidas fotos ou 1 foto que contenha várias. Esse registro vai como conteúdo de um log de registro, com um número serial de 6 dígitos hexadecimais, um nome, um .md, .txt e .csv com o conteúdo do scan e da caixa de texto que é disponibilizada para preencher, junto com os outros campos.
Esse aplicativo também vai ter uma seção onde pode ser colado uma informação em um campo que gera um QRCode, que pode-se salvar e ele fica ali nessa seção até que se cole outro código. Esse aplicativo deve ter a capacidade de, ao toque de um botão, exportar e oferecer compartilhamento pelas ferramentas de compartilhamento do dispositivo, um .zip com o conteúdo do log que eu já citei.
## MVP1
Sabendo que o aplicativo no fim precisa fazer tudo isso, deixe preparado e já escolha a arquitetura necessária mas que também seja a que vai gerar um aplicativo menor, entre as opções, mas desenvolva apenas um aplicativo base que tire uma foto, usando o aplicativo de câmera do telefone (para evitar compressão, como a foto do Whatsapp faz) e reconheça o nome da carta. As habilidades de exportação de um arquivo de saída em .md, com apenas o nome, é desejável. As habilidades de compartilhamento também.
### Teste 1
- O aplicativo reconhece os textos de mais de uma carta, mas só registra 1 nome na caixa de texto, então tem que melhorar essa habilidade;
- Além da primeira habilidade, também vamos tentar agora colocar, junto do nome: a quantidade da carta, o número na edição, que é um texto normalmente precedido de uma letra como R0270, no rodapé da carta. Se reconhecer 2 ou mais vezes o mesmo nome na foto, aglutinar a quantidade como "2 NOME DA CARTA". Separar as entradas com ;
- O aplicativo não reconheceu bem uma foto tirada com o telefone deitado, deu pra entender que ele reconheceu os textos lendo a tela na mesma direção que lê quando a foto está em orientação retrato (da esquerda para a direita) mas preciso que ele entenda a orientação da foto e leia corretamente.
- O cabeçalho do aplicativo está sem distância de segurança ou reconhecimento de barra de notificações, ai as informações ficam misturadas lá em cima. Considere isso;
### Teste 1.1
- Não foi corrigido o que foi falado sobre o cabeçalho do aplicativo;
- Não foi corrigido o que foi falado sobre a quantidade de cartas e o formato de resposta;
- O que foi feito sobre incluir mais de um nome na caixa de texto foi feito de uma forma incorreta, pois colocou apenas todos os nomes encontrados na foto, sem distinguir o nome da carta e a quantidade e o número na edição somente;
- Não foi corrigido o que foi falado sobre a orientação da foto;
Tudo que for escrito em cada seção dessa que for lida deve ser entendido como uma lista de ajustes e informação importante, nada pode ser ignorado, o comando completo é tudo dentro da seção cabeceada pela linha que foi enviada.
### Teste 1.1.1
- Foi corrigido o problema do cabeçalho;
- Sobre as outras coisas, parece que o aplicativo ainda não reconhece bem a foto em orientação paisagem, dá pra ver no log do OCR que ele está escrevendo textos seguidos, como repetir o nome da carta, e os nomes nas caixas de texto. Dessa forma, nenhum texto está seguindo o formato seguido de numeração de cartas.
Entendendo que ainda não solucionamos o problema, sugira formas de testar e melhorar, implemente logs e o que for necessário para diagnóstico e correção.
### Teste 1.1.2
- O reconhecimento continua ruim, e consistentemente escolhe uma rotação ruim agora nesse teste.
Vamos tentar uma abordagem diferente: desfaça tudo isso sobre rotações, remova do app todos os logs de OCR, basicamente volte para a versão compilada depois do Teste 1.1. Depois, procure pela internet uma database com todos os nomes de cartas, código de edição e número de edição, e crie uma base de dados local para armazenar esses dados dentro do app. A ideia é que, quando a foto for tirada, o app possa consultar essa base de dados para encontrar os nomes de cartas reconhecidos e, ao saber que somente o texto isolado do nome da carta (mesmo que ele se repita na carta) é o nome mesmo, vai saber escrever a entrada esperada: QUANTIDADE NOME CÓDIGO.
### Teste 1.1.3
- Já estou identificando que está demorando um tempo pro aplicativo ficar usável, já na tela de uso, porque está carregando a base de dados, antes mesmo da foto ser tirada. Solucione isso com um loading no começo do aplicativo, que ai não gera a frustração no usuário em tentar fazer algo ou ver tudo pronto mas carregando, e ainda assim confira se não fizemos nada errado e se esse carregamento não pode ser mais rápido;
- O app deve usar a base de dados somente para identificar o nome da carta e entender que pode ignorar o resto dos textos. No entanto, como estamos usando uma base cheia de informações de usuário também, devemos limpar a base em cards.tsv para ter somente o nome das cartas, para já ficar mais leve, mas também usar o OCR ler todos os textos na foto e a inteligencia do app para identificar o número de coleção da carta por conta própria, que é sempre um código no rodapé precedido (às vezes) de uma letra, então pode ser algo como 001/370, R 0270, algo assim. O código da edição, por sua vez, é sempre um código de 3 caracteres alfanuméricos como DSK, MH3, DFT.
- Mesmo assim, o app ainda lê e considera de forma incorreta os textos quando a foto é tirada em orientação paisagem. Isso precisa ser solucionado de qualquer forma, e entenda que a forma de rotações não funcionou, mas simplesmente não é aceitável que eu não consiga ler uma foto que foi tirada em paisagem, uma sugestão, se for melhorar, é criar botões para escolher a orientação em que a câmera vai abrir, se isso for o necessário para entender o input, mas deveria ser universal e automático se possível;
- Quando precisar descobrir nomes oficiais de cartas e códigos de edição de Magic: The Gathering, use esta ordem:

1. Consulte Scryfall para dados oficiais de cartas:
   - Nome oficial em inglês
   - Nome impresso/localizado, se existir
   - Set code
   - Nome da edição
   - Collector number
   - Raridade
   - Cores
   - Tipo da carta
   - Tratamentos/impressões alternativas

Use a API:
https://api.scryfall.com/cards/search?q=e%3ASETCODE&unique=prints&order=set

Exemplo:
https://api.scryfall.com/cards/search?q=e%3Amsh&unique=prints&order=set

Para uma carta específica:
https://api.scryfall.com/cards/search?q=!%22CARDNAME%22+include%3Aextras&unique=prints

2. Use LigaMagic para códigos de edição usados em CSV/importação no Brasil.
   Scryfall pode dizer que a carta é do set `fin`, mas a LigaMagic pode separar variantes como:
   - Borderless
   - Extended Art
   - Showcase
   - Promo
   - Surge Foil
   - Scene Card
   - Logo Card
   - Foil Etched

Essas variantes podem ter siglas próprias na LigaMagic, como `bpfin`, `fbmh3`, `blfdn`, `scmsh`, etc.

3. Se a LigaMagic bloquear acesso direto, procure por:
   - páginas indexadas da própria LigaMagic
   - lojas que usam códigos da LigaMagic
   - bases `sets.json` indexadas com campos como `acronym`, `name`, `nameen`, `namept`

4. Nunca assuma que o set code da Wizards/Scryfall é sempre o mesmo código usado pela LigaMagic.
   Exemplo:
   - Scryfall: `fin`
   - LigaMagic variante: `bpfin` para `FINAL FANTASY (Borderless Pose)`

Regra curta: Scryfall identifica a carta. LigaMagic identifica a edição/importação brasileira.
### Teste 1.1.4
O app agora reconhece bem o nome das cartas, mas está com dificuldade sobre o número e a sigla de edição. Quero manter o que funciona e dar uma limpada na experiência. Daqui para frente o app somente lê a foto, que é o input, extrai os textos, passa pela verificação de nomes na base de dados e entrega os nomes no formato "QUANTIDADE NOME; QUANTIDADE NOME; ...". Remova todas as outras funções e botões exceto isso e o loading antes, que é necessário.
Adicione interface agora para que o usuário escolha uma das edições de Magic (pegue uma lista atualizada, a mais recente é Marvel Super Heroes, e certifique-se de pegar variações como Marvel Super Heroes Logo Cards ou Scene Cards, siga o formato da [LigaMagic](https://www.ligamagic.com.br/?view=cards/edicoes) e imagem em anexo) ou "Modo Livre".
Quando a foto for tirada, o app vai listar todas elas com campo para editar o nome, quantidade, qualidade, extras (como foil) e também mudar a edição. Se foi escolhido a opção de edição de Magic, todas as entradas já estarão com a edição selecionada e, caso contrário, o campo estará vazio para escolha. O campo quantidade pode ser um campo numérico livre, lembre-se de oferecer somente o teclado numérico. O campo de qualidade é uma lista com os valores NM, SP, MP, HP e D, nessa ordem, de cima pra baixo. Por enquanto deixe somente "Foil" como opção em extras. E o campo de edição também é uma lista com o nome da edição e o setcode em seguida, que você vai encontrar em sua pesquisa. 
Faça uma pesquisa antes e incremente o arquivo card_names.txt com as edições em que a carta está presente, para que, quando o app reconhecer a carta, no menu de seleção dela já apareça a lista de edições em que ela de fato aparece.
### Teste 1.1.4.1
Economize espaço vertical, colocando os campos em linha (nome, quantidade, qualidade, extras, edição) e abrindo as listas em popup, quando elas existirem.
Além disso, o filtro adicional de "essa carta existe em quais edições" parece estar funcionando parcialmente, pois quando reconheci a carta "Willowrush Verge" e cliquei em edições para escolher, as edições Aethedrift e Aetherdrift Promos apareceram primeiro na lista, o que é um avanço, mas o resto da lista apareceu junto, o que é desnecessário. Além disso, essa carta aparece em DFT, BLDFT e FPDFT, então mesmo essa verificação que jogou as edições para o topo da lista está incompleta.
Também vai ser necessário implementar alguma forma de dizer que somente algumas entradas do reconhecimento teriam extras ou seriam de edições diferentes, por exemplo, no teste com 3 cartas, eu coloquei 2 iguais, mas elas poderiam ser 1 foil e 1 normal, ou 1 DFT e 1 BLDFT. Precisamos de uma forma de sinalizar isso.
Por fim, fiz um teste e rotacionei o telefone antes de tirar a foto em modo paisagem, fazendo o aplicativo entender que o telefone estava deitado então a foto estaria deitada. Isso porque até aqui estava testando com o telefone em modo retrato e tirando uma foto, embora paisagem, sem nunca mudar a orientação real do telefone. E as fotos são tiradas acima e em paralelo com a superficie de uma mesa, logo o telefone nunca identificaria tal rotação. Mesmo assim, o app deveria ser capaz de entender que a carta, ainda que a foto esteja em modo retrato, está deitada na foto. Implemente alguma sugestão sua de solução para isso. Eu tenho uma ideia que é perguntar ao usuário, após confirmar a foto, se ela está deitada ou em modo retrato e ai oferecer um botão para rotacionar a foto, mas isso é um passo de experiência de usuário que, embora assertivo, é um clique extra e parece meio amador.
### Teste 1.1.4.2
As linhas de configuração dos achados nas fotos podem ser reconfiguradas da seguinte forma:
NOME
LISTA DE EDIÇÕES//QUANTIDADE//QUALIDADE//EXTRA//BOTÃO (O "BOTÃO" é um botão com "..." só que com os pontos na vertical que requer ser segurado por uma quantidade de tempo que diferencie bem de um toque simples, que abre uma janela temporária, que o usuário pode soltar do botão e escolher, e se fecha quando tocado fora, para escolher "adicionar quantidade" ou "remover quantidade")
E separe as entradas por uma linha separadora.

Além disso, acima do botão de tirar foto, abaixo da lista de edições, deve haver uma lista para escolher a qualidade geral e o extra geral.
### Teste 1.1.4.3
Depois de selecionada uma edição na lista, substituir o texto que fica na visualização pela sigla da edição, que tem no máximo 6 caracteres (ou se tiver mais pode ficar com ... como agora). O campo de número pode ser apenas de dois dígitos, então pode ser menor do que está, para abrir espaço para o campo de qualidade, que agora não mostra nenhuma visualização.
### Conclusão MVP
Agora é possível tirar a foto e reconhecer e cadastrar as informações baseado nas leituras. Próximo passo seria incluir novamente os botões para exportar e compartilhar. Depois talvez alimentar com um formato de CSV da liga e incluir isso como opção para salvamento. Depois talvez precise descobrir quantas fotos cabem e reconhece antes de parar de fazê-lo.

---
## Alpha 1
Como eu posso fazer para configurar o aplicativo para áreas ou ignorar certas partes da carta? Porque o título da carta, embora mude de lugar as vezes um pouco, está quase sempre grosseiramente no mesmo lugar, por enquanto é o que estamos usando para checar a base de dados. Meu problema com os testes é que os outros textos da carta, as vezes, estão gerando uma confusão pois existem, inteira ou parcialmente, em nomes de carta na vida do Magic. Preciso conseguir focar o reconhecimento para evitar de ver esses pequenos textos que não são o nome.
