# NeoForge Vanilla Enhanced

Un modpack **sandbox + RPG** para Minecraft **1.21.1 / NeoForge 21.1.268+**.
Mantiene la libertad de vanilla (construir, explorar, cultivar) y le suma una
columna vertebral de progresión: siempre hay un siguiente jefe, una mazmorra más
profunda, un hechizo más alto o un tier de mundo más peligroso.

Inspiración de tono: la vida aventurera y la magia escolar de *Mushoku Tensei*,
los sistemas de magia con reglas de Brandon Sanderson y la fantasía oscura de *Berserk*.

## Pilares de diseño

| Pilar | Qué lo sostiene |
|---|---|
| **Mundo vivo** | Terralith, Biomes O' Plenty, Lithosphere, Dynamic Trees, YUNG's, Moog's, Towns & Towers, ATi, Explorify, Incendium, Better End Island |
| **Progresión infinita** | Apotheosis (tiers de mundo, botín con afijos y rarezas, gemas, encantamiento ampliado), Gateways to Eternity, Apothic Spawners |
| **Magia** | Iron's Spells 'n Spellbooks: escuelas, pergaminos, libros de hechizos, mesa de inscripción, armaduras de escuela |
| **Combate** | Better Combat, Shield Expansion (parry), Responsive Shields, Shoulder Surfing |
| **Jefes y mazmorras** | L_Ender's Cataclysm, Mowzie's Mobs, When Dungeons Arise, Born in Chaos, mazmorras de YUNG's; Lootr da botín por jugador |
| **Dimensiones** | Twilight Forest (cadena de jefes guiada) y The Aether |
| **Noches peligrosas** | Enhanced Celestials (lunas de sangre y de cosecha) + Born in Chaos |
| **Vida y pueblos** | Farmer's Delight y addons, Spice of Life: Carrot, pesca (Aquaculture, Stardew Fishing), Guard Villagers, Waystones, Easy NPC |
| **Calidad de vida** | JEI, Jade, Xaero's, Sophisticated Backpacks/Storage, Traveler's Toolbelt, Corpse, Ping Wheel |

## Ruta sugerida (no obligatoria)

1. **Supervivencia**: base, comida variada (Spice of Life premia la variedad) y primeras herramientas.
2. **Explorador**: Waystones, mazmorras y templos de YUNG's, primeros pergaminos de Iron's, Artifacts.
3. **Aventurero**: Twilight Forest y su cadena de jefes, minijefes de Mowzie's y los primeros Gateways.
4. **Veterano**: The Aether, los primeros jefes de Cataclysm, gemas de Apotheosis y subir el tier del mundo.
5. **Leyenda**: jefes finales de Cataclysm, tiers altos de Apotheosis, Wither y Dragón.

La ruta **no es lineal**: los tiers de mundo de Apotheosis se desbloquean venciendo a *cualquier* jefe del rango
(Twilight, Mowzie's, Iron's, Aether, Cataclysm, Born in Chaos o vanilla). Detalle y números en [`docs/BALANCE.md`](docs/BALANCE.md).
Las quests de FTB Quests (`config/ftbquests`) son el lugar donde formalizar esta ruta; hoy son un esqueleto.

## Instalación

1. CurseForge → instancia → *Profile Options* → **NeoForge 21.1.268 o superior** (Curios y Apotheosis lo exigen).
2. Los mods (`mods/*.jar`) y resourcepacks **no están en el repo** por licencia; ver [`docs/MODS.md`](docs/MODS.md).
3. Shader: *Complementary Reimagined r5.10.1*. Euphoria Patcher genera la variante parcheada al iniciar.
4. Con los resourcepacks en su lugar, generar el arreglo de mobs: `python -I scripts/build_mob_fix.py`
   (crea `resourcepacks/NVE Mob Fix.zip`; ver más abajo).
5. **Usar un mundo nuevo**: el worldgen y las estructuras cambiaron.

## Orden de resourcepacks (de abajo hacia arriba)

`Excalibur` → `Clarent` → addons de Excalibur → Enchanted Books / Lanterns / LowOnFire / Lower Shield →
Cubic Sun & Moon → Enhanced Boss Bars → Immersive Interfaces (+Modded) → Fresh Buckets → Impure Hollow →
Modded Omelet → **Fresh Animations** → mobs-refreshed-fa → *NVE Mob Fix* → Freshly Modded → **EFA** (siempre arriba).

*NVE Mob Fix* lo genera `scripts/build_mob_fix.py` a partir de los packs instalados (no se sube al repo). EFA trae
modelos y texturas con el layout de Excalibur, mobs-refreshed con otro, y donde cada uno gana una mitad el mob se ve
roto (esqueleto sin cuerpo, ghast corrido). El pack repone el par de Excalibur + Fresh Animations para esqueleto, stray,
esqueleto wither, ghast, enderman, endermite, silverfish, hoglin, zoglin, strider y las calaveras.

Desactivados a propósito: *Better Leaves* y *Simple Grass Flowers* (texturas vanilla que pisan a Excalibur y
agregan miles de texturas de mods no instalados al atlas), *mobs-refreshed* (se usa la variante -fa),
*Fresh Moves* (anima el modelo del jugador con EMF y choca con las animaciones de Better Combat),
y addons de mods no instalados.

## Rendimiento

- Sodium 0.6 + Iris, ModernFix, FerriteCore, Lithium, C2ME, ScalableLux, ImmediatelyFast, EntityCulling,
  MoreCulling, ServerCore, Immersive Optimization, Structure Layout Optimizer, AllTheLeaks.
- JVM: `-Xms12G -Xmx12G -XX:+UseZGC -XX:+ZGenerational -XX:+AlwaysPreTouch -XX:+DisableExplicitGC -XX:+UseStringDeduplication -XX:+PerfDisableSharedMem`
  (ZGC generacional en Java 21 reduce los tirones de GC; 12 GB alcanzan con 32 GB de RAM).
- Pregenerar el mundo con Chunky (`/chunky radius 3000` y `/chunky start`) mejora mucho la exploración.

## Estructura del repo

```
config/            configs de los mods (fuente de verdad)
options.txt        teclas, orden de resourcepacks, video
docs/              MODS.md, AUDIT.md, BALANCE.md, KEYBINDS.md, CHANGELOG.md
config/paxi/       datapack y resourcepack globales del pack (progresión, lunas, textos)
scripts/           herramientas de auditoría (Python 3.11+, sin dependencias externas)
```

Ver [`docs/AUDIT.md`](docs/AUDIT.md) para el razonamiento de cada cambio.
