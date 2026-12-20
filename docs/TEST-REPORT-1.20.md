# Relatório de testes, v1.20.0

## Feito aqui (sem o jogo)

| Teste | Resultado |
|---|---|
| Compilação de checagem de todo o código (197 arquivos) | Nenhum erro do código do 1227. Os erros que sobram são de classes do Minecraft/Forge, ausentes fora do Gradle |
| APIs do Minecraft/Forge usadas pelo código novo | Conferidas nos fontes MCP 1.8.9 e Forge 1.8.9 (resource packs, TESR e `renderTileEntityFast`, `GuiContainer`, inventário, raycast, partículas, texturas) |
| `LyricsTest`, 15 testes | 15 passaram |
| `SettingTest` + `PureLogicTest`, 12 testes da versão anterior | 12 passaram |
| `ProfilesTest` | Só roda no GitHub (precisa das classes do jogo) |

O que os 15 testes de `LyricsTest` cobrem:
- LRC com `[mm:ss.xx]` e `[mm:ss.xxx]`, `[mm:ss:xx]`, marcas repetidas e `[offset]` positivo e
  negativo;
- Enhanced LRC por palavra;
- UTF-8 com e sem BOM e Windows-1252, com acentos portugueses;
- letra sem tempo (não sincronizada) e linha atual em qualquer instante, inclusive voltando no
  tempo;
- palavras estimadas sempre dentro da linha e escrita/leitura de volta do `.lrc`;
- limpeza de títulos ("(Ao Vivo)", "- Remastered 2011", "feat.", "Official Video");
- correspondência: aceita a mesma música; recusa outro artista, títulos parecidos de músicas
  diferentes e duração muito diferente;
- registros do LRCLIB com campos nulos e escolha do melhor resultado;
- FFT achando um tom de 1 kHz na banda certa, e o buffer de PCM.

O FFT e o parser foram testados com dados sintéticos; o LRCLIB real não foi chamado nos testes.

## Para testar no jogo (CI compila e roda os testes; o resto é com você)

### Música e letras
1. **Música local com `.lrc` do lado** (OGG e WAV): as linhas devem entrar na hora certa.
   Pause, retome, use "Test from here" e o próximo/anterior: a linha deve acompanhar na hora.
2. **Música local sem `.lrc`, com nome "Artista - Título":** deve aparecer "Looking for lyrics…"
   e depois as letras do LRCLIB, ou "No lyrics".
   - Arquivo com nome incompleto: deve dar "No lyrics" ou abrir a lista para escolher, nunca uma
     música errada.
   - Música instrumental: deve dar "Instrumental", sem texto.
3. **Desconecte a internet:** deve aparecer uma mensagem de erro; ao voltar, "Search again" deve
   funcionar.
4. **Spotify no Windows:**
   - Settings › Audio › "Windows media link" deve mostrar "running";
   - as letras devem seguir a música;
   - ao avançar dentro do Spotify, a linha deve mudar em até ~0,5 s.
5. **YouTube no Chrome:** o mesmo teste do Spotify. Se o título vier como "Artista - Música
   (Official Video)", deve achar mesmo assim.
6. **Sem a ponte** (desligue a opção): deve aparecer o aviso "shares no timeline" e o relógio
   manual deve funcionar.
7. **Editor:** marque linhas com Espaço, salve, troque de música e volte: o `.lrc` salvo deve
   ser usado.
8. **Sincronia por música:** -0.25 s / +0.25 s devem ficar guardados para aquela música.

### Render
9. **Os quatro modos:** World Floating, Player Follow, World Anchor e Screen Overlay. Teste:
   - andando, pulando e caindo;
   - em primeira e terceira pessoa;
   - perto de paredes (o texto não deve atravessar);
   - com Motion Blur ligado e desligado.
10. **Presets e animações:** os 8 presets e as 8 animações. Confira a legibilidade com céu claro
    e escuro.
11. **Now Playing:** capas Square, Circle e Vinyl. Com o chat aberto, clique nos botões e use a
    rodinha.
12. **Visualizer:** os 8 estilos com o player do 1227. Com Stereo Mix ligado no Windows, teste
    com o Spotify.
13. **Cinematic Mode:** normal e Photo mode.

