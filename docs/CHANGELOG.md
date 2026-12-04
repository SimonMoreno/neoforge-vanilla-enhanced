# Changelog

## [0.5.0] - 2026-12-04: las Seis Escuelas
- Nuevo mod propio **NVE Arts** (`addon/`, se compila con Gradle y no se versiona el jar): 58 hechizos de
  *Mushoku Tensei* para Iron's Spells con nombres de la novela y cantos originales. Bala de Fuego, Llama del Éxodo,
  Bola de Agua, Cumulonimbo, Cero Absoluto, Relámpago, Cañón de Piedra, Fortaleza de Tierra, Tornado,
  Curación Radiante, Barrera de Confinamiento, Perturbar Magia y el resto (tabla en `docs/ARTES.md`).
- Escuelas nuevas **Tierra** y **Viento** (atributos, tipos de daño, focos, pergaminos, anillos y tratados);
  el hielo de Iron's pasa a ser **Agua** (Hidromancia) y la Tormenta es su rama.
- Leyes de la magia: canto audible con círculo mágico o silencio (−35 % de tiempo) desde Avanzado o con el
  *Tratado del lanzamiento sin palabras*; forma Normal/Concentrada/Expandida (tecla `-`); el recipiente de maná
  crece al vaciarlo, más cuanto antes; reacciones mixtas sobre *Empapado*; materia conjurada que se desmorona
  salvo en silencio; *Perturbar Magia* y *Maná perturbado*.
- Saberes: 10 escuelas, tratados de Tierra y Viento, cofres temáticos (desiertos y minas → Tierra; torres y cielo →
  Viento; naufragios → Agua), el Tratado sin palabras en bibliotecas y cámaras del tesoro, jefes con escuela nueva
  (Ferrous Wroughtnaut, Slider, Sculptor y Ancient Remnant → Tierra; Valkyrie Queen y Scylla → Viento; Leviathan → Agua)
  y seis capítulos nuevos en *Lore of the World*.
- 265 jars.

## [0.4.0] - 2026-12-04: mundo vivo y Saberes
- **Saberes** (KubeJS): la magia de Iron's se comprende, no se sube de nivel. Cinco rangos por escuela
  (Principiante → Rey) que se ganan leyendo tratados y practicando; el rango limita el nivel de los hechizos
  lanzados desde libro o espada imbuida. Los pergaminos los recita cualquiera y enseñan el doble.
- 32 tratados (8 escuelas × 4 rangos) en 253 tablas de cofres según el lugar y su temática; los jefes enseñan su
  escuela (Avanzado, Santo, Rey) y los magos errantes la básica.
- Bestiario: conocer a una especie (10/40/120 muertes) da ±5 % por nivel contra ella. Comando `/saber`.
- Libro *Lore of the World* (Patchouli, inglés y español) y árbol de logros por escuela. Diseño en `docs/MUNDO.md`.
- Nuevos mods: KubeJS 2101.7.2 (+ Rhino), Allomancy 5.1.0, Occultism 1.227.0 (+ Modonomicon, SmartBrainLib),
  Serene Seasons 10.1.0.9, Cold Sweat 2.4.5, Comforts 9.0.5, Recruits 1.15.2, Villager Names 9.0,
  Simply Swords 1.70.2 (+ Simply Tooltips). 264 jars.
- Allomancy: un metal al nacer; Lerasium solo en cámaras de tesoro. Estaciones de 18 días; Cold Sweat con un día
  de gracia y temperatura más lenta; Recruits con topes de 24 reclutas y sin reemplazar a los gólems.
- Teclas nuevas sin conflictos: Allomancy en Bloq Mayús, órdenes de Recruits en P (ver `docs/KEYBINDS.md`).
- Se ocultan el aviso de Enhanced Celestials 2 al entrar al mundo y el mensaje de bienvenida de Terralith.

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
