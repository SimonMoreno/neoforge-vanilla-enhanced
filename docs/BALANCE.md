# Balance, progresión y mundo

Objetivo: siempre hay una meta más alta, pero ningún sistema por sí solo deja al jugador "dios".
Cada mod grande escala algo distinto (equipo, magia, comida, encantamientos), así que el balance se
hace **recortando los techos de cada sistema**, no los pisos: el juego temprano sigue siendo generoso.

## Progresión no lineal (tiers de mundo de Apotheosis)

Apotheosis 8 tiene cinco tiers de mundo: Haven, Frontier, Ascent, Summit y Pinnacle. Cada tier sube la vida,
el daño y la armadura de los monstruos y mejora el botín. Por defecto se desbloquean con
equipo de cierta rareza **más un jefe fijo** (invasor, Wither, Dragón). El datapack
`config/paxi/datapacks/nve_balance` cambia ese jefe fijo por **cualquier jefe de una lista**, así cada partida
elige su camino:

| Tier | Equipo completo | Y vencer a cualquiera de… |
|---|---|---|
| Frontier | Común | (sin jefe, como en Apotheosis) |
| Ascent | Poco común | un invasor de Apotheosis, Naga, Liche, Minoshroom (TF), Ferrous Wroughtnaut, Umvuthi (Mowzie's), Rey Muerto (Iron's), Slider (Aether), Lord Pumpkinhead, Krampus, Lifestealer (Born in Chaos) |
| Summit | Raro | Wither, Guardián Anciano, Hidra, Caballero Fantasma, Ur-Ghast, Alpha Yeti (TF), Frostmaw, Sculptor (Mowzie's), Reina Valquiria (Aether), Tyros (Iron's), Monstruosidad de Netherita, Guardián del End (Cataclysm) |
| Pinnacle | Épico | Dragón del End, Reina de las Nieves (TF), Espíritu Solar (Aether), Ignis, Leviatán, Heraldo, Remanente Ancestral, Maledictus, Scylla (Cataclysm) |

Las listas son tags (`data/nve/tags/entity_type/*_bosses.json`) con entradas `required: false`: si se quita un mod,
el datapack sigue cargando. Los textos del logro (y algunos arreglos de modelos) están en `config/paxi/resourcepacks/nve_assets`.
El cambio manual de tier (Ctrl+T) sigue activo: subir de tier es una decisión del jugador.

## Poder del jugador

| Sistema | Antes | Ahora | Por qué |
|---|---|---|---|
| Afijos y gemas de Apotheosis | 100 % | **60 %** (Apotheosis Balance Configurator) | Apotheosis es el mod más citado como desbalanceado; los packs de "nerf" usan 20 %, que deja el botín sin gracia. 60 % mantiene la emoción de un drop épico. |
| Vida extra de afijos y gemas | 100 % | **50 %** del valor ya reducido | La vida se apila con Spice of Life y artefactos: es el atributo que más rompe la dificultad de los jefes. |
| Encantamientos de Apothic Enchanting | Filo IX, Protección VIII, Botín VIII, Fortuna VIII, Caída de pluma XI | Filo VII, Poder VII, Protección VI, otras protecciones VII, Botín V, Fortuna V, Señuelo V, Aspecto ígneo III | Los niveles altos siguen existiendo (más allá de vanilla), pero Fortuna y Botín VIII rompían la economía, y Señuelo > V deja la pesca en cero segundos. |
| Spice of Life: Carrot | +10 corazones con 25 comidas | +6 corazones a las 8/16/28/40/55/75 comidas | Premia la variedad toda la partida en vez de en la primera hora. |
| Invasores de Apotheosis | cada 3 min | cada 4 min | Siguen apareciendo seguido, pero dejan respirar entre uno y otro. |

Los jefes de Cataclysm ya tienen topes de daño por golpe y por segundo (`damage_cap`, `dps_cap`), así que aguantan
al equipo de Apotheosis sin tocarles la vida.

## Noches peligrosas (Enhanced Celestials)

| Evento | Antes | Ahora |
|---|---|---|
| Luna de sangre | 10 %/noche, cada ≥4 noches, monstruos ×2,25 | 7 %, cada ≥6 noches, ×1,75, XP ×1,25 |
| Súper luna de sangre | 5 %, cada ≥20 noches, ×4,5 | 3 %, cada ≥30 noches, ×2,5, XP ×1,75 |

Con Born in Chaos y Mowzie's, ×4,5 en el tope de monstruos tiraba los FPS y llenaba el mundo de entidades.
Ahora es más raro, se nota igual y paga mejor.

## Magia, clima y estaciones (0.4)