### Módulos novos
14. **Waypoints:** tecla B, beam, lista (renomear, cor, ícone, apagar, export/import) e
    separação por servidor e por dimensão.
15. **Inventory Counter, Armor e Alerts:** força a vida baixa, a armadura quase quebrando e o
    inventário cheio.
16. **Smart Armor:** abra um baú com armaduras melhores e piores que as suas.
17. **Resource packs:** importar um zip, ordenar, aplicar, e um pack de outra versão (deve
    aparecer o aviso de formato).
18. **Server Profiles:** salve um perfil, vincule ao servidor, saia e entre de novo.

### Performance
19. **Os 4 presets e a comparação A/B:** os resultados devem trazer avg, 1%, 0.1% (com mais de
    1000 frames), ms, memória, entidades e partículas.
20. **"Skip chests and signs hidden behind blocks"** num lobby cheio de baús: nada pode sumir na
    sua frente.
21. **"Skip mobs hidden behind blocks":** jogadores nunca devem sumir.

## v1.20.2

Feito aqui: compilação de checagem de todo o código (201 arquivos), com a análise de fluxo do
javac. Nenhum erro do código do 1227; sobram só os de classes do Minecraft/Forge, ausentes fora do
Gradle. A busca por opções usadas antes de serem criadas não achou nenhum caso. `LyricsTest` (15)
e `SettingTest` + `PureLogicTest` (12) passaram. Nada disto foi testado dentro do jogo.

Para testar no jogo:
22. **Player FX:** troque o "Style" entre Classic, Beam, Portal, Smoke, Pixels e Rift. Com um
    config antigo em que o Arrival Effects estava ligado, o Player FX deve abrir ligado e no
    mesmo estilo.
23. **Aim Helper "Glow point":** bata num jogador. O ponto de luz deve ficar no corpo dele, no
    lugar escolhido em "Point" (mais perto da mira, peito ou cabeça), e se mover suave. A câmera
    nunca deve se mexer sozinha.
24. **Inspeção dos modelos 3D:** aperte a tecla de inspeção e troque de slot. Só a arma deve
    girar, e os braços não podem aparecer de lado.
25. **Item Glow:** com Glow, Outline e Glow + Outline, numa espada normal e numa encantada. O
    contorno deve ter a mesma espessura em volta da lâmina, sem aparecer uma segunda espada
    embaixo. Teste também em 1080p e numa janela pequena.
26. **Player Glow:**
    - em Target, Everyone e Self (3rd person), o contorno deve ficar só na borda;
    - o meio do corpo não pode ficar branco;
    - o contorno deve sumir atrás de paredes;
    - durante o flash vermelho de dano, o contorno deve manter a cor.
27. **Body:** Glass, Ghost, Hologram, Shadow, Tint e Rainbow. Confira:
    - o nome em cima da cabeça continua aparecendo;
    - armadura, item na mão e capa aparecem com o mesmo material;
    - em terceira pessoa, o seu personagem também muda (com "Self").
28. **No Hurt Cam:** tome dano de queda e de um jogador.
    - Com 0%, a câmera e a mão não devem inclinar.
    - Com 50%, devem inclinar menos que o normal.
    - Em terceira pessoa, o seu personagem ainda pisca vermelho (se "Keep red flash" estiver
      ligado).
    - O Hit Color e o Target HUD continuam funcionando.

## v1.21.0

Feito aqui:
- **Compilação de checagem** de todo o código (222 arquivos), com a análise de fluxo do javac.
  Nenhum erro do código do 1227. Sobram só os de classes do Minecraft/Forge, ausentes fora do
  Gradle.
- **APIs novas de rede, pacotes, entidades e opções:** conferidas nos fontes do MCP 1.8.9 e do
  Forge 1.8.9.
- **Testes:**
  - `PvpPerfTest`, 8 testes novos: percentis, 1% low, jitter RFC 3550, janelas de tempo, regras de
    classificação dos hits, taxa de feedback, e o status ping contra um servidor local de teste que
    fala o protocolo 1.8;
  - `LyricsTest` (15) e `SettingTest` + `PureLogicTest` (12) passaram de novo.
- **Busca por opções usadas antes de serem criadas:** nenhum caso.

**Não feito aqui:** nenhum benchmark dentro do jogo, porque não dá para rodar o Minecraft neste
ambiente. Por isso não há números de antes e depois.

