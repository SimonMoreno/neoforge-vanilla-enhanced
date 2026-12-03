# Changelog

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
