# 1227 — v1.28.7 (Minecraft 1.8.9 · Forge 11.15.1.2318 · Java 8)

Mod client-side, quase todo visual. Não desenha através de paredes e não muda alcance, timing de
ataque, hitbox ou pacotes do jogo. Três coisas vão além do visual e estão descritas em
`docs/PRIVACY.md`:
- **Toggle Sprint** (desligado por padrão) segura a tecla de correr por você, com as regras de sprint
  do próprio Minecraft;
- **1227 Link** (ligado por padrão) avisa o servidor que você usa o canal `1227|fx` e, se você
  configurar um relay, envia seus cosméticos e emotes para ele;
- **Latency Monitor**, **Floating Lyrics**, **Music** e **Discord Presence** (todos desligados por
  padrão) falam com serviços de fora quando você os liga.

## O que tem neste repositório
| Pasta | O que é |
|---|---|
| raiz (`build.gradle`, `src/`) | O mod Forge |
| `docs/` | `AUDIT.md` (auditoria), `PROGRESS.md` (progresso, testes e próximas etapas), `RELEASE.md` (como publicar) |

## Compilar
Envie esta pasta para um repositório no GitHub. Aba **Actions** > "Build mod jar" > baixe o artefato `1227-jar`.
O `.jar` vai em `.minecraft/mods` com Forge 1.8.9.

## Abrir o menu
- Tecla padrão: **Right Control** (configurável em Opções > Interface > Menu key; Esc/Backspace = nenhuma).
- **/1227** no chat sempre abre o menu, mesmo sem tecla. `/1227 hud` abre o editor de HUD;
  `/1227 export` copia a config para a área de transferência e `/1227 import` carrega de lá.
- As teclas ficam na configuração do 1227 (não em Controles), e o menu avisa quando outra tecla do Minecraft,
  de outro mod ou do próprio 1227 usa a mesma.
- Config: `config/1227.json` (uma `lumenvisuals.json` antiga é importada uma vez). Perfis: `config/1227/profiles`.
  Sons próprios: `config/1227/sounds`.

## Categorias
| Categoria | Módulos |
|---|---|
| ★ Favorites | Módulos marcados com a estrela no menu |
| Skies | Dynamic Skies (30 céus, transição suave) |
| Ambience | Ambience (12 estilos), Ambient Particles, World (fullbright, hora do dia, clima — só na sua tela), Item Physics |
| Auras | Target Aura (24 estilos), Player Aura (os mesmos 24), Player Glow |
| Cosmetics | Aura Hat, Halo (com China Hat), Wings, Energy Shell; materiais animados (Plasma, Aurora, Galaxy, Fire, Electric, Hologram e outros) |
| Movement | Trails (16), Jump Effects (20), Player FX (aparecer, sumir, teleporte) |
| Combat | Hit Effect (+ burst de crítico), Kill Effect, Shockwave, Damage Numbers, Victory & Defeat, Spacing Circle |
| Weapons | Weapon Effects (40, presos à lâmina em 1ª pessoa), Item Glow, Weapon Models (6 espadas 3D originais) |
| Camera | Motion Blur, View Bobbing, Static FOV, Zoom, Camera FX, Low Fire |
| Animations | 1.7 Animations |
| Gameplay | Toggle Sprint |
| Hit Sounds | Hit Sounds (+ 5 pacotes com som de hit, crítico e kill) |
| HUD | Dynamic Island, Hit Marker, Crosshair, Nametags, Chat, Watermark, Held Item, Info Bar (FPS/ping/CPS/velocidade), Keystrokes, Target HUD, Combo Counter, Armor, Potions, Coordinates, Movement Status, Module List |
| Opções (não ficam no menu de módulos desde a v1.28.2) | Display, Interface, Menu Style, Client, Presets, Performance, Server Profiles: abra pelo botão Options / Opções |

## Editor de HUD
Opções > HUD > **Edit layout** (ou `/1227 hud`). Arraste para mover (encaixa nas bordas, no centro e nos outros
elementos; segure Alt para soltar livre), puxe o canto ou role a roda do mouse para mudar o tamanho, botão direito
volta ao padrão, botão do meio trava. Embaixo fica um único dock: **Elements** (ligar/desligar elementos),
**Layouts** (prontos, 3 slots, copiar/colar, reset), **Style**, **Undo**, **?** (atalhos) e **Done**.
Posições são salvas como fração do espaço livre: um elemento encostado numa borda continua encostado em
qualquer resolução.

Todo módulo tem "Reset to defaults" no fim das opções; Opções > Advanced tem o reset geral.

## Arquitetura
```
core/    Module, Setting (Bool/Num/Mode/Col/Key/Action), ModuleManager, ConfigManager, InputManager,
         Notifier, CombatTracker, Command1227
client/  menu (menus), settings (tela de configurações, perfis), perf (performance, benchmark), ui (design system)
vfx/     ParticleSystem (pool + atlas), Lines, Arcs, ShockwaveSystem, AuraLibrary, SkyPreset, Sprite,
         SkyShader, MaterialShader (materiais dos cosméticos), CosmeticMesh
module/  um arquivo por módulo
ui/      ClickGui, Gfx, Icons, Glass
hud/     HudModule (base movível), elementos do HUD, HudEditorScreen, ClickCounter
render/  HandRenderer (mão em 1ª pessoa), HandFx (efeitos presos ao item), Silhouette, PhysicsItemRender
audio/   HitSoundEngine, SoundBank
```
A entrada (teclas) fica em `InputManager`, separada da interface. O código depende só do Forge 1.8.9;
nada depende de Lunar ou de outro launcher.

## Compatibilidade com launchers
- **Forge 1.8.9:** alvo do projeto.
- **Lunar Client 1.8.9:** não verificado. O Lunar não carrega mods Forge próprios em 1.8.9 de forma oficial
  (o carregamento de mods próprios deles é para Fabric 1.16.5+). Uma integração exigiria um adaptador separado.
- **Outros launchers:** funciona onde houver Forge 1.8.9 com pasta `mods`.

## Limitações conhecidas
- Não rodei dentro do Minecraft: o código foi conferido pelo compilador e contra a documentação da API do Forge 1.8.9.
- Weapon Effects: efeitos de partículas na espada; os modelos 3D das armas não mudam.
- 1.7 Animations: blockhit, comer/beber, arco, swing ao usar item e posição/escala do item.
  "Old rod" é uma aproximação. Old sneaking e old damage (armadura vermelha) não foram implementados.
  Com mapas na mão o desenho volta ao vanilla. Pode conflitar com OptiFine shaders, que também mexem na mão.
- Motion Blur: some com F1 (HUD oculto) e pode não funcionar com OptiFine "Fast Render".
- Victory & Defeat: a derrota é a sua morte. A vitória é detectada por palavras no chat ("victory", "you won",
  "vitória", "venceu"...), porque o Minecraft 1.8.9 não tem um sinal universal de "partida ganha".
- World: hora e clima mudam só no desenho. Com chuva no servidor e "Clear", o som de chuva ainda pode tocar.
- Zoom: usa o FOV do próprio Minecraft (limite de 10x). Low Fire e Camera FX são só visuais.
- Damage Numbers: usa a vida que o servidor envia; servidores que escondem a vida dos jogadores não mostram números.
- APIs não verificadas contra o código-fonte (sem acesso à rede aqui): `ItemCameraTransforms.applyTransform`,
  `RenderItem.renderItem(ItemStack, IBakedModel)`, `GL14.glBlendColor`, `FontRenderer.getColorCode`, os nomes SRG dos
  campos privados do `ItemRenderer` e `FOVUpdateEvent.newfov`. Se a build do GitHub falhar, o log aponta a linha.

## Mudanças na v1.1.1
- Weapon Effects: corrigida a faixa escura que aparecia na tela dependendo do ângulo (rastro/partículas que
  chegavam atrás da câmera viravam um polígono gigante; cor do OpenGL que ficava "presa" após os efeitos).
- Céus com aurora: as cortinas agora dão a volta completa no céu, sem emenda; as linhas de luz se espalham por todo o horizonte.
- Novo módulo Static FOV (Camera): o FOV não muda mais com sprint, Speed ou lentidão; dá para manter o zoom do arco e o FOV de voo.

## Mudanças na v1.2.0
- Dynamic Skies: camada de shader GLSL opcional (Nebula, Aurora Veil, Cosmic Ocean, Plasma Storm, Warp Stars, Sunset Clouds),
  com cores do céu ou personalizadas. Se a placa de vídeo não compilar o shader, a camada se desliga sozinha (aviso no log).
- Weapon Models: 6 espadas 3D feitas em código (Katana, Crystal Blade, Energy Saber, Rune Greatsword, Twin Fang, Obsidian Edge),
  com sombreamento e partes que brilham. Só em 1ª pessoa e só para você; em 3ª pessoa aparece a espada normal (o 1.8.9 não tem
  como trocar o modelo do item na mão do jogador sem mexer no código do jogo).
- Nametags: nome com fundo, vida, barra de vida e ping; segue as regras de time do servidor e não aparece através de paredes.
- Chat: mensagens entram deslizando e somem suavemente; ao abrir o chat volta o chat normal (links e rolagem funcionam).
- Watermark (5 estilos) e Held Item (cartão do item ao trocar, com encantamentos e durabilidade).
- Hit Sounds: pacotes Neon, Crystal, Arcade, Heavy e Soft, com 3 variações de hit, som de crítico e de kill; tom que sobe com o combo.
- Tudo foi feito do zero; nenhum código, textura, shader ou som de outro client foi usado.

## Mudanças na v1.2.1
- Menu e HUD: painéis arredondados, vidro (glass), botões, sliders, círculos e estrelas não apareciam porque o
  Minecraft mantém o descarte de faces (culling) ligado na interface e as formas eram desenhadas no sentido horário.
  Agora o culling é desligado ao desenhar as formas 2D.
- Faixa/bloco escuro na tela: partículas (trails, jump, auras, combate) que nasciam colado na câmera viravam um
  quadrado enorme cortado pelo plano da câmera. Agora toda partícula some suavemente quando a câmera chega perto dela,
  usando a posição real da câmera (também em 3ª pessoa).
- Mão em 1ª pessoa: a matriz de projeção é salva e restaurada por valor em vez de usar a pilha do OpenGL (que pode ter
  só 2 níveis e transbordar com OptiFine/shaders).
- Rodapé do menu: o indicador de FPS/efeitos foi para a parte de baixo da barra lateral (antes sobrepunha o texto).
- Movement Status: largura corrigida.

## Mudanças na v1.3.0
- Weapon Effects e Item Glow não substituem mais o desenho da mão do Minecraft: os efeitos são desenhados logo antes
  e o próprio jogo desenha a espada por cima. Só 1.7 Animations e Weapon Models ainda assumem o desenho da mão.