### Para testar no jogo

Registre sempre: configuração, cenário, duração, FPS, frame time, 1% low, memória e latência.

29. **Mesmo lugar, mesma direção, A/B de 2 x 20 s.** Rode em quatro cenários: mundo vazio, muitos
    blocos, muitas entidades, muitas partículas e cosméticos.
    - Compare cada preset PvP contra a sua configuração.
    - O resultado deve dizer "scene changed" se você se mexer.
30. **FPS limitado e ilimitado, VSync ligado e desligado** (Low Latency Mode). Depois "Measure
    stable frame time" e compare o 1% low com e sem o limite medido.
31. **Background FPS:** troque de janela durante a partida e volte. O jogo deve responder no
    primeiro frame.
32. **Servidor PvP com poucos e com muitos jogadores:**
    - Combat tab: tentativas e níveis;
    - um amigo batendo no mesmo alvo deve gerar "Weak";
    - bater durante a imunidade deve gerar "Unknown".
33. **Latency Monitor:**
    - ping baixo e alto (servidor distante);
    - variação (um download rodando);
    - queda de conexão (desligue o Wi-Fi por alguns segundos): deve aparecer uma "stall" e,
      depois, uma desconexão.
34. **Troca rápida de alvos, combos, W-tap e blockhit:** confira a Timeline e o W-Tap Trainer.
35. **Input Monitor:** o "wait for tick" deve ficar em média perto de 25 ms em qualquer FPS.
36. **Competitive Mode:** abra o Preview, desmarque um módulo, ligue, reinicie o jogo e desligue.
    Tudo deve voltar como era.
37. **PC fraco (CPU e GPU):** o Low-End PvP e a Dynamic Quality. O Overview deve mostrar a
    qualidade cosmética baixando nas lutas.

## v1.22.0

Feito aqui:
- **Compilação de checagem** de todo o código (232 arquivos), com análise de fluxo: nenhum erro do
  1227. As APIs novas do Minecraft, do Forge e do LWJGL foram conferidas nos fontes do MCP e do
  Forge.
- **`LinkTest`, 3 testes novos:** ida e volta do protocolo pelo relay, todas as mensagens, entradas
  inválidas descartadas. Os 35 testes anteriores continuam passando.
- **Plugin 1227 Relay:**
  - compilado contra stubs mínimos da API do Bukkit (a API real não está disponível aqui; o CI
    compila contra a spigot-api 1.8.8);
  - testado de ponta a ponta com servidor e jogadores falsos: WELCOME, repasse só no mesmo mundo,
    UUID do remetente, corpo intacto, emote, mensagens inválidas descartadas, limite de mensagens e
    estado entregue a quem entra depois.
- **Causa do inventário deslocado:** confirmada no código do Minecraft (`InventoryEffectRenderer`).

**Não testado no jogo:** nada desta versão foi rodado dentro do Minecraft.

### Para testar no jogo
38. **Centered Inventory:** tome uma poção (ou `/effect`).
    - O inventário deve ficar no centro, com os efeitos ao lado.
    - Teste também em janela pequena (deve virar ícones) e no criativo: abas, busca e botões de
      página.
    - Desligue o módulo: deve voltar ao comportamento vanilla.
39. **Crosshair Editor:**
    - cada controle deve mudar a prévia na hora;
    - compare a prévia em 1x com a mira de verdade, que deve ser idêntica;
    - teste os fundos, os presets e o "Restore default".
40. **Display:**
    - mude o tamanho da janela, aceite e reverta;
    - deixe o tempo de 12 s acabar: deve voltar sozinho;
    - entre em tela cheia num modo diferente da área de trabalho;
    - use o F11.
    - HUDs e menus devem se ajustar e o GUI Scale não deve mudar.
41. **World Lyrics:**
    - os 8 movimentos com uma música com Enhanced LRC e com uma de LRC comum;
    - perto de paredes e dentro de casa, nenhuma palavra deve aparecer dentro de bloco;
    - meça o FPS com 160 palavras.
42. **1227 Link:**
    - dois clientes 1227 num servidor Spigot 1.8.8 com o plugin: emotes, danças, halo, aura hat e
      asas com as cores de cada um, e o selo;
    - um sai e volta: o outro deve voltar a ver;
    - num servidor sem o plugin, "Connection status" deve dizer que não há relay.

