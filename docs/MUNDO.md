# El mundo: diseño, lore y sistemas

Este documento explica **por qué** está cada pieza y cómo encajan. La regla de diseño es una sola:
**el poder se comprende, no se acumula.** Nada sube por contar días ni por subir de nivel; todo sale de leer,
practicar, viajar y conocer al enemigo.

## Fuentes de inspiración (qué se tomó de cada una)

| Fuente | Idea que se toma | Cómo aparece en el pack |
|---|---|---|
| *Mushoku Tensei* | La magia es un oficio que se estudia, con rangos por escuela (Principiante → Rey) y maestros itinerantes. El viaje largo forma al aventurero. | Rangos por escuela de Iron's Spells, tratados que se encuentran por el mundo, magos errantes que enseñan, distancias grandes y estaciones. |
| Brandon Sanderson | Leyes de magia: un sistema se disfruta cuando sus reglas y sus costos son claros; las limitaciones valen más que los poderes. Metales que dan poderes concretos. | Reglas explícitas (libro *Lore of the World*), costo de maná y de estudio, rango que limita el nivel del hechizo; Allomancy con nacimiento aleatorio de un metal. |
| *Berserk* | Fantasía oscura: la noche es peligrosa, lo sobrenatural cobra un precio, las compañías de mercenarios importan más que los héroes solitarios. | Born in Chaos y lunas de sangre, Occultism (pactos con espíritus), Recruits (bandas de mercenarios, bandidos y patrullas). |

El lore del libro es **original**: no usa nombres, personajes ni textos de esas obras.

## Cosmología: la Fractura

El poder que sostenía el mundo se rompió y sus astillas se hundieron en tres lugares. Cada uno es una forma
distinta de tocar el poder, con su costo y su regla:

| Fuente | Mod | Costo | Regla | Cómo se aprende |
|---|---|---|---|---|
| **Las Artes** (maná) | Iron's Spells 'n Spellbooks | Maná y tiempo de estudio | El rango de la escuela limita el nivel del hechizo | Tratados + práctica (ver abajo) |
| **Los metales** | Allomancy | Metal ingerido, que se agota | Cada metal hace una sola cosa; naciste con uno (*Misting*) | Experimentación; el Lerasium (raro) despierta todos |
| **El Velo** (lo oculto) | Occultism | Pactos: los espíritus cobran y se pueden escapar | Hay que ver lo que no se ve (*Demon's Dream*) antes de invocarlo | Su propio libro (*Dictionary of Spirits*) |

La escuela *eldritch* de Iron's tiene su propia investigación (manuscritos) y queda fuera de los rangos.

## Saberes: la magia como conocimiento

Implementado en KubeJS (`kubejs/startup_scripts/nve_saberes.js`, `kubejs/server_scripts/nve_saberes.js`).

### Rangos por escuela

Diez escuelas con nombre propio: Piromancia (fuego), Hidromancia (agua, el hielo de Iron's), la Tormenta (rayo),
la Luz (sagrada), la Distancia (ender), Hemomancia (sangre), Evocación, lo Verde (naturaleza), y las dos del addon
NVE Arts: Geomancia (tierra) y Aeromancia (viento). Las leyes de la magia (canto y silencio, forma, recipiente,
magia mixta) y los 58 hechizos de *Mushoku Tensei* están en [`ARTES.md`](ARTES.md).

| Rango | Rareza de hechizo que domina | Práctica necesaria | Tratado necesario |
|---|---|---|---|
| Principiante | común | 0 | ninguno |
| Intermedio | poco común | 15 | Intermedio |
| Avanzado | raro | 60 | Avanzado |
| Santo | épico | 200 | Santo |
| Rey | legendario | 500 | Rey |

- **Práctica**: cada lanzamiento de la escuela suma 1 desde libro o espada imbuida y 2 desde pergamino.
- **Estudio**: clic derecho en un tratado. Solo se puede leer el del rango siguiente al actual. Si el texto
  te supera, el mensaje te dice qué te falta.
- Para subir hacen falta las dos cosas: haber leído el tratado y tener la práctica.

### Pergamino vs. dominio

- **Pergamino** = encantamiento escrito. Cualquiera lo recita, sin importar el rango, y es la forma de practicar
  escuelas que todavía no dominás.
- **Libro de hechizos o espada imbuida** = dominio. Si el hechizo pasa tu rango, tu comprensión **limita su nivel**
  al más alto que entendés, y el costo de maná baja con él. Si ni la forma más débil está a tu alcance, el
  lanzamiento falla con un mensaje (*"Teleport is beyond your understanding of Distance (requires Intermediate)"*).
- Iron's revisa el maná **antes** que Saberes: un hechizo muy caro avisa "no hay maná" aunque después se limitaría.
- En creativo no hay límites.

### Dónde se encuentran los tratados

`scripts/build_lore.py` recorre todas las tablas de cofres de los mods instalados (382) y les agrega tratados
según el lugar (253 tablas, 32 modificadores de botín globales):

| Tipo de lugar | Tratados |
|---|---|
| Aldeas, naufragios, torres comunes | Intermedio (10 %) |
| Mazmorras, templos, fortalezas, bastiones; Twilight, Aether, Mowzie's, Cataclysm, Dungeons Arise | Avanzado (12 %) o Intermedio (15 %) |
| Cámaras del tesoro, ciudades antiguas y del End, grandes bibliotecas | Santo (5 %) o Avanzado (15 %) |

- **La temática decide la escuela** (9 contra 1): fuego en el Nether y los bastiones, hielo en iglús y ruinas
  heladas, hemomancia en criptas y catacumbas, luz en templos y monasterios, tormenta en el Aether y las torres
  del cielo, distancia en fortalezas y ciudades del End, evocación entre illagers, lo verde en junglas, pantanos y
  el Twilight Forest. Los lugares sin tema dan cualquier escuela.
- **Bibliotecas** (y cartógrafos y sacerdotes) duplican la probabilidad.
- Los tratados de **Rey** solo los enseñan los guardianes más grandes.

### Lo que enseñan los guardianes

Cada jefe suelta un tratado de su escuela al morir (o, si no tiene una clara, de la escuela para la que estés listo):

| Rango | Jefes |
|---|---|
| Avanzado | Naga (verde), Lich (sangre), Minoshroom (verde), Ferrous Wroughtnaut, Umvuthi (luz), Dead King (sangre), Slider, Lord Pumpkinhead (fuego), Krampus (hielo), Lifestealer (sangre) |
| Santo | Wither (sangre), Elder Guardian, Hydra (fuego), Knight Phantom, Ur-Ghast (fuego), Alpha Yeti (hielo), Frostmaw (hielo), Sculptor (verde), Valkyrie Queen (tormenta), jefe de fuego de Iron's, Netherite Monstrosity (fuego), Ender Guardian (distancia) |
| Rey | Ender Dragon (distancia), Snow Queen (hielo), Sun Spirit (luz), Ignis (fuego), Leviathan, Harbinger (tormenta), Ancient Remnant (verde), Maledictus, Scylla (tormenta) |

Los **magos errantes** de Iron's (piromante, criomante, nigromante, archievocador, boticario, cultista) sueltan un
tratado Intermedio de su escuela el 30 % de las veces. El sacerdote no: enseñar no es su oficio.

### Bestiario: conocer al enemigo

Cada especie que matás se anota. Con 10, 40 y 120 muertes (1, 3 y 6 en jefes) subís de nivel de conocimiento:
**+5 % de daño a esa especie y −5 % del daño que te hace, por nivel** (máximo ±15 %). Es un premio por especializarse,
no un multiplicador global: conocer a los zombis no te ayuda contra un Ignis.

### Comandos y libro

- `/saber`: rangos, práctica, próximo umbral, tratado que falta y el bestiario (top 8).
- *Lore of the World* (Patchouli): se entrega al entrar por primera vez. Siete capítulos: la Fractura, las Artes,
  Alomancia, el Velo, la Noche, Conocé a tu enemigo y el Camino. Texto en inglés y español.
- Logros: un árbol *Lore of the World* con una fila por escuela.
- Los datos viven en `PlayerPersisted` y sobreviven a la muerte y al reinicio (verificado en el juego).

## Mundo vivo: qué agrega cada mod nuevo y por qué

| Mod | Para qué está | Ajuste |
|---|---|---|
| **KubeJS** + Rhino | Programar Saberes, el bestiario y los textos | Scripts propios en `kubejs/` |
| **Allomancy** | Segunda fuente de poder con reglas claras y costo material (metales) | `random_mistings = true`; Lerasium solo en cámaras de tesoro (1 en 12) |
| **Occultism** (+ Modonomicon, SmartBrainLib) | Tercera fuente: el Velo, pactos y espíritus con riesgo | Valores por defecto |
| **Serene Seasons** | El tiempo pasa: cultivos, nieve y viajes cambian con la estación | Subestación de 6 días (estación de 18, año de 72) |
| **Cold Sweat** | El clima importa: prepararse para el viaje es parte del juego | 1 día de gracia al empezar; la temperatura cambia al 85 % de la velocidad |
| **Comforts** | Acampar en el camino (bolsas de dormir y hamacas) sin mover el punto de reaparición | Valores por defecto |
| **Recruits** | Compañías de mercenarios que se contratan, patrullas y bandidos en los caminos | 24 reclutas por jugador, 80 por facción; patrullas de reclutas sí, de illagers no; no reemplaza a los gólems |
| **Villager Names** | Los aldeanos son personas con nombre, no NPC genéricos | Valores por defecto |
| **Simply Swords** (+ Simply Tooltips) | Armas únicas con habilidades, botín de mazmorra con identidad | Valores por defecto |

### Descartados y por qué

- **Supplementaries / Amendments**: declaran incompatibilidad con Sodium < 0.8.12 y Farmer's Delight < 1.3, que el
  pack fija a propósito (ver `docs/AUDIT.md`).
- **Epic Fight**: reemplaza todo el sistema de combate y choca con Better Combat, Shield Expansion y las
  animaciones de Fresh Animations.
- **Malum**: un tercer sistema de magia "de almas" que se pisa con Occultism y Hemomancia sin sumar reglas nuevas.
- **Mods de niveles o clases (Pufferfish's Skills, Reskillable y similares)**: contradicen la regla del pack.

## Cómo regenerar

```
python -I scripts/build_lore.py
```

Genera texturas de tratados, textos (en_us, es_es, es_ar, es_mx), logros, el libro de Patchouli
(`patchouli_books/saberes`) y los modificadores de botín. Los textos del libro están en `scripts/lore_book.json`.
Los libros de Patchouli se registran al iniciar el juego: después de cambiar `book.json` hay que reiniciar.