| Ajuste | Valor | Por qué |
|---|---|---|
| Saberes: práctica por rango | 15 / 60 / 200 / 500 lanzamientos | Intermedio en la primera tarde; Rey es una vida de mago, no un fin de semana. Pergamino x2 para que practicar escuelas nuevas no dependa de tener el libro. |
| Saberes: tratados en cofres | 10 % comunes, 12–15 % mazmorras, 5 % Santo en cámaras | Uno cada pocas estructuras: buscarlos es explorar, no farmear. Rey solo de jefes. |
| Bestiario | +5 %/−5 % por nivel (10/40/120 muertes) | Premia especializarse contra una especie sin inflar el daño global (tope ±15 %). |
| Lerasium (Allomancy) | 1 en 12, solo cámaras de tesoro | El metal que despierta todos los poderes debe ser una historia, no una compra. |
| Serene Seasons | subestación de 6 días | Año de 72 días: las estaciones se notan sin que el invierno dure una semana real. |
| Cold Sweat | 1 día de gracia, velocidad 85 % | Tiempo para armar base antes de que el clima importe; viajar sin preparar sigue castigando. |
| Recruits | 24 reclutas por jugador, 80 por facción | Una compañía, no un ejército: rendimiento y equilibrio. Patrullas de illagers apagadas (ya hay Born in Chaos y lunas). |

## Generación de mundo

**Biomas.** Hay cuatro mods de biomas (Terralith, Biomes O' Plenty, Regions Unexplored, BWG). Con los pesos de
fábrica, Terralith (el que mejor se ve) quedaba en ~18 % de las regiones y los biomas cambiaban cada pocos cientos de bloques.
- TerraBlender `overworld_region_size` 3 → 4: regiones más grandes y viajes con más coherencia.
- Peso de Terralith/vanilla 10 → 12. BOP 10/8 → 8/6, Regions Unexplored 11/8 → 8/6, BWG 8 → 6.
  Siguen todos presentes, pero los raros vuelven a ser raros.

**Estructuras** (`config/sparsestructures.json5`). Antes había un spread global de 2,5.
Medí la separación de cada structure set de cada mod (`scripts`), y el 2,5 dejaba:
- Fábrica Ancestral y Ciudad Hundida de Cataclysm a ~4.500 bloques, la Acrópolis a ~3.200;
- las catacumbas de Iron's a ~2.900;
- las mazmorras de bronce del Aether a 15 chunks en vez de 6 (la progresión del Aether depende de ellas).

Ahora:
- **1,3** global, para despejar el relleno sin vaciar el mapa;
- **1,0** para jefes, mazmorras con nombre (Cataclysm, Iron's, Dungeons Arise, Mowzie's, torres de Apotheosis,
  Born in Chaos grandes), dimensiones con progresión propia (Aether, Twilight, End de Moog's) y pueblos;
- **1,6** para el relleno chico de Moog's Voyager (116 sets), portales en ruinas, naufragios y ruinas oceánicas.

Resultado aproximado: algo interesante cada 500–900 bloques, un jefe de Cataclysm o Mowzie's cada 1.000–1.800
bloques por tipo, y pueblos a la distancia de vanilla.

## Rendimiento: chunks y entidades

| Ajuste | Valor | Efecto |
|---|---|---|
| ServerCore dinámico | ON, objetivo 40 MSPT | Bajo estrés baja primero la distancia de tick de chunks (10 → 6) y después el tope de mobs (100 → 70 %). **No** toca la distancia de vista ni la de simulación. |
| ServerCore tope de cría | ON (32 por tipo en 64 bloques) | Las granjas no crecen sin límite. |
| ServerCore aldeanos encerrados | ON | Los aldeanos en celdas 1×1 tickean cada 20 ticks. |
| Immersive Optimization | jefes y hechizos excluidos | Los jefes (Cataclysm, Mowzie's, TF, Aether, Iron's, Wither) y los proyectiles de Iron's ya no pierden ticks cuando están lejos o fuera de vista; antes podían "congelarse" a mitad de pelea. |
| EntityCulling | jefes multiparte en la whitelist de tick | Naga, Hidra, Leviatán, Ignis y Heraldo siguen animados cuando están tapados. |
| Distancia de entidades | 300 % → 200 % | Menos entidades lejanas para dibujar; con distancia 16 se siguen viendo de lejos. |
| C2ME, ModernFix, Lithium | valores por defecto | Ya son los recomendados; tocarlos no gana nada medible. |

Pregenerar con Chunky sigue siendo lo que más ayuda (`/chunky radius 3000`, `/chunky start`).

## Fuentes consultadas

- Apotheosis Balance Configurator (Modrinth) y su anuncio en r/feedthebeast, donde se describe Apotheosis como "un mod muy desbalanceado";
  los datapacks *Apotheosis Nerf* y *Diminished Apotheosis* sirven de referencia (bajan todo a 20 %).
- Sparse Structures (Modrinth): `spreadFactor`, factores por structure set y salt por ID contra la aglomeración.
- Iron's Spellbooks Tweaks (CurseForge): opciones que la comunidad usa para domar el maná.
  No hizo falta agregarlo, porque `manaRegenMultiplier` y los límites de mejoras de Iron's alcanzan.
- Los datos de cada mod (structure sets, logros de Apotheosis, eventos lunares) se leyeron directo de los jars.