## v1.22.1

Feito aqui:
- **Compilação de checagem** de todo o código (236 arquivos), com análise de fluxo: nenhum erro do
  1227.
- **Testes Java:**
  - `WsClientTest` (2, novos): handshake WebSocket, frames binários com máscara, ping/pong, close, e o
    id da sala;
  - `LinkTest` (3);
  - os anteriores continuam passando.
- **Relay online:**
  - 3 testes em Node com runtime simulado: repasse, estado para quem entra depois, LEAVE, mensagens
    inválidas, limite de 8/s, reconexão;
  - ida e volta de bytes entre Java e JavaScript conferida.
- **TLS:** as 9 raízes empacotadas carregam no Java 8.
- **Crash do World Lyrics:** causa encontrada no código (a palavra reaproveitava o próprio espaço como
  primeira letra), corrigida.

**Não testado:** nada desta versão foi rodado dentro do Minecraft, e o relay não foi publicado numa
conta Cloudflare.

### Para testar
43. **World Lyrics** com "Scatter into letters", em todos os movimentos, por alguns minutos: não pode
    crashar.
44. **Item Glow com o Weapon Models ligado:**
    - Glow, Outline e Glow + Outline;
    - o brilho deve contornar a espada 3D, inclusive durante a inspeção e o draw;
    - sem modelo 3D, deve continuar como antes.
45. **Relay online:**
    - publique o relay e coloque o endereço em dois clientes;
    - entrem no mesmo servidor (qualquer um, sem plugin);
    - emotes, cosméticos e selo devem aparecer;
    - "Connection status" deve dizer "Linked via online relay";
    - derrube a internet de um deles: ele deve reconectar sozinho.

## v1.23.0

- **Importação:**
  - os 11 modelos de teste (9 `.bbmodel`, 1 glTF, 1 FBX) são lidos pelos leitores Java;
  - cada um foi desenhado num rasterizador de software, em três ângulos, para conferir geometria,
    UV, rotação dos cubos, rotação de UV e a textura do FBX;
  - a ponta e a empunhadura automáticas foram conferidas nessas imagens. O Karambit precisa de
    "Swap tip and handle" (já no pack de exemplo);
  - as duas animações da Iron Sword ("preview" e "swing") foram amostradas quadro a quadro.
- **Testes Java:** `WeaponImportTest` (9, novos):
  - faces, UV e normais dos cubos do Blockbench;
  - rotação de elemento;
  - interpolação linear, step e Catmull-Rom;
  - sinais e pivô das animações do Blockbench;
  - Molang;
  - glTF embutido;
  - encaixe na mão (eixo, ponta, empunhadura, invertido);
  - espaços de animação;
  - nomes.

**Não testado:** nada desta versão foi rodado dentro do Minecraft. A parte de OpenGL, a camada de
terceira pessoa e o editor só foram conferidos por leitura e pela checagem de compilação.

### Para testar
46. Sem copiar nada: os 11 modelos do jar devem aparecer no Weapon editor em "3D models (textured)".
    - A pasta `config/1227/weapons-included` deve ser criada.
    - Um modelo seu em `config/1227/weapons` deve aparecer em "Your models" depois de Reload.
47. Escolha cada um em primeira pessoa:
    - a textura deve estar certa;
    - a mão deve ficar no cabo;
    - a Dreaded Blade deve ter textura animada;
    - golpe, inspeção (V) e sacar devem funcionar;
    - com a Iron Sword, o Idle deve balançar e o Inspect tocar a animação "swing" do arquivo.
48. Ajuste no editor:
    - tamanho, posição, ângulos, empunhadura e trocar ponta/cabo devem mudar na hora;
    - feche e abra o jogo: o ajuste continua (arquivo `.1227.json` ao lado do modelo).
49. **Terceira pessoa:** F5 e o boneco do inventário mostram o modelo. Com "Also on other players'
    swords", as espadas dos outros também.
50. **Item Glow** (Glow, Outline) com um modelo importado: o brilho segue a silhueta, sem caixas
    nas partes transparentes.
51. **Per sword type:** um modelo para a espada de diamante e outro para a de ferro; trocar de
    espada deve trocar o modelo.

## v1.24.0