- Settings > Client > "First-person hand": "Compatibility" nunca substitui o desenho da mão (para launchers/mods que
  também mexem na mão). Nesse modo os efeitos continuam, mas as poses 1.7 e as espadas 3D ficam desligadas.
- Raios de verdade na lâmina (Weapon Effects > "Lightning arcs on blade": Auto/On/Off; Weapon Models > "Lightning arcs").
- Weapon Models: novo modelo Storm Blade, controles de espessura, comprimento e posição (X/Y/Z); espessura padrão maior.

## Mudanças na v1.4.0
- Motion Blur reescrito: em vez de copiar a tela e sobrepor a cópia (o que podia escurecer a imagem), um framebuffer
  separado guarda a média ponderada dos últimos quadros e ela é desenhada opaca por cima do mundo. O brilho fica
  sempre igual; também desliga neblina e a textura de luz do mundo enquanto desenha. Requer framebuffers (padrão no 1.8.9).
- Nova página Settings > Menu Style: Glass, Frosted, Solid, Transparent, Minimal e Neon, com tinta, opacidade,
  força do desfoque, borda, raio dos cantos, escurecimento do fundo e brilho no topo. Muda ao vivo, sem reabrir o menu.
  Opção para os painéis de vidro do HUD e da Dynamic Island seguirem o mesmo estilo.
- Glass refeito: o fundo é desfocado duas vezes (shader do Minecraft + cópia com 28 amostras), com camada leitosa,
  tinta translúcida, borda clara fina e luz descendo da borda de cima.
- Preview ao vivo dos efeitos: ao clicar em Preview, o menu sai da frente, um boneco só seu (cópia do seu personagem,
  existe apenas na sua tela) aparece à sua frente e o efeito toca nele — o Kill Effect faz o boneco sumir, o Hit Effect
  faz ele reagir. Depois o menu volta sozinho (ou clique para voltar). Previews novos: crítico, vitória, derrota,
  teleporte e Damage Numbers.

## Mudanças na v1.5.0
- Menu repaginado: janela maior, fonte lisa (Poppins, licença SIL OFL, incluída em assets/m1227/fonts com o OFL.txt)
  desenhada em alta resolução em vez da fonte pixelada do Minecraft, barra lateral com marca, busca, contadores e
  seu personagem + FPS, cartões com bolinha de status, chave de atalho em "chip", switches e estrelas novos,
  seletores curtos viram botões segmentados.
- Galeria de efeitos com preview ao vivo: ao abrir Hit Effect, Kill Effect, Jump Effects, Target Aura ou Player Aura,
  o seletor de estilo vira uma grade de cartões; cada cartão mostra o efeito tocando em loop num boneco, em 3D,
  usando o mesmo código do jogo (não é vídeo gravado). Clique no cartão para escolher.
- Novo estilo de menu Liquid Glass (padrão): fundo bem transparente com efeito de lente, borda com brilho especular.
- Botão "Menu style" no topo do menu abre direto a página Settings > Menu Style (agora a primeira de Settings).
- Editor de HUD: botões para ligar/desligar também Dynamic Island, Crosshair, Nametags, Chat e Hit Marker
  (ex.: para trazer a Dynamic Island de volta depois de desligar).

## Mudanças na v1.5.1
- Dynamic Island: a animação de "mola" que muda o tamanho da ilha podia explodir para infinito/NaN depois de um quadro
  longo (travada, alt-tab, PC mais lento), e a ilha sumia de vez. Agora é calculada em passos pequenos e, se algum
  valor ficar inválido, ela se recupera sozinha no quadro seguinte.
- Galeria: o boneco dos previews agora é o seu personagem com a sua skin; câmera mais próxima.
- Weapon Effects ganhou galeria com os 40 efeitos (rastro de espada + impacto em cada cartão).

## Mudanças na v1.6.0
- Trails ganhou galeria: cada um dos 16 estilos aparece num cartão com uma luz correndo em "8" e deixando o rastro,
  com o mesmo código do rastro real (cada cartão tem a própria memória, sem mexer no seu rastro).
- Novo seletor de cores: linha compacta com amostra e código hex; ao clicar abre um quadrado de saturação/brilho,
  barra de matiz, 12 cores prontas, "Use accent" e "Reset". As cores agora guardam o brilho (antes toda cor salva
  voltava com brilho máximo; tintas escuras, como a do Menu Style, ficavam claras depois de reabrir o jogo).

## Mudanças na v1.7.0
- Símbolo 1227 no canto do menu (e opcional no Watermark), desenhado a partir da arte enviada como máscara branca e
  pintado com a cor de destaque escolhida, com brilho pulsando.
- Kill Effect: Ragdoll, Decapitation (opção de partículas vermelhas), Shatter, Ice Shatter, Executioner (gigante de
  obsidiana original com martelo) e Tung Sahur (modelo enviado pelo usuário, que bate duas vezes no alvo com o taco e
  lança o corpo no terceiro golpe). O corpo do jogador derrotado é refeito com a skin dele em 6 partes com física
  (gravidade, giro, quique e atrito); o corpo original é escondido só enquanto está morto. Tudo é só visual, no cliente.
- Weapon Models: Butterfly Knife (modelo e animação do .blend enviado: abre ao sacar e gira na tecla de inspeção, V),
  Cleaver, Dragon Fang, Holy Claymore e Void Rapier.
- Emotes (Animations): roda de emotes na tecla "." (ponto) com 12 emotes (Wave, Groove, Clap, Flex, Salute, Sit, Spin, Facepalm,
  T-Pose, Cheer, Bow, Laugh). A câmera vira para mostrar o personagem; andar, pular, agachar, atacar ou levar dano
  encerra. Só você vê os emotes (não há envio para o servidor).
- tools/: conversores em Python usados para transformar o FBX (esqueleto + animação, com o golpe do taco adicionado)
  e o .blend em modelos leves (assets/m1227/models). Para trocar os modelos, rode bake.py / bakeknife.py.

### Licença dos modelos enviados
O modelo do Tung Sahur (ZAHUR.fbx + textura) e a butterfly knife (.blend) foram enviados pelo usuário. Antes de
publicar o 1227, confira a licença de cada um (por exemplo, se exigem crédito ao autor) e coloque o crédito aqui.

## Mudanças na v1.28.7

**Desempenho (reportado: perda de FPS e travadas em alguns computadores).** Medido antes de mexer:
amostragem da thread do jogo e o benchmark do 1227 (30 s, mesmo lugar), num cliente de desenvolvimento
com renderização por software; os números absolutos são baixos por isso, o que vale é a diferença.

| Teste | Média | 1% low | Pior frame |
|---|---|---|---|
| Antes | 22,1 FPS | 14,2 FPS | 81 ms |
| Vidro otimizado | 23,0 FPS | 15,5 FPS | 68 ms |
| Dynamic Island sem vidro | 25,7 FPS | 18,2 FPS | 77 ms |

- O fundo de vidro (Dynamic Island e HUD) era a parte mais cara do 1227: copia a tela atrás do painel e a
  redesenha várias vezes a cada frame. Agora o desfoque segue Performance > Quality (Low: placa fosca, sem
  copiar a tela; Medium: 7 amostras; High: 13; Ultra: 28, como antes), cai um nível quando a Dynamic
  Quality está reduzindo efeitos, e não consulta mais o estado da GPU a cada painel.
- **Padrões alterados (motivo: desempenho):** Dynamic Island com fundo Solid; configs antigas com fundo de
  vidro na Island ou nos elementos do HUD (o padrão antes da 1.28.0) passam a Solid uma vez (formato 9).
  O vidro continua disponível em cada elemento. Motion Blur Directional vem com qualidade Balanced (10
  amostras) em vez de Quality (16).
- Verificado e descartado como causa: gravações do config em disco (nenhuma em 60 s parado) e o coletor de
  lixo do Java (coletas de ~6 ms, nenhuma completa durante o jogo).

## Mudanças na v1.28.6

- **Pausa normal do Minecraft com "1227 Settings..."** (pedido): o Esc abre o menu de pausa do próprio
  Minecraft (mesmos botões, com o visual do 1227) e ganha uma linha a mais, "1227 Settings...", embaixo de
  Save and Quit / Disconnect. **Padrão alterado:** "1227 pause menu" vem desligado e configs antigas
  desligam uma vez (formato 8), a pedido do dono do projeto; quem preferir liga de novo em Interface.
- **Removida a opção "Options opens 1227 Settings"** (pedido): o botão Options abre sempre as opções do
  Minecraft; as páginas do 1227 ficam no botão "1227 Settings..." (pausa e Options).

## Mudanças na v1.28.5

- **Visual do 1227 nas telas de Opções do Minecraft** (pedido, como no Lunar): Options, Video Settings,
  Controls, Music & Sounds, Chat, Skin Customization, Language, Snooper e as telas de configuração de mods
  do Forge mantêm o layout, os botões e a lógica do Minecraft, mas ganham botões escuros arredondados com
  borda sutil, destaque na cor de acento ao passar o mouse, texto branco (em vez de amarelo) e fundo
  grafite no lugar da terra. Enquanto uma dessas telas está aberta, o 1227 mostra as suas próprias
  texturas de botão e de fundo; a hotbar é copiada da textura em uso (inclusive de resource packs) e as
  texturas originais voltam intactas ao sair. Interface > "1227 look for Minecraft's options" desliga.
  A tela de Resource Packs fica com o visual original (trocar de pack recarrega as texturas).

## Mudanças na v1.28.4

- **Uma cor para todos os mods** (pedido): 1227 Settings > Interface > "One color for every module" e
  "Color for every module". Efeitos, auras, cosméticos, destaques, a cor de acento do menu/HUD e as
  notificações passam a usar essa cor; as cores secundárias (Color 2, Second color, Tip color...) usam um
  tom mais claro dela para os degradês continuarem com profundidade. Cores com significado ou de texto e
  fundo mantêm as suas (vida/dano, vitória/derrota, dentro/fora de alcance, texto, névoa, letras, fundo do
  menu). Desligado por padrão; cada cor própria continua salva e volta quando você desliga.
- **Botão "Edit HUD"** no menu de módulos (Right Ctrl), ao lado de "Style & color" (o antigo "Menu style",
  que abre a página onde ficam o estilo e a cor única).
- Dynamic Island: os pontos decorativos (servidor, coordenadas, velocidade, relógio) seguem a cor única;
  FPS e ping mantêm as cores de qualidade.

## Mudanças na v1.28.3

**Correções reportadas**
- **Efeitos de morte não funcionavam em servidores como o Mush.** Causa: cada clique apagava a confirmação do
  último acerto, e esses servidores cancelam o golpe final e não matam o jogador do jeito do Minecraft
  (respawn instantâneo, espectador, mensagem no chat). Agora o acerto confirmado vale por jogador e a morte é
  reconhecida também quando o jogador some do mundo, vira espectador ou quando o chat anuncia a morte com o
  nome dele e o seu (até 15 s depois, para kills no void) ou com o nome dele e uma palavra de morte logo após
  o seu golpe. O efeito toca onde o jogador foi visto vivo. Só leitura: nada é enviado nem alterado.
