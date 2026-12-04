# Auditoría 2026-12-03

Estado inicial: 242 jars, NeoForge 21.1.219, Sinytra Connector con 4 mods de Fabric, 31 resourcepacks.
El juego arrancaba, pero había redundancias, conflictos de teclas, resourcepacks mal ordenados y poca
progresión RPG.

## Método

1. `scripts/modmeta.py`: lee `neoforge.mods.toml` / `fabric.mod.json` de cada jar (id, versión, deps, rango de MC).
2. `scripts/mr_updates.py`: consulta la API de Modrinth por hash SHA-1 para ver actualizaciones de NeoForge 1.21.1.
3. `scripts/stage.py` + `scripts/plan.example.json`: descarga actualizaciones y altas a una carpeta temporal,
   verificando SHA-512.
4. `scripts/resolve.py`: valida el conjunto final (incluye jar-in-jar) contra dependencias requeridas,
   rangos de versión e incompatibilidades declaradas. Resultado: **0 problemas** con NeoForge 21.1.268
   (salvo los falsos positivos `minecraft [1.21,1.21.1)`, que FML acepta en 1.21.1).
5. `scripts/rp.py`: formato, namespaces y features (CIT, CTM, CEM, celestial) de cada resourcepack.

## Quitados y por qué

| Mod | Motivo |
|---|---|
| Essential | ~130 MB, telemetría y cosméticos; ocupaba las teclas B/G/H/I/R/Z y chocaba con mochila, mapa, imán y veinminer. Ya había causado un crash (`notsoessential`). |
| EasyMagic, Enhanced Enchanting, BEER | Reemplazados por Apothic Enchanting: tres mods tocando la mesa de encantar es una receta de conflictos. |
| AttributeFix | Apothic Attributes ya quita los límites de atributos. |
| Passive Shield | Choca con el parry de Shield Expansion y con Better Combat. |
| Cerulean | Duplicaba Achievement Optimizer (dos mods con mixins sobre advancements). |
| DoesPotatoTick (+Duplicationless) | Congelaba entidades igual que Immersive Optimization y ServerCore; triple capa sobre el mismo tick. |
| RuOK | Optimizador "todo en uno" opaco que se superpone a ModernFix y Sodium. |
| FastAsyncWorldSave, SmoothChunk | C2ME ya hace E/S de chunks asíncrona; tres sistemas sobre el guardado son riesgo de corrupción. |
| Sleep Anytime | Rompe la tensión de las lunas de sangre (Enhanced Celestials). |
| Do a Barrel Roll | Su `config_sync` por red falla al codificarse y desconecta al entrar al mundo. |
| ConnectorExtras | Solo servía de puente para mods de Fabric que ya no están. |
| Twigs (Fabric) | Reemplazado por su build nativa de NeoForge. Celestial se queda en Fabric: la build "NeoForge" 2.0 de Modrinth crashea (accessor con nombres intermediary de Fabric). |

Sinytra Connector + Forgified Fabric API **se mantienen** solo para Continuity (CTM de Excalibur y Clarent) y
Celestial (cielos custom de Excalibur, Clarent y Cubic Sun & Moon). Se probó CIT Resewn vía Connector y **falla** (`ArmorFeatureRendererMixin`), así que los
CIT de Excalibur, Clarent y Beautiful Enchanted Books no tienen efecto en NeoForge 1.21.1 por ahora.

## Agregados