- **Testes Java:** `WeaponMotionTest` (4, novos):
  - o mesmo roteiro (andar, girar a câmera, pular, cair, dois golpes) dá a mesma pose final a 30,
    144 e 240 FPS;
  - cada um dos 10 golpes mexe a arma e volta exatamente ao repouso;
  - o combo segue a ordem normal, horizontal, vertical e recomeça;
  - atacar caindo dá o golpe crítico;
  - o bloqueio suave chega na pose de bloqueio do Minecraft, e o instantâneo já começa nela.

**Não testado:** nada desta versão foi rodado dentro do Minecraft. A ligação com o renderizador da
mão foi conferida por leitura e pela checagem de compilação.

### Para testar
52. Cada Swing style com uma espada customizada: os movimentos devem ser diferentes entre si e
    voltar à mão sem salto.
    - Clicando rápido (10+ CPS), a espada não deve tremer.
53. Combo swings ligado: três golpes seguidos devem sair normal, horizontal, vertical.
54. Pule e ataque caindo: deve sair o golpe por cima.
    - Ao cair de 3 ou mais blocos, a arma deve dar um tranco e voltar.
55. Gire a câmera rápido: a arma fica um pouco para trás e volta. Com Hand sway em 0, não deve mexer.
56. Bloqueie com espada customizada: a pose deve entrar suave (Smooth) ou na hora (Instant).
    - Com o blockhit das 1.7 Animations ligado, clicar bloqueando deve mostrar o golpe.
57. Inspecione (V) e ataque no meio: a inspeção deve voltar suave para a mão.
58. Presets: cada botão deve mudar os ajustes e mostrar o aviso.
    - Repita o teste 52 com o FPS limitado a 30 e depois a 240: a velocidade deve ser a mesma.

## v1.25.0

- **Testes Java:** os 13 de armas e movimento passam. Um teste novo confere que o ângulo do corte
  acompanha o golpe.
- **Checagem de compilação:** sem erros no código novo (efeitos, formas animadas, cópias de corpo,
  mão).
- **Voxels da Pixel Disintegration:** o mapeamento da skin foi conferido à mão, face por face, num
  voxel de cada canto da cabeça.

**Não testado:** nada desta versão foi rodado dentro do Minecraft. Os efeitos novos foram
conferidos por leitura.

### Para testar
59. Item Glow com a espada normal (Weapon Models desligado):
    - o brilho deve contornar a espada, sem uma segunda espada de luz embaixo;
    - testar também com OptiFine, se você usa.
60. Hit Effect › Style, cada estilo novo com "Preview":
    - Directional e Crescent Slash, com Weapon Models ligado: um golpe horizontal deve dar corte
      horizontal; um vertical (combo) ou crítico, corte de cima para baixo; golpes alternados
      trocam o lado do corte.
61. Kill Effect › Style, cada estilo novo com "Preview" e numa luta de verdade:
    - o corpo copiado deve ter a skin do jogador;
    - o original não deve aparecer junto;
    - nada deve atravessar paredes.
62. Pixel Disintegration com "Small pieces" e "Large pieces":
    - os voxels devem ter as cores certas da skin (rosto na frente, costas atrás);
    - devem soltar de cima para baixo.
63. **Desempenho:** com Performance HUD aberto, matar alguém com Pixel Disintegration e com Black
    Hole. Não deve haver travada grande.

## v1.26.0

- **Brilho:** a causa do brilho deslocado foi confirmada no código do Forge 1.8.9.
  - `IPerspectiveAwareModel.MapWrapper.handlePerspective` usa
    `TRSRTransformation.blockCornerToCenter`, diferente de `ItemCameraTransforms.applyTransform`.
- **Rotação:** a conta da rotação de repouso foi conferida no papel:
  T·Rx·Ry·Rz·S·(S⁻¹·Rz⁻¹·Ry⁻¹·Rx⁻¹·A·Rx·Ry·Rz·S) = T·A·Rx·Ry·Rz·S.
  - A animação A acontece no quadro normal da mão, e a rotação fica só no modelo.
- **Testes Java:** os 13 de armas e movimento continuam passando. A checagem de compilação não
  acusou erros no código novo.

**Não testado:** nada desta versão foi rodado dentro do Minecraft.