- **Céu com "divisões" (faixas).** O degradê era pintado em 16 anéis; agora a cor é calculada por pixel
  (shader) com curva suave e um leve dithering. Opções novas: Saturation, Horizon height, Horizon glow,
  Smooth gradient e Storm flashes.
- **Configurações como no Minecraft normal (pedido, como no Lunar).** Options abre as telas do Minecraft em
  todos os lugares; dentro delas há um botão **"1227 Settings..."** para as páginas do 1227, e em Video
  Settings um botão **"Window Size..."**. **Padrão alterado:** "Options opens 1227 Settings" vem desligado
  e configs antigas desligam uma vez (formato 7), a pedido do dono do projeto.

**Revisão**
- **Max Framerate preso em 15:** o limite de FPS em segundo plano baixava o Max Framerate do Minecraft e esse
  valor podia ser salvo no `options.txt`. Agora o 1227 controla o ritmo sozinho e as Opções sempre guardam o
  seu valor. Se o seu ficou em 15, ajuste de novo em Video Settings.
- Aim Helper: o ponto de luz agora respeita blocos na frente (nada através de paredes).
- Telas abertas por `/1227 hud`, `/1227 perf` voltam para o jogo, não para o chat.
- Tela de música cabe em telas pequenas e usa a fonte do 1227.
- Páginas do 1227 Settings: descrições usam a largura livre da linha.
- Performance Dashboard: escala do gráfico legível, rótulos e linhas não se sobrepõem.
- Opções não quebram quando o idioma salvo não existe.

## Mudanças na v1.28.2

**Correções reportadas**
- **Display bagunçava a resolução.** Causa encontrada e reproduzida no cliente de desenvolvimento:
  - o redimensionamento interno do Minecraft era procurado como método *privado*, mas o Forge o deixa
    público; nunca era achado e só dois números mudavam. O jogo continuava desenhando no tamanho antigo
    (imagem cortada ou deslocada) e não se corrigia sozinho. Agora `Minecraft.resize` é chamado direto;
  - o "tamanho atual" vinha do modo com que a janela foi criada, não do tamanho real depois de você
    redimensionar; a tela mostrava o tamanho errado e o "Revert" voltava para um tamanho que você nunca
    teve. Agora usa o tamanho real;
  - ao sair da tela cheia, o módulo forçava o tamanho de janela salvo mesmo com as duas opções desligadas.
    Agora o Minecraft devolve a janela que você tinha;
  - **padrão alterado:** "Use the chosen fullscreen mode with F11" passou a vir **desligado** (antes ligado),
    porque com ele o F11 troca a resolução do próprio monitor. Configs antigas voltam a desligado uma vez
    (formato 6); quem quiser liga de novo em Opções > General > Display.
- **Configurações fora do menu do mod.** Display, Interface, Menu Style, Client, Presets, Performance e Server
  Profiles saíram do menu de módulos (Right Ctrl) e ficam só em **Opções**: a tela Display está em
  Opções > General > Display, junto com Tela cheia; Server Profiles em Opções > Profiles. O botão
  "Menu style" do menu de módulos abre Opções > Interface.
- **Pausa simplificada.** O menu de pausa do 1227 agora tem os mesmos botões, na mesma ordem e no mesmo
  lugar que o do Minecraft com Forge (Back to Game; Achievements | Statistics; Open to LAN;
  Options | Mod Options; Save and Quit), só com o visual do 1227, mais um link discreto "1227 Modules".
  Saíram os 12 atalhos e o botão "Classic pause menu" (o menu original continua em
  Opções > Interface > "1227 pause menu" desligado). O HUD volta a aparecer atrás da pausa, como no jogo.
- Opções não quebram mais quando o idioma salvo não existe (pacote de idioma removido): mostra o código.

## Mudanças na v1.28.1

- **Motion Blur "Directional" (novo, padrão):** blur de câmera por pixel num shader (GLSL 1.20). Cada ponto
  borra na direção em que andou na tela enquanto a câmera girava, com tempo de exposição fixo: igual em
  qualquer FPS, nítido com a câmera parada e sem rastros fantasmas. A mão e o item seguram nítidos (o
  depth buffer, que nesse momento só tem a mão, vira máscara). Zoom blur opcional em movimento rápido.
  Qualidade: 6/10/16/24 amostras. **Padrão alterado:** o modo antigo virou "Frame blend" (continua
  disponível); o novo é o padrão porque não deixa cópias fantasmas. A escolha Dynamic/Constant antiga foi
  levada para "Trigger" (config formato 5).
- **Editor de HUD com um único dock** (Elements, Layouts, Style, Undo, ?, Done) no lugar de 3 barras com cerca
  de 21 botões e 2 linhas de ajuda. Os menus abrem só quando clicados.
- O HUD não é mais desenhado atrás das telas cheias do 1227 (configurações, morte), onde batia nos títulos.
- Module List: utilitários (Zoom, Emotes, 1227 Link, Gameplay, PvP, Hit Sounds, Music) ficam de fora por
  padrão ("Include utilities" os mostra).
- Placas escuras do HUD com contorno sutil (legíveis à noite e em cavernas).
- Menu principal: o personagem não cobre mais o rodapé.
- Escala da GUI com cache (`Gfx.guiScale`) em vez de um `ScaledResolution` novo a cada recorte e painel.

## Mudanças na v1.28.0

**HUD**
- Posição salva como fração do espaço livre: um elemento encostado numa borda continua encostado em qualquer
  resolução, escala de GUI ou largura do conteúdo. Configs e layouts antigos são convertidos sozinhos
  (formato 4), mantendo onde cada elemento estava.
- **Module List** (novo elemento): os módulos ligados, encostados na borda, do maior para o menor, com barra
  de acento e animação de entrada e saída.
- Watermark estilo **Split** (`1227 │ 18:27`) e Info Bar **Segmented** (`215 fps │ 0 ms │ Singleplayer`).
- HUD e Dynamic Island com a fonte suave do 1227 (Opções > Interface > HUD font volta para a do Minecraft).
- **Padrões alterados (só instalações novas; quem já tem config mantém o seu):** fundo do HUD "Solid" 72%
  (antes Liquid Glass 55%) porque o vidro claro ficava ilegível sobre neve e céu claro; Watermark sem FPS
  (a Info Bar já mostra); Info Bar começa um pouco mais abaixo para não ficar sobre o Watermark.
- Editor: alça de redimensionar no canto, Alt solta sem encaixe, "Reset all".

**Menus**
- Menu de módulos em grade de 2 colunas (nome com ✓ quando ligado, descrição e chave); Client > Module layout
  volta para a lista.
- **Padrão alterado:** estilo de menu **Graphite** (grafite escuro, legível sobre qualquer céu) para
  instalações novas; quem já escolheu um estilo mantém.
- Telas do 1227 cabem em GUI Auto de 1080p/720p (antes o menu principal e a pausa cortavam botões).
- Barra lateral do menu não fica mais sob o rodapé.

**Efeitos e desempenho**
- Jump Effect nasce no chão onde o pulo começou (antes ~0,4 bloco acima).
- Magic Circle e Rune Circle ficam no chão quando o alvo pula.
- Menos alocação por frame: fonte suave sem criar texto por chamada, Motion Blur e Silhouette sem buffers
  novos por frame, Watermark formata o relógio uma vez por minuto.
- Build: testes compilam como UTF-8 em qualquer máquina.

## Mudanças na v1.27.4

**Configurações que não funcionavam**
- **Carregamento fora de ordem (geral):** ao abrir o jogo, cada módulo era ligado antes de as suas opções
  serem lidas do arquivo. Módulos que preparam algo ao ligar usavam os valores padrão em vez dos seus.
  Agora todas as opções são lidas primeiro e só depois os módulos são ligados.
- **Competitive Mode:**
  - mudar as opções (PvP Visual Optimization, qualidade, limite de partículas) ou a lista de módulos com o
    modo ligado agora vale na hora: o modo desfaz e reaplica as mudanças com as novas escolhas;
  - na tela "Preview changes / choose modules", a lista de módulos funciona também com o modo ligado
    (antes os botões ficavam travados);
  - se sobrou um arquivo de desfazer antigo (o jogo fechou com o modo ligado e a config mudou depois),
    ligar o modo não fazia nada; agora ele restaura os valores antigos e aplica de novo;
  - a prévia compara sempre com os seus valores reais.
- **Cinematic Mode:** "Smooth camera" agora liga e desliga na hora com o modo ligado.
- Varredura automática das 738 opções com variável no código: nenhuma está sem uso. As únicas que só eram
  lidas no momento de ligar o módulo eram as acima (e "Active when enabled" do Toggle Sprint, que é assim
  de propósito).

**Volume do Music Player**
- O volume era aplicado no bloco inteiro de áudio decodificado (cerca de 0,7 s em Ogg), então a mudança
  demorava até um segundo para ser ouvida. Agora é aplicado em pedaços pequenos logo antes da placa de som,
  com uma rampa curta para não estalar; a mudança aparece em cerca de 0,25 s.
- A tela do player mostra o volume em porcentagem.
- O volume do 1227 vale só para as suas músicas (pasta de música). Spotify e YouTube são apenas lidos pelos
  controles de mídia do Windows; com eles tocando, a tela avisa que o volume é o do próprio app.

**HUD**
- Cada elemento ganhou **Corner radius** (0 a 8 px) e **Border** (padrão do estilo, nenhuma, sutil, cor de
  destaque ou brilho neon), e o fundo **Neon**.
- No HUD Editor, a barra **Style (all)** aplica um visual a todos os elementos de uma vez: Clean, Glass,
  Dark, Neon, Futuristic e Minimal. Dá para desfazer com Undo / Ctrl+Z.
- Layouts salvos, copiados e o desfazer agora guardam também fundo, opacidade, cantos e borda (layouts
  antigos continuam funcionando e mantêm o visual atual dos elementos).

Testes: 17 testes automáticos passando aqui; 2 testes novos em `SettingTest` rodam no GitHub Actions.
Não testado em jogo por mim: itens 74 a 76 de `docs/TEST-REPORT-1.20.md`.

## Mudanças na v1.27.3

**Personagem do menu (skin quebrada)**
- O boneco do menu e o preview de cosméticos agora escolhem, pela posição de quem olha, quais faces desenhar
  e desenham as partes de trás para a frente. Antes dependiam só do buffer de profundidade; quando ele não
  era limpo (a limpeza era feita com a gravação de profundidade possivelmente desligada) ou quando um plano
  de recorte de outro efeito ficava ligado, aparecia o lado de dentro da cabeça e do corpo.
