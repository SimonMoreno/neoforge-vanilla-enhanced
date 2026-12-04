# Changelog

## [0.3.1] - 2026-12-03: texturas de mobs
- Nuevo `scripts/build_mob_fix.py`: genera *NVE Mob Fix* (va entre mobs-refreshed-fa y Freshly Modded) con el par
  modelo + textura de Excalibur/Fresh Animations para esqueleto, stray, esqueleto wither, ghast, enderman, endermite,
  silverfish, hoglin, zoglin, strider y las calaveras. Antes el esqueleto se veía sin cuerpo y otros con la piel corrida.
- Faroles vanilla y de Chipped con textura de partícula (antes, partículas de textura faltante al romperlos).
- El resourcepack global de Paxi pasa de `nve_lang` a `nve_assets` (textos + arreglos de modelos).

## [0.3.0] - 2026-12-03: balance, progresión no lineal y mundo
- Tiers de Apotheosis no lineales: Ascent, Summit y Pinnacle se desbloquean con cualquier jefe de una lista
  (Twilight, Mowzie's, Iron's, Aether, Born in Chaos, Cataclysm, vanilla). Datapack global vía Paxi.
- Apotheosis Balance Configurator: afijos y gemas al 60 %, vida extra al 50 % de eso.
- Topes de Apothic Enchanting: Filo/Poder VII, Protección VI, Botín/Fortuna/Señuelo V, entre otros.
- Spice of Life: +6 corazones a lo largo de 75 comidas (antes +10 con 25).
- Lunas de sangre más raras y con menos picos de entidades, pero con más XP.
- Estructuras: spread global 1,3 (antes 2,5); jefes, mazmorras, Aether, Twilight y pueblos en 1,0; relleno en 1,6.
- Biomas: regiones de TerraBlender más grandes y más peso para Terralith.
- Rendimiento: ServerCore dinámico (solo tick de chunks y tope de mobs), tope de cría, aldeanos encerrados;
  jefes excluidos del culling de ticks de Immersive Optimization y EntityCulling; distancia de entidades al 200 %.
- Nuevos mods: Paxi 5.1.3, Apotheosis Balance Configurator 2.1.0. Detalle en `docs/BALANCE.md`.

## [0.2.1] - 2026-12-03: primer arranque verificado
- Probado en el juego: arranca en ~75 s, crea un mundo nuevo y entra sin desconexiones.
- Quitado Do a Barrel Roll (desconectaba al entrar al mundo).
- Pins: Vanilla Delight 1.0.5, Ocean's Delight 1.0.3, Iris 1.8.12, Athena 4.0.2.
- Esquema de teclas sin conflictos (`docs/KEYBINDS.md`); Tab, `/` y L vuelven a estar asignadas.

## [0.2.0] - 2026-12-03: auditoría y capa RPG
- Capa RPG: Apotheosis, Iron's Spells, Cataclysm, Mowzie's, Twilight Forest, Aether, Born in Chaos,
  Enhanced Celestials, When Dungeons Arise, Lootr, Artifacts, Guard Villagers.
- 85 mods actualizados con versiones verificadas por hash; 15 quitados por redundancia o conflicto.
- Twigs nativo de NeoForge; Celestial sigue en Fabric (la build NeoForge 2.0 crashea). CIT Resewn descartado (sus mixins fallan bajo Connector).
- Polymorph fijado en 1.1.0 (1.2.0 pide JEI >= 19.52).
- `resolve.py` ahora también valida rangos de dependencias opcionales.
- Resourcepacks reordenados; Complementary r5.10.1 + Euphoria Patches 1.11.3.
- JVM: ZGC generacional, 12 GB fijos.
- Sparse Structures: spread 2.5 global, pueblos 1.5.
- Requiere NeoForge >= 21.1.265.

## [0.1.0] - estado previo
- 242 mods, NeoForge 21.1.219 (commit `Baseline`).