### Para testar
64. **Item Glow com a espada normal** (Weapon Models desligado), parado, andando e golpeando:
    - o brilho deve ficar só em volta da espada;
    - com Outline também;
    - com Weapon Effects › blade glow, a aura deve ficar em cima da lâmina.
65. **Espada 3D, defendendo:**
    - com Smooth e com Instant, nenhum braço deve aparecer voando;
    - ao soltar, as mãos voltam.
66. **Rotação:** mude Rotation X, Y e Z (por exemplo 90°) e depois:
    - saque (troque de slot): a animação deve ser a mesma de antes, só com o modelo girado;
    - inspecione com cada estilo;
    - golpeie.
67. **Target Aura e Player Aura:** cada um dos 15 estilos novos.
    - Atrás de uma parede, a aura não deve aparecer.

## v1.27.0

- `InstallerTest` (4, novos): nomes de artefato, instalação normal, arquivo errado recusado, falha
  devolvendo a versão antiga. Todos passam.
- Os 13 testes de armas e movimento continuam passando.

**Não testado:** nada rodado dentro do Minecraft; o `.bat` não foi executado (não há Windows aqui).

### Para testar
68. **Item Physics:** solte pedra, terra e uma espada com o módulo desligado e ligado.
    - O bloco deve ter o mesmo tamanho nos dois casos.
    - Conferir no chão, caindo, em pilha (2, 17, 33 e 49 itens) e na água.
69. **Instalador:** numa pasta de teste (não a sua `.minecraft` real) com `1227-1.27.0.jar` e
    `1227-relay-1.0.0.jar`:
    - o `.bat` deve abrir o cliente;
    - com dois clientes na pasta, deve listar e parar;
    - `java -jar 1227-1.27.0.jar --install <pasta>` com uma versão antiga em `mods`: a antiga vai
      para `mods/1227-old` e a nova fica em `mods`.
70. Preencher `docs/MODULE-MATRIX.md` conforme for testando.
71. **Item Glow na espada normal (1.27.2):** testar os estilos Glow, Outline, Glow + Outline, Aura e Aura + Outline; com o Weapon Models desligado (ou em uma espada sem modelo 3D),
    ligar o Item Glow com Glow e Outline:
    - o brilho deve ficar colado na espada, do mesmo tamanho, parado, andando, batendo e defendendo;
    - não deve existir uma segunda espada maior embaixo;
    - conferir também com espada encantada, arco puxando, vara de pesca e um bloco na mão;
    - com o Weapon Effects ligado, a aura da lâmina e os raios devem ficar sobre a lâmina.
    - com a mão em "Compatibility" (Client), o brilho não deve aparecer em lugar nenhum (nem ao lado da espada);
    - conferir no escuro (à noite, caverna): o brilho deve ter a mesma força que de dia.
72. **Personagem do menu (1.27.3):** abrir o menu principal com a sua skin:
    - o boneco deve aparecer inteiro e certo (cabeça, rosto, corpo, braços, pernas), andando e depois parado;
    - mover o mouse por toda a tela: a cabeça vira no máximo uns 50° e nunca mostra o lado de dentro;
    - repetir com uma skin slim (Alex) e conferir os braços finos;
    - repetir depois de entrar num mundo e voltar ao menu (efeitos com recorte, como Player Glow "Hologram");
    - abrir Cosmetics e conferir o mesmo boneco no preview;
    - se puder, testar uma skin antiga 64x32 num resource pack (steve.png).
73. **HUD Editor (1.27.3):** aplicar cada layout pronto (Minimal PvP, Competitive, Streaming, Cinematic, Clean)
    em duas resoluções diferentes; arrastar, redimensionar e usar Undo / Ctrl+Z; apertar P para o preview e P
    de novo para voltar.
74. **Competitive Mode (1.27.4):**
    - ligar o modo; com ele ligado, abrir "Preview changes / choose modules" e marcar/desmarcar módulos:
      cada um deve ligar/desligar na hora; desligar o modo deve devolver tudo como estava antes;
    - com o modo ligado, mudar "Effect quality to Medium" e "Minecraft particle limit to 1500": deve valer na hora;
    - fechar o jogo com o modo ligado, abrir de novo: o modo continua ligado com as mesmas escolhas; desligar restaura.