- A limpeza da profundidade no menu e no preview liga a gravação antes de limpar.
- Skins antigas no formato 64x32 (sem braço e perna esquerdos próprios) são reconhecidas: o lado esquerdo
  usa o direito espelhado, como no jogo. Antes o corpo mostrava pedaços da cabeça.
- Skins slim (Alex): braços de 3 pixels e meio pixel mais baixos, como no modelo do jogo. O tipo slim vem do
  perfil (metadado "model") ou, sem skin, do UUID, como no Minecraft.
- A cabeça do personagem segue o mouse até 50° para os lados e 30° para cima e para baixo (antes podia
  girar quase de lado quando o mouse estava nos botões da esquerda).
- Os emotes no mundo usam o mesmo desenho.

**HUD Editor**
- **Layouts prontos:** Minimal PvP, Competitive, Streaming, Cinematic e Clean. Cada um liga e posiciona os
  elementos dele e desliga os outros; a posição é calculada pelo tamanho de cada elemento, então serve em
  qualquer resolução.
- **Desfazer:** botão Undo e Ctrl+Z (até 30 passos) para arrastar, redimensionar, mover pelas setas,
  esconder, travar, resetar, ligar/desligar pelos chips, carregar slot, colar e aplicar layout pronto.
- **Preview:** tecla P mostra o HUD como fica no jogo, sem grade, molduras e barras.

Não testado em jogo por mim: itens 72 e 73 de `docs/TEST-REPORT-1.20.md`.

## Mudanças na v1.27.2

Item Glow na espada normal refeito (a "segunda espada de luz" continuava na 1.27.1).

- **A correção da 1.27.1 estava errada.** O Minecraft dobra o tamanho de todo item na mão: os blocos em
  `ItemRenderer.renderItem` e os itens planos (espadas) em `RenderItem.preTransform`. A 1.27.1 tirou essa
  dobra dos itens planos e as cópias do brilho passaram a sair com metade do tamanho.
- **Nova forma de desenhar:** o brilho não recalcula mais a posição da espada. Cada cópia é desenhada pela
  mesma chamada que desenha a espada de verdade (`ItemRenderer.renderItem(..., FIRST_PERSON)`), como
  silhueta de cor lisa, deslocada alguns pixels na tela e sem gravar profundidade. A espada real, desenhada
  logo depois, cobre o meio: só sobra a borda. Assim o brilho fica com o mesmo modelo, tamanho e pose da
  espada, mesmo que outro mod ou o OptiFine mexa nessa chamada.
- **Glow aditivo de verdade:** o brilho soma luz (não escurece) e ignora a luz do ambiente, então aparece
  igual no escuro.
- **Novo estilo "Aura" e "Aura + Outline"** no Item Glow: a aura acompanha o contorno da espada, tremula
  e sobe como energia; cada camada usa um tom do gradiente.
- **Modo de mão "Compatibility":** nesse modo é o Minecraft que desenha a espada, depois do 1227 e com a
  própria pose; brilho, aura, contorno, aura da lâmina e raios presos à espada normal ficam desligados nele
  (antes eles flutuavam ao lado da espada). As espadas 3D já não funcionavam nesse modo.
- Aura da lâmina e raios do Weapon Effects voltaram ao tamanho certo.
- Não testado em jogo por mim: confira o item 71 de `docs/TEST-REPORT-1.20.md`.

## Mudanças na v1.27.1

Correção do Item Glow nas espadas normais do jogo (a "espada de luz" embaixo da espada).

- **(Errado — corrigido na 1.27.2, ver acima.)** O texto abaixo partiu de uma leitura incompleta do código do jogo.
- **Causa suposta:** o Minecraft dobra o tamanho do item na mão só para modelos tipo bloco
  (`shouldRenderItemIn3D`). O 1227 fazia o contrário: dobrava as cópias do brilho justamente para itens
  planos (espadas, ferramentas). As cópias saíam com o dobro do tamanho em relação ao ponto da mão, e
  apareciam como uma segunda espada, maior e deslocada. As tentativas das versões 1.25 e 1.26 mexeram em
  outras partes (passe da mão, transformação do Forge) e por isso não resolveram.
- A mesma conta era usada pela aura da lâmina e pelos raios do Weapon Effects na espada normal; também
  foi corrigida.
- O brilho agora usa o mesmo modelo que o jogo desenha (arco puxado, vara lançada, modelo por item do Forge).
- As espadas 3D do Weapon Models não mudaram.
- Não testado em jogo por mim: confira o item 71 de `docs/TEST-REPORT-1.20.md`.

## Mudanças na v1.27.0

Auditoria e correções. A tabela completa de achados está em `docs/AUDIT-1.27.md`.

- **Item Physics:** blocos soltos apareciam com o dobro do tamanho com o módulo ligado. O Minecraft
  desenha blocos no chão em meia escala e o renderizador do 1227 não fazia isso. Corrigido.
- **Instalador (Java):**
  - copia o jar novo com nome temporário, confere a cópia (tamanho, abre como jar, é o cliente) e
    só então move as versões antigas e troca o arquivo;
  - se algo falhar (disco cheio, permissão), devolve as versões antigas e remove o temporário;
  - só arquiva jars do cliente (`1227.jar`, `1227-<versão>.jar`), nunca o `1227-relay-*.jar`;
  - recusa instalar um arquivo que não seja o cliente.
- **Instalador (.bat):** só escolhe `1227.jar` ou `1227-<número>*.jar`. Antes, o padrão `1227*.jar`
  podia pegar o plugin de servidor, e sem ele qualquer `.jar` da pasta. Com mais de um cliente na
  pasta, lista os arquivos e para.
- **Descrições:** o README dizia v1.18.0 e "puramente visual, não envia pacotes". Corrigido aqui, no
  `mcmod.info` e no código. Novo `docs/PRIVACY.md` lista o que sai do computador e quando.
- **Matriz de módulos:** `docs/MODULE-MATRIX.md`, uma linha para cada um dos 103 registros, todos
  ainda "não testado" no jogo.
- **Testes:** `InstallerTest` (4, novos).

## Mudanças na v1.26.0

- **Item Glow na espada normal, causa encontrada:**
  - o Forge troca os modelos de item do Minecraft por uma versão própria, que posiciona o item na
    mão com outra matriz;
  - as cópias do brilho usavam a conta antiga do Minecraft, então saíam ao lado da espada de
    verdade, como uma segunda "espada de luz";
  - agora o brilho, o contorno, a aura de lâmina e os raios passam pela mesma função do Forge que
    desenha o item (`ForgeHooksClient.handleCameraTransforms`).
- **Braço ao defender com espadas 3D:** a pose de bloqueio gira a espada na frente da tela, e o braço
  preso ao cabo aparecia inteiro ou torto. Agora as mãos somem enquanto a pose de bloqueio está
  ativa, como no Minecraft, e voltam quando ela sai.
- **Rotação do modelo:** com Rotation X/Y/Z alterados, as animações de sacar e de inspecionar
  giravam em eixos tortos. Agora a rotação só muda a posição de repouso: as animações acontecem no
  quadro normal da mão. Os golpes já não eram afetados.
- **15 estilos novos de aura** (Target Aura e Player Aura, 39 no total):
  - Celestial Rings, Crystal Orbit, Energy Cage, Floating Runes, Void Circle, Digital Lock;
  - Spirit Halo, Arcane Sigil, Gravity Ring, Lightning Orbit, Neon Geometry, Shattered Glass;
  - Floating Cards, Energy Core, Starfield.
  - Todos são linhas e sprites que seguem o alvo e não atravessam paredes. Usam cor, opacidade,
    tamanho, velocidade, raio, quantidade e arco-íris.

## Mudanças na v1.25.0

- **Correção do Item Glow na espada normal:**
  - antes, o brilho podia aparecer como uma segunda "espada de luz" deslocada;
  - causa: o 1227 recalculava a posição da mão para o brilho, e o Minecraft desenhava a espada
    numa passada separada. Quando algo muda essa passada (outro mod, OptiFine, FOV), as duas
    posições não batiam;
  - agora, com brilho, contorno ou aura de lâmina ligados, o 1227 desenha o item na mesma passada,
    como já fazia com as espadas 3D;
  - no modo de compatibilidade da mão o comportamento antigo continua.
- **9 Hit Effects novos:**
  - Directional Slash e Crescent Slash: um corte luminoso que varre o alvo. O ângulo segue o seu
    golpe: horizontal, vertical, diagonal, de costas, crítico;
  - Energy Burst, Arc Lightning, Rune Explosion, Digital Distortion, Flame Burst, Vortex e Energy
    Collapse;
  - todos seguem a direção real do golpe (de você para o alvo).
- **11 Kill Effects novos**, quase todos com uma cópia do corpo do jogador, com a skin dele:
  - Soul Ascension: a alma sobe, o corpo fica cinza e some;
  - Black Hole: o corpo é puxado girando para um buraco negro;
  - Disintegration: desfaz de cima para baixo em brasas e cinzas;
  - Pixel Disintegration: quebra em voxels com a própria skin, de cima para baixo. O tamanho dos
    pedaços é ajustável;
  - Shadow Dissolve: escurece e vira fumaça de baixo para cima;
  - Crystal Explosion: vira cristal e explode em pedaços;
  - Electric Explosion: raios correm pelo corpo, que pisca e explode;
  - Portal Collapse: afunda num portal no chão;
  - Gravity Pull: é erguido girando e esmagado num ponto;
  - Energy Beam: um feixe do céu vaporiza o corpo de baixo para cima;
  - Firework Finale: três fogos de artifício nas suas cores.
- **Novo sistema de formas animadas** (cortes, runas, portal, feixe, buraco negro, foguetes):
  - feito com linhas luminosas e partículas, que respeitam paredes;
  - a mesma velocidade em qualquer FPS.
- Nada disso muda o jogo: a morte e o movimento reais são do Minecraft. O corpo original só fica
  escondido enquanto a cópia anima.

## Mudanças na v1.24.0

- **Engine de movimento das armas** em primeira pessoa, em camadas que se misturam sem pulo:
  - pose de empunhadura e saque;
  - andar, sprint, pulo, queda e recuperação da aterrissagem;
  - inércia da câmera: a arma fica um pouco para trás em giros rápidos e volta com mola;
  - golpes;
  - bloqueio.
- **Golpes novos:** Fast, Diagonal slash, Horizontal slash e Vertical slash, desenhados com curvas
  de keyframe, além dos que já existiam (Classic, Heavy, Thrust, Flourish, Twin, Two-handed).
  - Lado alternado e combo de três golpes (diagonal, horizontal, vertical).
  - Golpe crítico visual quando você ataca caindo.
  - Um golpe novo no meio de outro faz uma transição curta, sem salto.
- **Bloqueio das espadas customizadas** entra e sai suave, ou na hora (opção). Funciona com e sem o
  blockhit das animações 1.7.
