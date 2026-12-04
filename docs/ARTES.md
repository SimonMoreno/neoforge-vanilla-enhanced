# Las Seis Escuelas (addon `nve_arts`)

Mod propio del pack (`addon/`, MIT) que agrega a Iron's Spells **58 hechizos inspirados en *Mushoku Tensei***
y un conjunto de **leyes** que le dan a la magia reglas con consecuencias, al estilo de los sistemas "duros" de
Brandon Sanderson: cada regla tiene un costo, una ventaja y algo que el jugador puede aprender a explotar.

Los nombres de los hechizos siguen a la novela; los **cantos son originales** (no se copian los de la obra).
Todo se apoya en Saberes (`docs/MUNDO.md`): rangos por escuela, tratados y práctica.

## Escuelas

| Escuela (Saberes) | En Iron's | Qué cubre |
|---|---|---|
| Piromancia | `irons_spellbooks:fire` | Ataque rápido y derrochón |
| Hidromancia | `irons_spellbooks:ice` (se muestra como "Agua") | Agua y hielo; prepara las reacciones |
| la Tormenta | `irons_spellbooks:lightning` | Rama del agua: Eléctrico, Relámpago |
| Aeromancia | `nve_arts:wind` (nueva) | Empuje, control, movilidad propia |
| Geomancia | `nve_arts:earth` (nueva) | Proyectiles pesados y materia conjurada |
| la Luz | `irons_spellbooks:holy` | Curación, desintoxicación, barreras, golpe divino |
| Evocación | `irons_spellbooks:evocation` | Espíritus farol y Perturbar Magia |

Tierra y Viento son escuelas nuevas con su atributo de poder y resistencia, su tipo de daño
(`nve_arts:earth_magic` / `wind_magic`, en `neoforge:is_magic`), foco (cúmulo de amatista / vara de breeze),
pergamino y anillo de afinidad propios, y tratados de Saberes.

## Leyes

1. **Canto y silencio.** Sin dominio, todo hechizo se canta: el canto aparece en la barra de acción del que lanza
   y de los jugadores a 16 bloques, y se abre un círculo del color de la escuela a sus pies. Desde **Avanzado** en
   esa escuela (o **Intermedio** con el *Tratado del lanzamiento sin palabras*) se lanza en silencio: −35 % de
   tiempo de lanzamiento y sin aviso. Los mobs lanzan siempre en silencio.
2. **Forma** (tecla `-`). Solo los hechizos silenciosos se moldean: *Normal*, *Concentrada* (más rápida y dañina,
   área ×0,7) o *Expandida* (más grande y lenta, área ×1,6, daño ×0,85). Cuesta +25 % de maná.
3. **Recipiente.** Vaciar el maná (≤10 %) desde casi lleno (≥90 %) agranda el maná máximo:
   `round(6 × juventud × espacio)`, con `juventud = max(0,25; 1 − horas/30)` y `espacio = 1 − extra/300`.
   Modificador permanente `nve_arts:vessel`, tope +300.
4. **Magia mixta.** *Empapado* es la base: frío → congelado por completo (×1,4); rayo → ×1,5 y salta a otros
   empapados; fuego → vapor que ciega (×0,5); tierra → barro (×1,2). Fuego sobre congelado ×1,25; viento aviva
   a los que arden (×1,2) y enfría a los empapados. Los hechizos mixtos exigen Intermedio en la segunda escuela
   cuando se lanzan desde libro o espada (los pergaminos los recita cualquiera).
5. **Materia conjurada.** Tierra, piedra, hielo y magma conjurados se desmoronan al rato, no sueltan nada y respetan
   las protecciones de construcción. Quedan para siempre solo si se lanzaron en silencio (el muro, además, Concentrado).
6. **Perturbación.** *Perturbar Magia* destruye proyectiles mágicos en su línea, corta lanzamientos, disipa campos y
   aplica *Maná perturbado* (no se puede lanzar). *Eléctrico* paraliza y también corta el lanzamiento de los mobs.
   *Escudo mágico*: ×0,6 contra magia y ×0,5 contra fuego y frío.

## Hechizos