75. **Music Player (1.27.4):** tocar uma música da pasta de música, arrastar o volume na tela do player (M) e
    rolar o mouse no widget Now Playing com o chat aberto: o volume deve mudar em menos de meio segundo, sem
    estalos; com Spotify tocando, conferir o aviso abaixo do volume.
76. **HUD (1.27.4):** no editor, aplicar cada estilo de "Style (all)" e usar Undo; num elemento, mudar Corner
    radius e Border; salvar num slot, mudar o estilo, carregar o slot e conferir que o visual volta.
    Cinematic Mode: ligar o modo e alternar "Smooth camera".
    Reiniciar o jogo e conferir que módulos ligados mantêm as opções escolhidas (não os padrões).

## v1.28.0 – v1.28.2

Compilado aqui com Gradle 2.14.1 + Java 8; testes JUnit rodados aqui (todos passando). Os itens abaixo foram
vistos num cliente de desenvolvimento do Forge rodando numa tela virtual com renderização por software (não
no seu PC nem na sua placa de vídeo); por isso precisam de teste no seu jogo.

### Para testar
77. **Posições do HUD (1.28.0):** com Watermark, Info Bar e Module List ligados, mude a janela entre
    1920x1080, 1280x720 e uma janela pequena e troque o GUI Scale: o que está encostado numa borda deve
    continuar encostado e nada deve sair da tela. Abra o jogo com a config antiga: os elementos devem
    continuar onde estavam.
78. **Module List (1.28.0/1.28.1):** ligue e desligue efeitos: as linhas entram e saem deslizando, do maior
    para o menor; Zoom/Emotes/1227 Link só aparecem com "Include utilities".
79. **Watermark Split, Info Bar Segmented e fonte do HUD (1.28.0):** conferir de dia, à noite e numa caverna
    (o contorno sutil deve manter as placas visíveis); trocar Opções > Interface > HUD font.
80. **Menu de módulos (1.28.0):** grade de 2 colunas, ✓ nos ligados, estrela/engrenagem/tecla ao passar o
    mouse, clique direito abre as opções; Client > Module layout = List volta ao formato antigo.
81. **Telas em GUI Auto (1.28.0):** em 1920x1080 e 1280x720 com GUI Scale Auto, o menu principal deve mostrar
    todos os botões e os ícones de baixo sem sobrepor o rodapé.
82. **Motion Blur Directional (1.28.1):** gire rápido para os lados e para cima/baixo: o mundo borra na
    direção do giro, a mão/espada e o HUD ficam nítidos, parado fica nítido; testar Quality Performance e
    Ultra e conferir o FPS; testar Frame blend. Se a mão borrar junto, mande o `latest.log`.
83. **Editor de HUD (1.28.1):** só um dock embaixo; abrir Elements/Layouts/Style/?, ligar um elemento,
    Undo, Esc fecha o menu antes de fechar o editor; o dock some enquanto arrasta.
84. **Jump Effect e círculos (1.28.0):** em 3ª pessoa, o efeito de pulo deve nascer no chão; com Target Aura
    Magic Circle ou Rune Circle num alvo que pula, o círculo fica no chão.
85. **Display (1.28.2, bug reportado):**
    - Opções > General > Display > "Window size and fullscreen resolution": o "Now" deve mostrar o tamanho
      real da janela, inclusive depois de você arrastar a borda da janela;
    - escolha outro tamanho, deixe voltar sozinho (12 s) e depois aceite um: a imagem deve ocupar a janela
      inteira, sem cortes nem deslocamento, e o HUD nos cantos;
    - F11 com "Use the chosen fullscreen mode with F11" desligado (padrão agora): tela cheia normal e, ao sair,
      a janela volta ao tamanho que tinha;
    - se ligar a opção e escolher outro modo de tela cheia: F11 entra nele e sai voltando à janela.
86. **Pausa (1.28.2):** Esc no jogo: mesmos botões do Minecraft na mesma ordem; testar Open to LAN,
    Options, Mod Options, Save and Quit e "1227 Modules"; desligar Opções > Interface > "1227 pause menu"
    deve mostrar o menu original.
87. **Configurações só nas Opções (1.28.2):** o menu de módulos (Right Ctrl) não deve ter mais a categoria
    Settings nem achar "Display" na busca; Display, Interface, Menu Style, Client, Presets, Performance e
    Server Profiles continuam ajustáveis pelas Opções.