- **Inspeção:**
  - estilo novo, Flip;
  - duração ajustável;
  - um golpe cancela a inspeção, e ela volta para a mão pelo caminho curto.
- **Saque:** estilos novos Quick e Smooth.
- **Ajustes:** velocidade do golpe, intensidade, balanço da mão, movimento ao andar, pulo e
  aterrissagem, animação do bloqueio, duração da inspeção.
- **Presets:** Classic PvP, Smooth PvP, Modern Combat, Cinematic e Minimal.
- Tudo usa tempo real e molas com passo fixo: a mesma velocidade em 30 ou 240 FPS (testado).
- É só o desenho: o ataque, o tempo de golpe e o bloqueio de verdade continuam os do Minecraft.

## Mudanças na v1.23.0

- **11 modelos 3D com textura incluídos no jar:**
  - lista: Ashen Reaver, Dreaded Blade (textura animada), Gravewake Blade, Iron Sword (com
    animações), Karambit, M48 Kukri, Monkey Sword, Obsidian Energy Sword, PS1 Butterfly Knife,
    Sculk Greatsword e Sword of Daylight;
  - aparecem no Weapon editor em "3D models (textured)";
  - créditos em `THIRD_PARTY_LICENSES.md`.
- **Seus próprios modelos de arma** na pasta `config/1227/weapons` (guia: `docs/WEAPONS.md`).
  - Formatos: `.bbmodel` (Blockbench), `.gltf`/`.glb`, `.fbx` binário e `.obj`. Os leitores são
    próprios, em Java puro, e testados.
  - Cada modelo é encaixado na mão automaticamente: eixo da lâmina, ponta, empunhadura abaixo da
    guarda e tamanho. Tudo pode ser ajustado no Weapon editor e fica salvo ao lado do arquivo.
  - Texturas com pixels nítidos, texturas animadas, partes que brilham no escuro e transparência.
  - Um modelo para todas as espadas ou um por tipo (madeira, pedra, ferro, ouro, diamante).
- **Engine de animação das armas:**
  - as animações do próprio modelo tocam em quatro espaços: Idle em loop, Swing ao atacar,
    Inspect na tecla de inspeção e Draw ao sacar;
  - elas são misturadas sem pulo;
  - nos espaços sem animação ficam os movimentos internos;
  - interpolação linear, Catmull-Rom, step e bezier, e expressões Molang simples.
- **Terceira pessoa:** a espada com modelo aparece em F5 e no boneco do inventário, com os modelos
  importados e os internos. Opcionalmente também nas espadas dos outros jogadores, só na sua tela.
- **Item Glow e contornos** funcionam nos modelos importados. A silhueta segue o recorte da textura.

## Mudanças na v1.22.1

- **1227 Link sem plugin:** relay online (`server/1227-cloud-relay`), que você publica grátis na
  Cloudflare.
  - Funciona em qualquer servidor, como no Lunar: os clientes falam com o relay, não com o servidor.
  - A conta é confirmada pela Mojang, com o mesmo `joinServer`/`hasJoined` de entrar num servidor.
  - A sala é um hash do endereço do servidor.
  - A conexão é TLS, com reconexão automática.
  - As raízes de certificado atuais vão no jar, porque o Java 8u51 dos launchers não as conhece.
  - O plugin continua como segunda opção.
- **Item Glow com os modelos 3D do Weapon Models:** antes o brilho era desligado quando havia um
  modelo 3D na mão. Agora as cópias de glow e contorno são o próprio modelo 3D (cor sólida, na mesma
  pose e animação), então o brilho segue a silhueta real da arma.