Apotheosis 8.9 (+ Apothic Attributes, Enchanting, Spawners, Patchouli), Gateways to Eternity, Iron's Spells 3.16
(+ Iron's Lib), Curios + Accessories Compat Layer (un solo sistema de slots para Aether/Accessories y Curios),
L_Ender's Cataclysm (+ Lionfish API), Mowzie's Mobs, Twilight Forest 4.8, The Aether 1.5, Born in Chaos,
Enhanced Celestials (+ Data Anchor), When Dungeons Arise, Lootr, Artifacts, Guard Villagers.
En 0.3.0: Paxi (datapacks globales desde `config/paxi`) y Apotheosis Balance Configurator. Ver `docs/BALANCE.md`.

Descartados tras verificarlos: **IDAS** (declara Create, Quark y Supplementaries como obligatorios), **Deeper and Darker**
y **Bosses of Mass Destruction** (no tienen build de NeoForge 1.21.1).

En 0.4.0 (mundo vivo, ver `docs/MUNDO.md`): KubeJS + Rhino, Allomancy, Occultism (+ Modonomicon, SmartBrainLib),
Serene Seasons, Cold Sweat, Comforts, Recruits, Villager Names, Simply Swords (+ Simply Tooltips).
Descartados: **Supplementaries** y **Amendments** (declaran incompatibilidad con Sodium < 0.8.12 y Farmer's Delight < 1.3,
que están fijados), **Epic Fight** (reemplaza el combate de Better Combat) y **Malum** (se superpone con Occultism).
Cold Sweat registra 10 errores `Error parsing config` por biomas de Biomes O' Plenty que ya no existen: son inofensivos.

En 0.5.0: **NVE Arts** (`nve_arts`), mod propio que se compila desde `addon/` (no viene de Modrinth; `stage.py` no
aplica). Antes de copiarlo a `mods/` se corre `resolve.py` sobre una copia de `mods/` con el jar nuevo: 0 problemas
fuera de los falsos positivos de siempre. Depende de Iron's Spells `[1.21.1-3.16,)`: Iron's publica su versión como
`1.21.1-3.16.4`, por eso un rango `[3.16,)` no lo acepta.

## Versiones fijadas a propósito

| Mod | Se queda en | Por qué |
|---|---|---|
| Sodium 0.6.13, Sodium Extra 0.6.0, Reese's Options | estable 0.6 | 0.8 es beta e Iris y MoreCulling requieren 0.6 |
| MoreCulling 1.0.7 | | 1.0.11 declara incompatibilidad con Sodium < 0.8 |
| Farmer's Delight 1.2.11, Chef's Delight 1.0.5 | | 1.3.x puede romper a los 8 addons de Delight |
| JEI 19.27 | | 19.76 exige `mezz_config`, que no está publicado en Modrinth |
| Hybrid Aquatic 1.5.5 | | 1.7.x exige `hapi`, que tampoco está publicado |
| Lili's Lucky Lures 1.1.3 | | 1.1.6 exige Let's Do Foundation |
| Monolib 2.1.0 | | 4.x es un cambio mayor de API para Disenchanting Table y New Slab Variants |
| Polymorph 1.1.0 | | 1.2.0 exige JEI >= 19.52 (dependencia opcional con rango) |
| Vanilla Delight 1.0.5, Ocean's Delight 1.0.3 | | 1.0.6 / 1.0.4 usan clases de Farmer's Delight 1.3 (`NoClassDefFoundError`) aunque declaran 1.2 |
| Iris 1.8.12 | | 1.8.14 rompe el mixin de Iris de Accelerated Rendering 1.0.8 |
| Athena 4.0.2 | | 4.0.6 rompe un mixin de AllTheLeaks |
| Easy NPC 6.11 | | el bundle 6.11 exige `[6.11,7.0)` |
| ScalableLux 0.1.0.1, Flerovium 1.0.17 | | las nuevas son alpha/beta y no hay ganancia clara |

## Resourcepacks

- `mobs-refreshed-fa` estaba **debajo** de Fresh Animations, así que FA lo pisaba. Corregido.
- EFA (Excalibur x Fresh Animations) va arriba de todo.
- EFA × mobs-refreshed-fa: 11 mobs quedaban con el modelo de un pack y la textura del otro (tamaños de textura
  distintos). Se detectó comparando `textureSize` de cada `.jem` ganador con la textura ganadora, incluidas las
  variantes aleatorias de ETF; lo corrige *NVE Mob Fix* (`scripts/build_mob_fix.py`). Verificado en el juego.
- Faroles (vanilla y Chipped) sin textura de partícula: arreglado en `config/paxi/resourcepacks/nve_assets`.
- Better Leaves (4.580 archivos, la mayoría de mods no instalados) y Simple Grass Flowers metían texturas vanilla
  encima de Excalibur e inflaban el atlas de bloques.
- Fresh Moves: animaciones CEM del jugador que pelean con playerAnimator (Better Combat, Eating Animation).

## Pendiente

- Evaluar Enhanced Celestials 2 (soporte nativo de shaders), anunciado dentro del juego.
- Escribir la cadena de quests de FTB Quests siguiendo la ruta del README.
- Ajustar los multiplicadores de `docs/BALANCE.md` (Apotheosis 60 %, vida 50 %) después de jugar unas horas.