## v1.28.3

Compilado e testado automaticamente aqui (76 testes). Visto no cliente de desenvolvimento (tela virtual):
Options do Minecraft com "1227 Settings..." e "Window Size...", kill por mensagem de chat e kill normal, painel
de desempenho, tela de música. Falta no seu jogo e em servidor:

88. **Efeitos de morte em servidor (Mush, BedWars, SkyWars):** matar alguém na espada, com arco e jogando no void;
    o Kill Effect deve tocar onde o jogador estava. Conferir que **não** toca quando o alvo usa pérola ou poção de
    invisibilidade logo depois de apanhar. Se algum servidor não funcionar, mande a mensagem de kill que aparece
    no chat (print).
89. **Opções:** Options (menu principal, pausa) abre as telas do Minecraft; "1227 Settings..." abre as páginas
    do 1227 e o Done volta para as Opções; em Video Settings, "Window Size..." abre o Display.
90. **Céu:** com um céu claro (Lavender Dusk, Pastel Dream, Candy Clouds), olhar para cima: sem anéis/faixas.
    Testar Saturation, Horizon height, Horizon glow e Storm flashes.
91. **Max Framerate:** ajustar em Video Settings, dar Alt+Tab com a pausa aberta, voltar, abrir e fechar Options:
    o valor não deve mudar (nem depois de reiniciar o jogo).
92. **Aim Helper:** alvo parcialmente atrás de um bloco: o ponto de luz não aparece através do bloco.
93. **Telas:** `/1227 perf` e Esc voltam ao jogo (não ao chat); a tela de música (M) cabe inteira em 720p/1080p.

## v1.28.4

Compilado e testado automaticamente aqui (77 testes); visto no cliente de desenvolvimento: cor única (menu,
switches, Module List, HUD, editor) e o botão Edit HUD.

94. **Uma cor para todos os mods:** ligar "One color for every module" e escolher uma cor; conferir efeitos
    (Hit/Kill Effect, Target Aura, Trails, Wings, Halo), o menu e o HUD; vida/dano dos Damage Numbers e o
    ping continuam verde/vermelho; desligar devolve as cores de antes.
95. **Edit HUD no menu:** Right Ctrl > botão "Edit HUD" no topo abre o editor; Done volta ao jogo.

## v1.28.5

Compilado e testado automaticamente aqui; visto no cliente de desenvolvimento: Options (menu principal e no
mundo), destaque ao passar o mouse, Video Settings (lista, sliders, Window Size), e a hotbar normal depois de
abrir e fechar as Opções duas vezes.

96. **Visual das Opções:** abrir Options pelo menu principal e pela pausa; passar por Video Settings, Controls,
    Music & Sounds, Chat Settings, Skin Customization e Language: botões escuros, borda roxa ao passar o
    mouse, sliders funcionando. Ao sair, a hotbar e os botões do jogo voltam ao normal. Com um resource pack
    que muda a hotbar, ela continua a do pack. Desligar Interface > "1227 look for Minecraft's options" volta
    ao visual cinza.

## v1.28.6

Compilado e testado automaticamente aqui; visto no cliente de desenvolvimento: Esc abre a pausa do
Minecraft com "1227 Settings...", o botão abre as páginas do 1227 e o Esc volta para a pausa.

97. **Pausa:** Esc no singleplayer e num servidor: menu de pausa do Minecraft (Back to Game, Achievements,
    Statistics, Open to LAN, Options, Mod Options, Save and Quit / Disconnect) e "1227 Settings..." embaixo;
    o botão abre as páginas do 1227 e Done/Esc volta para a pausa. Options abre as opções do Minecraft.

## v1.28.7

Compilado e testado automaticamente aqui; medido no cliente de desenvolvimento com o benchmark do 1227
(tabela no README).

98. **Desempenho:** no mesmo lugar, rodar Performance > Benchmark 30 s com a versão anterior e com esta e
    comparar média e 1% low; jogar uma partida e conferir se as travadas diminuíram. Em PC fraco, testar
    Performance > Quality Low (vidro vira placa fosca).
99. **Visual:** a Dynamic Island e o HUD com fundo sólido; quem quiser vidro escolhe Liquid Glass/Glass no
    elemento (o desfoque é mais leve que antes em High).

