# 1227 Design System

Every 1227 client screen uses the same tokens and components: main menu, pause, servers, worlds, settings, profiles and screenshots. The code lives in `client/ui/`: `DS` (tokens), `Ui` (components), `Glyph` (icons), `UiScreen` (base screen) and `Img` (images).

## Colours
| Token | Value | Use |
|---|---|---|
| BG | `#0B0C11` | Screen background |
| SURFACE / SURFACE_2 / SURFACE_3 | `#12141B` / `#181B24` / `#20232E` | Cards, rows, hover |
| LINE / LINE_STRONG | white 9% / 17% | Borders, dividers |
| TEXT / MUTED / FAINT | `#ECEEF4` / `#9AA0AE` / `#646978` | Text, secondary text, captions |
| Accent | Settings › Interface › Accent color (default `#8B5CFF`) | Primary buttons, selection, toggles |
| GOOD / WARN / BAD | `#3DDC97` / `#FFC24A` / `#FF6B6B` | Status (ping, results, delete) |

## Type
The font is Poppins (the mod's bundled TTF, smooth at any GUI scale):

| Size | Factor | Use |
|---|---|---|
| Small | 0.82 | Descriptions, metadata |
| Body | 1.0 | Default |
| Label | 1.1 | Card titles |
| Title | 1.55 | Screen titles |
| Display | 2.6 | Death screen |

Captions are small, upper case and FAINT.

## Shape and space
- **Corner radius:** 4 for fields and pills, 6 for buttons and rows, 10 for cards and windows.
- **Spacing:** 4, 8, 12, 16 and 24 GUI units.
- **Button height:** 22. **Row height:** 24, or 30 when the row has a description.

## Components (`Ui`)
- **Buttons:** Primary (accent), Secondary (surface with border), Ghost (no fill until hover) and Danger (red text, red on hover). They can carry a glyph.
- **Small controls:**
  - Toggle: a 24 x 13 switch;
  - Slider: a 3-unit track with a knob;
  - Knob: drawn on colour bars;
  - Cycle: left click for the next value, right click for the previous;
  - Text field: Ctrl+V pastes, Enter or Esc confirms;
  - Icon button: shows a tooltip;
  - Pill: a status label.
- **Containers and feedback:** scroll areas (wheel, smooth, thin bar), tooltip, toast, card and glass card, spinner.
- **Destructive actions:** they ask for a second click within 3 seconds ("Click again") instead of opening another screen.

## Motion
- Hover and selection animate with an exponential ease (rate 14 per second).
- Screens fade in over 0.22 s, and lists appear with a short stagger.
- Nothing bounces or glows without a reason.

## Rules
- One accent colour, no gradients on controls, borders at most 0.6 units.
- Text from servers (MOTD, disconnect messages) keeps Minecraft's font so its colour codes still show.
- Every 1227 screen keeps a way to reach the original Minecraft screen (eye icon or "Classic ..." button).

## 1.28: Graphite, grid and HUD
- **Graphite** is the default menu style: a dark, nearly opaque charcoal window (blur behind it), cards a step lighter with a 1-unit white 8% border. A card that is on gets a brighter border, a faint accent wash on top, a check mark and a bold name.
- **Module grid:** two columns of 40-unit cards (name, description, switch). Star, gear and key bind fade in on hover; a bound key always shows. Client › Module layout switches back to the list.
- **HUD:** dark solid plates (72%) and the smooth typeface by default (Interface › HUD font). Segmented plates (Watermark "Split", Info Bar "Segmented") separate values with thin 18% white dividers: numbers bold, units small and quiet.
- **Module List:** rows sorted longest first, glued to the nearest screen edge, accent bar on the outer edge, slide and fade in/out.
- **Positions** are fractions of the free space, so anything touching an edge keeps touching it at every resolution and GUI scale.
- **Small screens:** 1227 screens lay out in at least 480x300 GUI units and are drawn scaled down when the real space is smaller.

## 1.28.1: HUD editor dock
- The editor shows only the HUD and one dock at the bottom: **Elements** (count badge), **Layouts**, **Style** | **Undo**, **?**, **Done**. Menus open above their button on click and close with Esc or a click elsewhere; the dock hides while an element moves.