| Escuela | Rango | Hechizo | Nombre en inglés | Lanzamiento | Mixto con |
|---|---|---|---|---|---|
| Fuego | Principiante | Bala de Fuego | Fire Bullet | instantáneo | — |
| Fuego | Principiante | Mano Ardiente | Heat Hand | continuo | — |
| Fuego | Intermedio | Ex Llama | Ex Flame | largo | — |
| Fuego | Intermedio | Isla de Calor | Heat Island | largo | — |
| Fuego | Intermedio | Lugar Ardiente | Burning Place | instantáneo | — |
| Fuego | Intermedio | Pilar de Llamas | Flame Pillar | largo | — |
| Fuego | Intermedio | Tajo de Llamas | Flame Slice | instantáneo | — |
| Fuego | Avanzado | Brote de Magma | Magma Gush | largo | Tierra |
| Fuego | Avanzado | Llama del Éxodo | Exodus Flame | largo | — |
| Fuego | Santo | Combustión Súbita | Flash Over | largo | — |
| Agua | Principiante | Bola de Agua | Water Ball | instantáneo | — |
| Agua | Principiante | Cascada | Waterfall | continuo | — |
| Agua | Principiante | Escudo de Agua | Water Shield | instantáneo | — |
| Agua | Principiante | Espada de Hielo | Ice Blade | instantáneo | — |
| Agua | Intermedio | Cañón de Agua | Water Cannon | continuo | — |
| Agua | Intermedio | Filo de Carámbano | Icicle Edge | instantáneo | — |
| Agua | Intermedio | Inundación | Flood Flush | instantáneo | — |
| Agua | Intermedio | Pilar de Hielo | Ice Pillar | instantáneo | — |
| Agua | Intermedio | Salpicadura | Water Splash | largo | — |
| Agua | Avanzado | Campo de Carámbanos | Icicle Field | largo | — |
| Agua | Avanzado | Chubasco | Squall | largo | — |
| Agua | Avanzado | Lluvia de Carámbanos | Icicle Break | instantáneo | — |
| Agua | Avanzado | Niebla Profunda | Deep Mist | largo | Fuego |
| Agua | Avanzado | Nova de Escarcha | Frost Nova | largo | Viento |
| Agua | Avanzado | Ventisca | Blizzard Storm | largo | — |
| Agua | Santo | Cumulonimbo | Cumulonimbus | largo | — |
| Agua | Rey | Cero Absoluto | Absolute Zero | largo | — |
| Tormenta | Avanzado | Eléctrico | Electric | instantáneo | — |
| Tormenta | Rey | Relámpago | Lightning | largo | — |
| Viento | Principiante | Ráfaga | Wind Blast | instantáneo | — |
| Viento | Intermedio | Atadura de Viento | Wind Bind | instantáneo | — |
| Viento | Intermedio | Estallido | Blast | instantáneo | Fuego |
| Viento | Intermedio | Onda de Vacío | Vacuum Wave | instantáneo | — |
| Viento | Avanzado | Estallido Sónico | Sonic Blast | largo | — |
| Viento | Avanzado | Impacto de Tornado | Tornado Impact | instantáneo | — |
| Viento | Avanzado | Ráfaga Bora | Bora Blast | instantáneo | Agua |
| Viento | Santo | Tormenta Violenta | Violent Storm | largo | — |
| Viento | Santo | Tornado | Tornado | largo | — |
| Tierra | Principiante | Bala de Roca | Rock Bullet | instantáneo | — |
| Tierra | Principiante | Muro de Tierra | Earth Wall | instantáneo | — |
| Tierra | Intermedio | Cañón de Piedra | Stone Cannon | instantáneo | — |
| Tierra | Intermedio | Desprendimiento | Rockfall | largo | — |
| Tierra | Intermedio | Lanza de Tierra | Earth Lance | instantáneo | — |
| Tierra | Intermedio | Nube de Arena | Sand Cloud | instantáneo | — |
| Tierra | Intermedio | Pantano | Quagmire | largo | Agua |
| Tierra | Avanzado | Erizo de Tierra | Earth Hedgehog | largo | — |
| Tierra | Avanzado | Fortaleza de Tierra | Earth Fortress | largo | — |
| Tierra | Santo | Tormenta de Arena | Sandstorm | largo | — |
| Luz | Principiante | Curación | Healing | instantáneo | — |
| Luz | Principiante | Desintoxicación | Detoxification | instantáneo | — |
| Luz | Principiante | Escudo Mágico | Magic Shield | instantáneo | — |
| Luz | Principiante | Luz Exorcista | Exorcist Light | instantáneo | — |
| Luz | Intermedio | Curación Mayor | Greater Healing | largo | — |
| Luz | Intermedio | Escudo Físico | Physical Shield | instantáneo | — |
| Luz | Avanzado | Curación Radiante | Shine Healing | largo | — |
| Luz | Rey | Barrera de Confinamiento | Confinement Barrier | largo | — |
| Evocación | Principiante | Espíritus Farol | Lamplight Spirits | instantáneo | — |
| Evocación | Avanzado | Perturbar Magia | Disturb Magic | instantáneo | — |

## Compilar e instalar

```
cd addon
./gradlew build          # necesita JDK 21; Iron's y sus dependencias se leen de ../mods (compileOnly)
./gradlew deployToInstance
```

El jar no se versiona (como todos los jars); `addon/gradle/wrapper/gradle-wrapper.jar` tampoco: si falta, se
regenera con `gradle wrapper --gradle-version 9.2.1` o se copia del MDK de NeoForge 1.21.1.
Los recursos (idiomas, iconos de 16 px, efectos, modelos, datos) se generan con
`python -I addon/tools/gen_resources.py`; los textos viven en `addon/tools/spells.json` (nombre, guía y canto) y
`addon/tools/texts.json`.

## Probado en juego

Mundo nuevo de prueba, comando `/cast @s nve_arts:<id> <nivel>` de Iron's: Bola de Agua (empapa), Eléctrico,
Muro de Tierra, Fortaleza de Tierra (cúpula con puerta, estable en silencio), Pilar de Hielo, Barrera de
Confinamiento, Tornado, Espíritus Farol, Bala de Fuego; el canto en supervivencia y el cambio de forma. Sin errores
del addon en el log.
