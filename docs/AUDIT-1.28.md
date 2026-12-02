# Auditoria v1.28.0

Testado de verdade: build com Gradle 2.14.1 + Java 8 (62 testes passam) e o cliente de desenvolvimento do Forge 1.8.9 rodando com o mod numa tela virtual (Xvfb + Mesa, renderização por software, 1280x720 e 960x540), num mundo plano criativo, dirigido por xdotool e conferido por capturas de tela.

## Defeitos confirmados (corrigidos)
| # | Achado | Evidência | Correção |
|---|---|---|---|
| 1 | Testes falhavam em máquinas sem locale UTF-8 | `compileTestJava` usava o charset da plataforma; `LyricsTest` falhou aqui | `tasks.withType(JavaCompile)` com UTF-8 |
| 2 | Elementos do HUD encostados na borda direita/inferior se afastavam dela ao mudar resolução/escala ou ao crescer de largura | posição guardada como fração da tela do canto superior esquerdo | posição como fração do espaço livre (formato de config 4, migração automática) |
| 3 | Menu principal e de pausa cortados em 1080p/720p com GUI Auto | captura: botão Mods sobre o rodapé, ícones de baixo fora da tela, atalhos da pausa cortados | `UiScreen` desenha num espaço virtual mínimo de 480x300 e reduz a escala |
| 4 | Texto do cartão de perfil vazava do cartão | captura no menu principal | `Gfx.trim` |
| 5 | "Settings" ficava sob o rodapé do jogador na barra lateral do menu | captura | linhas de 19 unidades |
| 6 | Chips do editor de HUD cobriam ~40% da tela (topo), escondendo elementos | captura no editor | gaveta recolhível "Elements" |
| 7 | Barras e ajuda do editor saíam da tela em telas estreitas | largura fixa de ~400 unidades e uma linha de ajuda de ~600 | barra escalonada + ajuda quebrada em linhas |
| 8 | Jump Effect nascia ~0,42 bloco acima do chão | o tick que sai do chão já moveu o jogador | usa `prevPos*` |
| 9 | Magic Circle / Rune Circle flutuavam quando o alvo pulava | desenhados na altura dos pés | `AuraLibrary.floorY` (chão até 3 blocos abaixo) |
| 10 | "✓" saía como quadrado | Poppins não tem o glifo | desenhado como vetor (`Gfx.check`) |

## Performance (corrigido)
- `TtfFont.get` criava uma String por chamada de texto (menu e HUD): agora tabela direta sem alocação; limite do cache 24 → 64 para não reconstruir atlas todo frame com menu + HUD.
- Motion Blur: 2 `FloatBuffer` diretos por frame → reutilizados; com a câmera parada (modo Dynamic) não faz mais cópias de tela inteira.
- `Silhouette` (Player Glow, Afterimage, Hit Color): 1 buffer direto por entidade por frame → reutilizado.
- Watermark: `Date` + formatação por frame → uma vez por minuto; Info Bar sem arrays/`String.format` por frame.

## Revisado e mantido
- `ParticleSystem`, `ShockwaveSystem`, `Lines`, `Arcs`, `BodyFx`: já saem cedo quando não há nada vivo.
- Módulos desligados saem do barramento de eventos do Forge (`Module.setEnabled`).
- Decalques de chão já têm deslocamento contra z-fighting.

## Não verificado aqui
- Aparência na sua GPU real e com shaders (OptiFine), desempenho real (a renderização por software roda a ~20 FPS), sons (assets de som não baixados).
- Weapon Effects, Dynamic Skies e Ambience: código revisado, não exercitados no teste.

# v1.28.1

## Motion Blur
- Novo modo **Directional** (padrão): blur por pixel feito num shader GLSL 1.20. O raio de visão de cada pixel é girado de volta pela rotação da câmera durante um tempo de exposição fixo (Intensidade 1 = 1/30 s), e a imagem é amostrada ao longo desse caminho. É exato para rotação em qualquer profundidade, igual em qualquer FPS, nítido com a câmera parada e sem rastros fantasmas.
- Mão e item em primeira pessoa ficam nítidos: quando o HUD é desenhado, o depth buffer só contém a mão (o do mundo já foi limpo); uma cópia dele vira máscara. Se o driver recusar a cópia, a máscara é desligada e o motivo vai para o log.
- Zoom blur opcional em movimento rápido para frente; Qualidade escolhe 6, 10, 16 ou 24 amostras.
- **Frame blend** continua disponível (o visual antigo). Config formato 5: o antigo "Mode" Dynamic/Constant vira "Trigger".
- Testado no cliente de dev: giro horizontal e vertical borram na direção certa (com perspectiva), mão e HUD nítidos, imagem parada nítida, sem erros de GL. Testes de unidade da matriz de reprojeção.

## Editor de HUD
- As 3 barras inferiores (~21 botões) e as 2 linhas de ajuda viraram um dock com 6 botões: Elements, Layouts, Style, Undo, ? e Done. Cada um abre um menu acima dele só quando é clicado; Esc ou um clique fora fecham. O dock some enquanto um elemento é arrastado ou redimensionado.

## Outros
- O HUD e a Dynamic Island não são mais desenhados atrás das telas cheias do 1227 (pausa, configurações, morte), onde colidiam com títulos e cartões.
- Module List: utilitários (Zoom, Emotes, 1227 Link, Gameplay, PvP, Hit Sounds, Music) ficam de fora por padrão ("Include utilities" os mostra).
- Placas sólidas do HUD e linhas da Module List ganharam um contorno sutil: continuam legíveis à noite e em cavernas.
- Menu principal: o personagem não cobre mais o rodapé.
- `Gfx.guiScale()`: a escala da GUI com cache (antes, um `ScaledResolution` novo a cada scissor e painel de vidro); teste compara com a regra do Minecraft.