- **Crash do World Lyrics corrigido** (`StringIndexOutOfBoundsException` no "Scatter into
  letters"): a palavra que terminava reaproveitava o próprio espaço como a primeira letra e perdia o
  texto no meio da leitura.

## Mudanças na v1.22.0

- **Inventário deslocado: causa encontrada e corrigida.**
  - Era o próprio Minecraft: com qualquer efeito de poção ativo, o `InventoryEffectRenderer` põe o
    inventário 60 px à direita do centro para abrir espaço para a lista de efeitos.
  - O novo módulo **Centered Inventory** (Gameplay, ligado por padrão) corrige o `guiLeft` logo
    depois do layout da tela. Os botões e a busca do criativo acompanham, então cliques, slots e
    tooltips continuam alinhados.
  - A lista de efeitos é desenhada onde houver espaço. Opções: "Beside the inventory",
    "Icons only" ou "Hidden".
  - Também: o Player Glow com material de corpo não esconde mais o personagem na prévia do
    inventário.
- **Crosshair Editor:**
  - prévia ao vivo, desenhada pela mesma função do jogo;
  - zoom 1x/2x/4x;
  - 8 fundos de teste com texturas do seu próprio jogo;
  - simulação de mirar num jogador, de movimento e do flash de hit;
  - blocos de estilo, sliders, cores com tom, saturação e brilho;
  - 8 presets e "Restore default";
  - 4 estilos novos: Circle Dot, Arcs, Hybrid, Sniper;
  - animações Pulse, Rotate e Breathing gap, e largura do contorno.
- **Display (Settings):**
  - tamanhos de janela comuns e personalizado;
  - tela cheia na resolução da área de trabalho ou em qualquer modo do monitor;
  - confirmação de 12 s, que volta ao modo anterior sozinha se você não responder;
  - F11 usa o modo escolhido;
  - opção de abrir o jogo no tamanho salvo.
  - O GUI Scale não é tocado.
- **World Lyrics:**
  - as palavras da música voam pelo mapa, cada uma no momento em que é cantada;
  - 8 movimentos: Drift, Rise, Fly past, Cross view, Pop, Orbit, Rain, Beat burst;
  - podem se desfazer em letras no fim;
  - seguem o beat;
  - presets: Dreamy, Concert, Storm, Galaxy, Minimal, Hype.
  - Ficam atrás dos blocos e nunca nascem nem ficam dentro deles.
  - Usa um pool fixo, sem alocar nada por frame.
- **1227 Link:** jogadores do 1227 veem os emotes, as danças e os cosméticos (Halo, Aura Hat,
  Wings) uns dos outros.
  - Precisa do plugin **1227 Relay** no servidor (`server/1227-relay`, compilado pelo CI).
  - Sem o plugin, nada é trocado e o resto funciona igual.
  - Detalhes em `docs/LINK.md`.

## Mudanças na v1.21.0: PvP Performance

Detalhes técnicos em `docs/PVP-PERFORMANCE.md`. Tudo é do lado do cliente: nada atrasa, descarta,
altera ou cria pacotes, e nada muda alcance, hitbox, velocidade ou ping.

- **Nova categoria PvP Performance:**
  - **Competitive Mode:** desliga os visuais que você escolher, mostra a lista antes e devolve
    tudo ao desligar.
  - **Low Latency Mode:** limite de FPS (ilimitado, refresh, 2× refresh, custom ou "stable frame
    time" medido), VSync e um modo opcional que limita a fila de frames do driver.
  - **PvP Visual Optimization:** Dynamic Quality, reserva de partículas para efeitos de combate,
    distância dos cosméticos e limites por tipo.
  - **Latency Monitor** e **Input Monitor.**
- **Performance Dashboard** (`/1227 perf`): Overview, Network, Combat, Input, Benchmark e Analyzer.
  Cada valor diz se é medido, estimado, enviado pelo servidor ou indisponível.
- **Hit Registration Monitor:**
  - tentativas classificadas por evidência (Strong, Moderate, Weak, No confirmation, Unknown);
  - Estimated Hit Feedback Rate;
  - Combat Timeline;
  - Hit Timing Analyzer.
  - Substitui o antigo "hurtTime em 700 ms".
- **Latency Monitor:**
  - ping da tab (com idade), round trip medido por status ping, jitter (RFC 3550) e jitter do
    keep-alive;
  - TPS estimado, travadas, correções de posição;
  - gráfico de 30 s, 60 s e 5 min.
  - Perda de pacotes: N/A (TCP), explicado.
- **HUDs novos:** PvP Performance HUD (17 itens, 4 layouts, 8 alertas) e Latency Graph.
- **HUDs melhorados:**
  - Reach Display separa a tentativa do feedback;
  - W-Tap usa os pacotes de sprint enviados de verdade;
  - Hit Delay mostra também o intervalo entre hits prováveis.
- **Presets PvP:** Competitive, Low Latency, Maximum FPS, Low-End PvP, Balanced PvP e Visual PvP.
  Todo preset abre uma prévia, e dá para restaurar o que havia antes.
- **Benchmark:**
  - P50, P95, P99 e o pior frame;
  - gráfico de frame time;
  - aviso quando a cena muda;
  - metadados (resolução, VSync, limite, partículas separadas, módulos visuais);
  - aquecimento maior depois de um preset.
  - O A/B agora devolve também as opções de vídeo do Minecraft (antes elas ficavam com os valores
    do preset B).
- **Correções da auditoria:**
  - o Background FPS não usa mais `Thread.sleep` no render;
  - a Occlusion conta o limite por frame real (antes por fatias de 8 ms) e limpa o cache ao trocar
    de mundo;
  - o limitador de partículas pesa menos;
  - o block entity culling não embrulha mais renderizadores de outros mods por padrão;
  - menos alocações nos rastros de projétil e nos HUDs;
  - cada HUD mede o próprio custo.

## Mudanças na v1.20.2

- **Player FX e Arrival Effects viraram um módulo só:** o Player FX ganhou a opção "Style"
  (Classic, Beam, Portal, Smoke, Pixels, Rift), que eram os estilos do Arrival Effects. Quem tinha
  o Arrival Effects ligado fica com o Player FX ligado, no mesmo estilo e cor.
- **Aim Helper:** o marcador padrão agora é "Glow point", um ponto de luz azul-claro no lugar do
  corpo do alvo para onde você deve mirar (perto da mira, peito ou cabeça), com um brilho suave
  no corpo em volta dele. Os marcadores antigos continuam nas opções. Ele não mexe na câmera nem
  na mira.
- **Modelos 3D:** na inspeção e ao sacar a arma, só a arma gira. Os braços ficam parados
  segurando o cabo.
- **Item Glow:** o contorno e o brilho agora são feitos em pixels da tela, com a mesma
  espessura em toda a volta da espada. Antes eles eram deslocados no plano da espada e
  apareciam embaixo dela. Também foi corrigido: em espadas encantadas, o brilho do encantamento
  desligava a mistura das cores, e as cópias apareciam como uma segunda espada.
- **Player Glow refeito:**
  - o contorno fica só na borda do personagem, do jeito que a câmera o vê, e nunca pinta o
    meio do corpo;
  - o personagem não fica mais todo branco;
  - "Glow" é um brilho suave por fora da borda;
  - o contorno é testado contra a profundidade, então não aparece através de paredes;
  - durante o flash vermelho de dano o contorno continua com a cor certa.
- **Materiais do corpo (Player Glow › Body):** Glass (vidro com reflexo e bordas claras),
  Ghost, Hologram (com faixa de varredura), Shadow, Tint e Rainbow, com cor e opacidade. Valem
  para os mesmos jogadores escolhidos em "Players" e são só visuais, só na sua tela.
- **Novo: No Hurt Cam** (Camera): tira a inclinação da câmera e da mão quando você toma dano.
  "Shake strength" deixa uma versão mais fraca, se quiser. Só muda o desenho do quadro. Dano,
  knockback e sons continuam iguais. O vermelho no seu personagem em terceira pessoa continua
  (pode desligar).

## Mudanças na v1.20.1

- **Build:** corrigido o erro de compilação em `AlertsModule`: uma opção era usada antes de ser
  criada ("variable durability might not have been initialized").
- **Checagem local mais forte:** agora inclui a análise de fluxo do javac, que pega esse tipo de
  erro antes do GitHub. O código inteiro passou sem nenhum erro desse tipo.
- **Novos HUDs e módulos:**
  - **Pack Display:** o resource pack ativo, com ícone.
  - **Saturation:** fome, saturação escondida e exaustão (no servidor, a exaustão é estimativa).
  - **Nick Hider:** mostra outro nome no lugar do seu no chat, no scoreboard, na Dynamic Island,
    no menu de módulos e no menu principal. Só na sua tela.
- **HUD Editor:**
  - clique num elemento e use as setas para mover 1 px (Shift: 10 px);
  - C centraliza, H esconde;
  - o elemento selecionado fica destacado.
- **Layouts de HUD antigos:** os que guardavam o widget como "Music" agora posicionam o
  "Now Playing".

## Mudanças na v1.20.0: Floating Lyrics, música, QoL e performance

Auditoria completa em `docs/AUDIT-1.20.md` (arquitetura, problemas corrigidos, comparação com
outros clients, pendências). Guia das letras em `docs/LYRICS.md`. Testes em
`docs/TEST-REPORT-1.20.md`.

- **1227 Floating Lyrics** (Music):
  - letras sincronizadas flutuando no mundo, em quatro modos: World Floating, Player Follow,
    World Anchor e Screen Overlay;
  - 8 presets, 8 animações, destaque por palavra ou karaokê e contagem nas pausas
    instrumentais;
  - glow, contorno, sombra e fundo;
  - ajuste de sincronia global e por música.
- **Fontes das letras:**
  - `.lrc` locais, inclusive Enhanced LRC, UTF-8 ou Windows-1252;
  - LRCLIB, com User-Agent, uma requisição por vez, respeito ao 429/Retry-After, cache e
    conferência de título/artista/duração;
  - escolha manual quando não há certeza.
- **Relógio das letras:**
  - player local, exato: posição da placa de som;
  - Spotify e YouTube pelos controles de mídia do Windows (script PowerShell opcional que vai
    no jar, só leitura);
  - relógio manual quando não há linha do tempo.
- **Tela Lyrics e editor:** cronometrar com Espaço, ajustar, editar, salvar `.lrc`.
- **Now Playing:**
  - capa quadrada, redonda ou vinil girando;
  - álbum, origem, tempos e estado;
  - botões clicáveis com o chat aberto e posições prontas;
  - aparece e some suavemente.
- **Audio Visualizer:** 8 estilos, FFT real do player do 1227. Para Spotify/YouTube, dispositivo
  de captura (Stereo Mix) só com consentimento; sem dados, modo "simulated" com etiqueta.
- **Music Atmosphere:** anéis no chão a cada batida e luzes subindo com a energia da música.
- **Cinematic Mode** (Camera): esconde o HUD, a mira, o chat e a mão, mas mantém letras e
  música; tem Photo mode.
- **HUD e QoL:**
  - Inventory Counter;
  - Armor com barra e aviso;
  - Keybinds HUD;
  - Alerts: vida, comida, durabilidade, poções, inventário cheio, alvo perdido e kill;
  - Smart Armor;
  - Waypoints, com tela própria e import/export;
  - dia do jogo no Clock.
- **Telas:**
  - Resource packs: verificação, ordem, importação e backup;
  - Screenshots: filtros por data, grupos por dia, busca e copiar caminho.
- **Server Profiles:** vincula um perfil salvo a um servidor (ou ao singleplayer) e aplica ou
  sugere ao entrar.
- **Performance:**
  - distâncias separadas para jogadores, mobs e itens;
  - oclusão opcional de mobs (nunca de jogadores) e de baús/placas atrás de blocos;
  - a reflexão das partículas é validada antes de usar.
- **Benchmark:** 0,1% low, frame time médio e máximo, memória, entidades, partículas, gráficos e
  versão; comparação A/B entre as configurações atuais e um preset.
- **Correções:**
  - Música:
    - teclas e tick dos módulos sempre ativos (M, play/pause, volume, título da janela) nunca
      rodavam; agora rodam;
    - texturas de capa vazavam, e capas e títulos de janela eram lidos na thread de render;
    - posição do player adiantada pelo buffer;
    - loop de arquivos quebrados.
  - Config:
    - o salvamento perdia mudanças se a gravação falhasse;
    - um config corrompido voltava aos padrões (agora restaura o backup);
    - agora há migração de formato.

## Mudanças na v1.19.0: chuva de verdade, brilho no alvo e espadas animadas

- **Instalador no Windows:** o download agora traz `Instalar 1227.bat` junto do jar. Ele abre o
  instalador com o Java do sistema ou com o Java que já vem no launcher do Minecraft, então
  funciona mesmo quando o Windows pergunta "com qual app abrir" o `.jar`. Se não houver Java
  nenhum, ele abre a pasta `mods` e explica como copiar o arquivo.
- **Wet World refeito:**
  - chuva própria em riscos finos que caem e inclinam com o vento (densidade, vento e brilho
    ajustáveis; "Minecraft" volta à chuva original; neve continua a do Minecraft);
  - chão molhado: o chão aberto escurece e ganha um brilho do céu em ângulos baixos;
  - poças de verdade: manchas orgânicas de vários blocos, bordas suaves, refletem o céu (mais
    quando você olha de lado), pegam o brilho do sol ou da lua, enchem com a chuva e secam
    depois;
  - ondinhas e respingos onde as gotas caem;
  - segue a chuva que você vê (o tempo do módulo World conta);
  - botão "Preview rain (20 s)" para testar sem esperar chover.
- **Item Glow / Weapon Effects:** o brilho agora é desenhado atrás do item, então aparece em
  volta da espada e não por cima dela. O glow virou anéis de cópias deslocadas, que seguem o
  formato da lâmina.
- **Aim Helper como no vídeo:**
  - anel grosso e brilhante (um tubo com halo) que sobe e desce no corpo e inclina de leve;
  - brilho no corpo do alvo: uma luz colorida no corpo inteiro e uma faixa mais forte que
    acompanha o anel;
  - luz suave em volta da silhueta;
  - tudo com teste de profundidade: só aparece no que você realmente vê.
- **Weapon Models melhorados:**
  - lâminas com seção real (face plana e fio chanfrado mais claro), guardas e cabos com cantos
    chanfrados, tsubas redondas e brilho metálico;
  - animações novas:
    - sacar a arma (Spin, Flip ou Rise);
    - inspeção (Twirl, Turn over, Toss, Show off);
    - golpes alternando de lado;
    - respiração parada e pose de corrida;
    - velocidade das animações ajustável.

## Mudanças na v1.18.0: o 1227 vira um client dentro do mod
Instalação: Minecraft 1.8.9, depois Forge 1.8.9, depois `1227.jar` na pasta `mods`. Não precisa de launcher. Detalhes em `docs/CLIENT.md`, sistema visual em `docs/DESIGN.md` e testes em `docs/TEST-REPORT-1.18.md`.

**Telas novas do 1227** (cada uma pode ser desligada em Settings › Interface, e todas têm um botão para a tela original do Minecraft):
- **Menu principal:**
  - Singleplayer, Multiplayer, Options, Modules, Cosmetics, Profiles, Mods, Language, Screenshots, menu clássico e Quit;
  - cartão com o seu nome e a sua skin, e "What's new";
  - fundo Aurora, Constellation, imagem própria (`config/1227/backgrounds`) ou sólido;
  - layout à esquerda ou centralizado.
- **Menu de pausa:**
  - voltar, opções, LAN, conquistas, estatísticas, opções de mods e sair (os mesmos passos do vanilla);
  - 10 atalhos: editor de HUD, módulos, cosméticos, visuais, performance, perfis, teclas, client, screenshots e música;
  - fundo desfocado (opcional).
- **Servidores:**
  - abas Servers, Favorites, History e LAN;
  - ícone, MOTD, ping real com barras, jogadores (passe o mouse para ver a lista) e aviso de versão diferente;
  - adicionar, editar, excluir, conexão direta, reordenar com Shift+setas e atualizar com F5;
  - usa a lista do `servers.dat` e a conexão do Forge;
  - nada aparece antes de o servidor responder.
- **Mundos:** busca, jogar, criar, renomear, excluir (com confirmação) e abrir a pasta saves.
- **Settings** (uma tela só, 13 categorias): General, Interface, HUD, Visuals, Cosmetics, PvP, Animations, Audio, Performance, Controls, World, Profiles e Advanced.
  - As opções do Minecraft (vídeo, som, chat, skin, mouse, GUI scale e outras) ficam junto com os módulos do 1227.
  - Busca em todos os módulos; cada módulo abre a sua página de opções.
- **Death screen e Disconnected (com Reconnect):** telas próprias.
- **Outras telas do Minecraft com o visual do 1227:** Connecting, Loading terrain e as confirmações.
- **Screenshot manager:** grade de miniaturas, visualizar, abrir, copiar a imagem, excluir e navegar com as setas.

**Animação de abertura** (Settings › Interface › Opening animation; design próprio):
- **Press to enter** (padrão): as faíscas montam o símbolo sobre um fundo de fumaça e aparece "Press any key to enter". Ao apertar uma tecla ou clicar, o símbolo gira, solta faíscas e voa para o canto do menu enquanto os botões entram;
- **Converge:** centenas de faíscas voam em curva e montam o símbolo do 1227, seguidas de uma onda, de um brilho que atravessa o símbolo e do nome digitado letra por letra;
- **Glitch:** o símbolo chega com separação RGB, fatias deslocadas e cintilação, e o nome se embaralha até ficar certo;
- **Minimal:** aparece suave com um brilho atravessando.
- No fim, o símbolo voa até o canto do menu enquanto os botões entram.
- Toca só quando o jogo abre ou toda vez que o menu abrir (você escolhe). Clique ou tecla pula a animação, e "Preview" mostra de novo.

**Cosméticos novos** (Cosmetics › Halo):
- **Comet:** núcleo brilhante acima da cabeça com uma cauda longa que flui e balança quando você anda ou vira. Cores Blue, Red, Violet, Gold ou as suas, e cauda com comprimento ajustável;
- **Thorn Crown:** coroa escura de espinhos com as pontas na sua cor;
- **Comet + Crown:** os dois juntos;
- **Orbiting Badges:** medalhas com o símbolo do 1227 girando em volta da cintura.

**Seu personagem no menu principal** (Settings › Interface):
- Com a sua skin, carregada pelo próprio Minecraft a partir da sua conta.
- Depois da abertura, ele entra andando pela direita, para, vira de frente e passa a acompanhar o mouse com a cabeça, respirando.
- Se o Halo estiver ligado com Comet ou Thorn Crown, o personagem usa o cosmético.
- É desenhado só a partir da skin, sem mundo nem entidade falsa, então outros mods não são afetados.
- "Character walks in" desligado faz ele já aparecer parado.

**Aim Helper refeito** (Combat): agora marca o próprio alvo, como no vídeo do MoonDLC.
- **Marcador:** anel que sobe e desce pelo corpo do alvo, ponto de referência (mais perto da mira, peito ou cabeça), anel + ponto, ou cantoneiras.
- **Card ao lado do alvo:** rosto, nome, distância e anel de vida.
- **Marcas de acerto:** um X onde cada golpe pegou.
- Só aparece no alvo que você está vendo, nunca através de paredes, e não mexe na câmera nem mira por você.
- O painel antigo continua, com o nome "Target Info".

**Opções novas de client:**
- **Fog:** sem neblina, leve, vanilla ou densa; água e lava limpas; cor de neblina própria (dá o ar verde do vídeo).
- **Block Overlay:** cor, espessura, arco-íris e preenchimento do contorno do bloco.
- **Hit Particles:** multiplicador das partículas de acerto, críticos e sharpness sempre visíveis.
- **Reach Display:** distância do último golpe.
- **Título da janela:** personalizável em Settings › Interface.
- **Kill Effect "Pixel Burst":** cubinhos que explodem, caem e quicam no chão.

**Etapa 8, menus novos:**
- **Sky gallery:**
  - os 58 céus em miniaturas animadas, desenhadas com as mesmas partes do céu real (degradê, estrelas, aurora, nebulosa, galáxia, sol ou lua, grade);
  - coleções Night, Sunset, Space, Aurora e Neon, favoritos e busca;
  - opções do céu ao lado. No mundo, o céu muda atrás da janela.
  - Abre em Settings › World e pelo atalho Skies da pausa.
- **Music:** o mesmo fundo dos outros menus, e a engrenagem abre Settings › Audio (Discord e opções de música).
- **Weapon editor e Cosmetics** (etapa 5), agora também na pausa.

**Etapa 12, testes, otimização e instalador:**
- **Testes automáticos (JUnit, rodam no `gradle build` do GitHub Actions):**
  - configurações (limites, passos, ciclos, cores, JSON com valores ruins);
  - links do Spotify e do YouTube (inclusive tentativas de link malicioso);
  - nomes de músicas, os 58 céus, leitura de campos por tipo e nomes de perfis seguros.
  - Os testes acharam um erro real: o texto das configurações podia passar do limite quando vinha de fora do campo de texto. Corrigido.
- **Otimização:** as páginas Performance e Profiles e o tema da tela de carregamento liam arquivos do disco a cada frame; agora usam cache (relido só quando o arquivo muda ou a cada 1 s).
- **Instalador dentro do jar:** dois cliques no `1227-<versão>.jar` abrem o instalador. Ele:
  - acha a pasta do Minecraft;
  - confere se o Forge 1.8.9 está instalado (e abre a página do Forge se não estiver);
  - copia o mod para `mods` e move as versões antigas do 1227 para `mods/1227-old`, sem apagar nada.
  - Também funciona pela linha de comando: `java -jar 1227.jar --install [pasta]`.
  - Na pasta `mods`, o mesmo jar continua funcionando como mod normal.
- **Fabric:** cancelado a pedido; o 1227 é só Forge.

**Etapa 5, armas, cosméticos e efeitos de entrada:**
- **Cosmetics (tela nova):**
  - seu personagem em 3D com o que está ligado: Halo (China Hat, anel, Thorn Crown, Comet, orbes), Wings e Energy Shell;
  - gira sozinho ou arrastando com o mouse;
  - ao lado, a lista de cosméticos para ligar e ajustar, com a prévia mudando na hora.
  - Abre pelo menu principal, pela pausa e por Settings › Cosmetics.
- **Weapon editor (tela nova):**
  - a espada em 3D girando (arraste para virar);
  - grade com os 18 modelos, mais acabamento, cores, brilho, comprimento, espessura, largura, tamanho e mãos;
  - a butterfly abre e fecha na prévia.
  - Abre pela pausa (Weapons), pela tela de cosméticos e por Settings › Visuals.
- **Arrival Effects (Movement):**
  - efeito quando um jogador aparece, sai ou teleporta (nos dois pontos), e também para você ao entrar, renascer ou teleportar;
  - estilos Beam, Portal, Smoke, Pixels e Rift;
  - limite de efeitos por tick para não pesar quando muita gente carrega de uma vez.

**Etapa 4, Wet World** (World): na chuva, poças se formam aos poucos no chão aberto (e secam depois), refletem o céu (mais forte olhando de lado) e as gotas fazem ondinhas no chão e nas poças.

**Fundo "Smoke"** no menu: névoa cinza suave.

**Performance:**
- **Presets Low End, Balanced, High FPS e Visual Quality:** mudam opções reais do Minecraft (distância, gráficos, iluminação suave, nuvens, partículas, sombras, VBO, FPS máximo e VSync) e os limites do 1227. Cada um pode ser salvo com os seus valores.
- **Limites novos:** distância de entidades (jogadores só se você escolher), limite e distância das partículas do Minecraft, e FPS reduzido quando o jogo está em segundo plano.
- **Benchmark de 30 ou 60 s:** FPS médio, 1% low e pior frame, salvos em `config/1227/benchmarks.json` para comparar antes e depois. Nenhum ganho é prometido sem medir.

**Perfis:**
- perfis com nome: salvar, carregar, sobrescrever e excluir;
- copiar e colar a configuração pela área de transferência;
- restaurar os backups automáticos.

**Outros:**
- **Advanced:** tela de carregamento do Forge com as cores do 1227 (pelo `splash.properties` do próprio Forge, com restauração), pastas, reset geral com confirmação.
- **Sistema visual único** (cores, fontes, ícones, botões, sliders, toggles, campos, tooltips e notificações) usado por todas as telas novas.

## Mudanças na v1.17.0
- **Materiais animados para cosméticos** (shader próprio, `vfx/MaterialShader`): Plasma, Aurora, Galaxy, Fire, Electric, Hologram, Rainbow, Iridescent, Lava, Frost e Void. Sem suporte a shader na placa de vídeo, os cosméticos usam o degradê normal.
- **China Hat** (Halo › Style "China Hat"):
  - opção "Material" e cinco formatos: Cone, Bell (aba larga), Spiked (pontas), Two-tier (dois andares) e Flat disc;
  - borda brilhante e brilho nas bordas ajustáveis.
  - O Angel Halo também pode usar um material (vira um anel 3D).
- **Wings:** opção "Material" em todos os estilos.
- **Energy Shell (novo, Cosmetics):** casca de energia em volta do corpo que brilha nas bordas, anéis em órbita, os dois juntos ou um anel de Saturno. Usa os mesmos materiais.
- **Spacing Circle (novo, Combat):**
  - anel no chão com o raio da distância de combo (padrão 3 m), em quatro estilos (Solid, Dashed, Pulse e Glow);
  - mostra a distância dos seus olhos até a hitbox do oponente embaixo da mira e marca o chão embaixo dele;
  - a cor muda quando o oponente está dentro, perto ou fora do raio.
  - O oponente é o seu alvo atual ou o jogador mais perto que você está vendo (nunca através de paredes). Só informa: não mira, não move e não muda o alcance.
- **W-Tap Indicator (novo HUD):**
  - nota de cada golpe: Perfect (reset de 1 a 2 ticks), Good (3 a 5), Slow (6 ou mais), No reset ou No sprint;
  - quantos ticks durou o reset e quanto tempo depois do golpe ele começou;
  - linha do tempo do sprint com os golpes marcados e a % de golpes com sprint na sessão.
  - Só observa as suas teclas e o seu sprint; não aperta nada.
- **Item Physics (novo, Ambience):** itens no chão ficam deitados num ângulo aleatório e blocos apoiados no chão; enquanto caem, giram. Só o desenho muda (a posição e a coleta continuam iguais). Com o módulo desligado, os itens são desenhados exatamente como no vanilla.

## Mudanças na v1.16.0
- **Discord Presence:** o seu perfil mostra "Jogando 1227Visuals", com o servidor (ou "Singleplayer") e o tempo de jogo, pelo pipe local oficial do Discord (sem token e sem acesso à conta). Funciona no Windows.
  Configuração única:
  1. Em https://discord.com/developers/applications, clique em **New Application** e use o nome **1227Visuals** (é esse nome que aparece em "Jogando").
  2. Copie o **Application ID**.
  3. No 1227, abra Music › Discord Presence, cole o ID e ative o módulo.
- **Music Player** (categoria Music; tecla M, configurável):
  - **Músicas locais:** arquivos OGG e WAV em `config/1227-music`. Subpastas viram álbuns, o nome "Artista - Título.ogg" vira o título e um `cover.png` na pasta vira a capa.
  - **Recursos:** busca, fila, histórico, anterior/play/próxima, barra de progresso com avanço, volume, aleatório e repetir (todas ou uma).
  - **Atalhos:** abrir o player, play/pause, próxima e anterior.
  - **Spotify e YouTube:** cole o link da playlist nas configurações. O botão abre a playlist no app do Spotify ou no navegador, onde ela toca com a sua conta. O 1227 mostra o que está tocando (pelo título da janela), controla com as teclas de mídia e mostra o nome e a capa da playlist (oEmbed público, sem login). Nada é baixado.
  - **HUD "Music" (mini player):** capa, título, artista e progresso.
- **Configurações de texto:** novo campo de texto no menu (aceita Ctrl+V), usado nos links e no ID do Discord.

## Mudanças na v1.15.0
- **Plano do 1227 Client:** auditoria do jar 1.14.0 e arquitetura em `docs/PLAN-CLIENT.md`.
- **Céus elétricos (camada GLSL "Electric Sky"):** Electric Cyan, Electric Gold, Electric Red, Electric Violet e Energy Blue.
- **Auroras em cortina (camada GLSL "Aurora Curtains"):** Green Aurora, Purple Aurora e Blue Aurora. São 58 céus no total.
- **Picture Sky:** use as suas imagens (panoramas PNG/JPG, de preferência 2:1) como céu, colocando-as em `config/1227-skies`. Tem rotação lenta e a opção de manter os efeitos do céu por cima.
- **Pearl Helper:** trajetória da ender pearl com a física do 1.8.9 (gravidade 0,03, arrasto 0,99, ou 0,8 na água), marcador no bloco onde ela cai e distância e tempo de voo. Opcionalmente também para bolas de neve e ovos. Só visual.
- **Aim Helper (HUD informativo):** distância, velocidade e estado (no chão, pulando ou caindo) do jogador na mira ou do seu alvo. Não mexe na mira.
- **Sem servidor próprio:** a API e o site foram removidos. As versões são publicadas só pelas Releases do GitHub.

## Mudanças na v1.14.0
- **Launcher removido** do projeto (pasta `launcher/` e o workflow dele). O 1227 é distribuído só como mod.
- **Block Wave** saiu do Shockwave e virou um estilo de **Jump Effects** (pulo e/ou aterrissagem): os blocos do chão sobem como cópias translúcidas numa onda.
- **Afterimage (novo):** cópias-fantasma do jogador deixadas nas últimas posições, cada uma com a pose que ele tinha ali, sumindo aos poucos. Cor única, degradê ou arco-íris; quantidade, espaçamento, duração e opacidade ajustáveis. Funciona em você e, se quiser, no alvo ou em todos.
- **Player Glow:** estilo "Outline" (contorno nítido em volta do jogador) ou "Glow + Outline", com espessura ajustável. O contorno respeita paredes.
- **Item Glow:** estilo "Outline" (contorno que segue o formato do item segurado), "Glow + Outline", "Aura" ou "Aura + Outline" (desde a 1.27.2).
- **Ambient Particles:** luzes voando com rastro: Shooting Stars (retas), Wisps (curvas suaves), Darting Sparks (viradas bruscas) e Flyers Mix.
- **Hit Color (novo):** tinge o jogador ou mob atingido com a sua cor durante o piscar de dano (por cima do vermelho do vanilla).
- **Halo:** estilo China Hat (chapéu cônico translúcido que acompanha a cabeça, com cores girando).

## Mudanças na v1.13.0
- **Scoreboard (HUD):** a barra lateral vira um elemento de HUD que dá para mover e redimensionar, com opções para esconder os números vermelhos, título, sombra, espaçamento e o fundo do HUD. Mostra exatamente o que o servidor envia.
- **Tab List:** painel limpo com a cabeça dos jogadores, ping em ms colorido (ou barras), você em destaque, cabeçalho e rodapé do servidor e a mesma ordem do vanilla.
- **Boss Bar:** barra fina com a cor de destaque, roxa clássica ou por vida, porcentagem opcional, altura, largura e escala do texto ajustáveis, ou esconder por completo.
- **Hit Delay (HUD):** tempo desde o seu último hit e o intervalo entre os dois últimos, com barra. Só observa os seus ataques.
- **Projectile Trails:** rastros em flechas, pérolas, bolas de neve, ovos, poções e anzol (estilos Glow, Sparkle, Smoke, Rainbow e Flame), seus ou de todos.

## Mudanças na v1.12.0
- **HUDs novos:** Clock (hora, data e tempo de sessão), Memory (RAM do Java com barra e entidades renderizadas), Server Info (endereço, jogadores no tab e ping), Compass (bússola deslizante com graus) e Session Stats (kills, mortes, K/D, hits e melhor combo).
- **Editor de HUD:**
  - Clique do meio trava ou destrava um elemento (também em "Lock position").
  - Botões Save 1-3 e Load 1-3 guardam layouts; Copy e Paste levam o layout pela área de transferência.
- **Backups do config:** a cada início, uma cópia de `config/1227.json` vai para `config/1227-backups/` (as 5 mais recentes).
- **Performance:** nível Ultra e presets de um clique (Low-end PC, High FPS, Balanced e Visual quality). Os presets mais leves desligam o Motion Blur.
- **Launcher, API e site:** primeira etapa (veja `docs/PROGRESS.md`).

## Mudanças na v1.11.0
- **Facas (Weapon Models):** 6 modelos novos e originais: Karambit (lâmina em gancho com anel), Bayonet, Flip Knife, Huntsman (com dentes no dorso), Skeleton Knife (cabo vazado com anel) e Push Dagger. Agora são 18 modelos.
- **Finishes:** Emerald, Pearl, Sapphire, Crimson, Rose Steel, Ember Fade, Ocean Fade, Midnight, Gold e Toxic. A lâmina faz degradê até a cor da ponta; "Custom" usa as suas cores.
- **Inspect em todos os modelos:** a tecla Inspect (V) gira a arma na mão e a aproxima da câmera. A butterfly continua com o flip.
- **Céus "shader":** nova camada GLSL de nuvens volumétricas (Volumetric Clouds e Storm Clouds), com nuvens que se movem, sombra embaixo e relâmpagos no Storm.
  - Céus novos: Overcast, Silver Sky, Storm Front, Night Overcast, Ember Night (horizonte laranja) e Teal Night (aurora verde). São 50 no total.
  - Com "Shader layer" em Off, cada céu usa a própria camada (as nuvens desses céus); escolhendo outra camada, ela substitui.
- **Shockwave "Block Wave":** os blocos do chão sobem como cópias translúcidas, com a cor de cada bloco, numa onda que se espalha. Só visual: o mundo não muda.

## Mudanças na v1.10.0
- **Weapon Models:**
  - **Mãos no cabo:** a mão (com a textura da sua skin) é desenhada presa ao cabo e acompanha o golpe, a rotação e o tamanho; a Katana e a Holy Claymore ganham a segunda mão. Opções: "Show hands on the grip", "Hand angle", "Second hand angle" e "Hand size". A mão esquerda antiga, que ficava fora do lugar, foi removida.
  - **Golpes:** partem da posição normal da mão, são suaves e voltam ao repouso. Duram 0,42 s só no desenho (o golpe real continua o do Minecraft).
  - **Correções:**
    - A Katana estava sendo desenhada com 25% de opacidade (transparente).
    - Lâminas podiam parecer transparentes por outro efeito deixar a profundidade desligada.
    - O Cleaver ficou mais fino, e "Blade width" não engrossa mais as lâminas largas.
    - Dragon Fang não é mais invertida.
    - Saber e Storm Blade não tremem mais.
    - "Thickness" agora muda só a espessura, não a largura.
- **Liquid Glass no HUD e no Dynamic Island:** o vidro copia a imagem do framebuffer principal do Minecraft. Em clients que desenham o HUD num buffer próprio (como o cache de HUD do Lunar), ele aparecia preto.
- **Vida do alvo:** se o servidor mostra a vida no placar (embaixo do nome ou no tab), o Dynamic Island, o Target HUD e o Damage Numbers usam esse valor.
- **Roda de emotes:** visual limpo, com um disco de vidro, divisórias finas e só a fatia em foco destacada.
- **Shockwave:** 8 estilos (Crystal Dome, Frost Nova, Inferno, Thunder, Void Rift, Sakura, Holy Light e Shatter Ring), com galeria de prévia.
- **Céus:** 14 novos (44 no total).
- **Novo cosmético Wings:** Angel, Demon, Butterfly, Energy e Crystal, batendo as asas (mais rápido no ar).

## Mudanças na v1.9.0
- **Controles do Minecraft:** só a tecla "Open 1227 menu" fica lá; as teclas de cada mod continuam no menu do 1227.
- **Liquid Glass fora do menu:**
  - Todos os HUDs (Keystrokes, Armor, Coords, Info, Potions, Target, Watermark, Held Item, Combo, Movement): fundo "Liquid Glass" (novo padrão).
  - Dynamic Island: "Background style" Liquid Glass / Glass / Solid.
  - Janela de configurações dos mods e roda de emotes.
- **4 estilos de menu novos (11 no total):**
  - Aurora: vidro com luzes de cor se movendo.
  - Gradient: borda com gradiente que corre em volta da janela.
  - Midnight: azul escuro com estrelas piscando.
  - OLED: preto puro com linha de destaque.
- **Accent mode:**
  - Static.
  - Two-tone: alterna entre duas cores.
  - Rainbow.
  - Pulse.
  - Tem velocidade ajustável e vale para menu, HUD e efeitos.
- **HUD:** fundos novos Accent bar, Outline e Gradient.
- **Crosshair:** estilos novos X, Triangle, Brackets e Diamond.

## Mudanças na v1.8.1
- **Teclas nas Configurações do Minecraft:** a tecla de abrir o menu aparece em Opções > Controles, na categoria "1227" (sincronizada com o menu do 1227). As outras teclas ficam só no menu do 1227.
- **Botões do mouse:** o botão do meio e os laterais podem ser usados como tecla (no menu do 1227: clique no campo de tecla e aperte o botão do mouse; ou pelos Controles).
- Botão "Open Minecraft Controls (1227 keys)" no módulo Client; o "Done" volta para o menu do 1227.
- A lista de conflitos de tecla não acusa mais as próprias teclas do 1227 duas vezes.

## Mudanças na v1.8.0
- **Configurações em janela:** clique na engrenagem do card (ou botão direito) para abrir as opções do mod numa janela; clique esquerdo no card liga/desliga. Esc, o X ou clicar fora fecham.
- **Emotes de dança:** 10 danças novas (Shuffle, Robot, Disco, Headbang, Glide, Hype, Breakdance, Swing, Sprinkler, Pump It) numa segunda página da roda. Troque de página pelas abas, rolando o mouse ou com botão direito.
- **Tung Tung Sahur maior:** agora ~2,1x a altura da vítima por padrão, com a opção "Tung Sahur size" (1x–3x) no Kill Effect.
- **Weapon Models:**
  - Rotação X/Y/Z e "Model size", aplicados em volta do cabo.
  - "Blade width" (padrão 1,6x) e Thickness padrão maior: as lâminas finas ficaram mais largas.
  - Detalhe: um friso de luz no centro da lâmina e brilho nos dois fios.
  - **Empunhadura e golpe próprios por espada** ("Hold & swing": Per model / Classic):
    - Katana e Holy Claymore: com as duas mãos e corte horizontal.
    - Cleaver, Obsidian Edge e Rune Greatsword: golpe pesado de cima pra baixo.
    - Void Rapier e Butterfly Knife: estocada.
    - Dragon Fang: pegada invertida.
    - Energy Saber e Storm Blade: arco girando.
    - Twin Fang: corte duplo.
    - Crystal Blade: flutuando.
    - As demais: clássico.

## Mudanças na v1.7.1
- Tecla padrão da roda de emotes trocada de B para "." (ponto), porque vários clients já usam B para emotes.
  Dá para mudar em Animations > Emotes > Emote key (o menu avisa se a tecla estiver em conflito).
