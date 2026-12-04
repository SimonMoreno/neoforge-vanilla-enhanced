# CLAUDE.md: guía para agentes que trabajen en este modpack

Instancia de CurseForge: Minecraft 1.21.1, NeoForge 21.1.268+, Java 21. Repo = configs + docs + scripts.
Los jars y los zips **nunca** se commitean (licencias); `.gitignore` ya los excluye.

## Reglas
- Antes de cambiar mods: `python -I scripts/stage.py mods <staging> <plan.json>` y después
  `python -I scripts/resolve.py <carpeta_final> <version_neoforge>`. No copiar a `mods/` si resolve reporta
  MISSING, VERSION o CONFLICT (ignorar solo `needs minecraft [1.21,1.21.1)`).
- Respetar la tabla "Versiones fijadas" de `docs/AUDIT.md`; agregar ahí el motivo de cada pin nuevo.
- Mods de Fabric solo vía Connector y como último recurso: preferir siempre la build nativa de NeoForge.
- Resourcepacks: el orden vive en `options.txt` (`resourcePacks`, el primero es el de más abajo).
  Excalibur es la base; Fresh Animations y sus addons van arriba; EFA al tope.
  `NVE Mob Fix.zip` (de `scripts/build_mob_fix.py`) va justo arriba de mobs-refreshed-fa. Si cambian los packs de mobs,
  regenerarlo y volver a comparar `textureSize` de cada `.jem` ganador con su textura ganadora.
  Los faroles de `nve_assets` (partículas) son archivos fijos: el script de balance no los genera.
- Después de cada sesión de juego, revisar `logs/latest.log` con `grep -E "/ERROR\]|FATAL"`
  antes de leerlo entero (pesa miles de líneas).
- Regenerar `docs/MODS.md` y anotar en `docs/CHANGELOG.md` en cada cambio de mods.
- Python con `-I`; las descargas van a carpetas temporales, no a `mods/` directo.
- Balance y progresión: `docs/BALANCE.md`. El datapack global vive en `config/paxi/` (Paxi lo carga en todos los mundos);
  se regenera con `python -I scripts/build_balance_pack.py`. Los tiers de Apotheosis usan tags `nve:*_bosses`.
- Saberes (`docs/MUNDO.md`): `kubejs/` + `patchouli_books/saberes` se regeneran con `python -I scripts/build_lore.py`
  (textos en `scripts/lore_book.json`); si se agregan mods con cofres, volver a correrlo. Gotchas de KubeJS/Rhino:
  `e.cancel()` sale del handler (ponerlo al final); `player.level` es propiedad; sobrecargas ambiguas con
  `Clase['metodo(java.lang.String)'](...)`; no hay `getClass()`; un `const`/`let` dentro de un `try` en un handler
  tira "redeclaration" (mover la lógica a una función). Un error en un script de cliente puede cerrar el juego:
  todo handler nativo va en try/catch. Patchouli: los libros externos van en `patchouli_books/<id>` con el contenido
  ahí mismo (no `use_resource_pack`), id `patchouli:<id>`, y solo se registran al iniciar.
- Addon propio `addon/` (NVE Arts, `docs/ARTES.md`): `./gradlew build` con JDK 21 (lee Iron's de `../mods`) y copiar
  `build/libs/nve_arts-*.jar` a `mods/` después de `resolve.py`. Los recursos salen de `python -I addon/tools/gen_resources.py`
  (textos en `addon/tools/*.json`). El rango de Iron's es `[1.21.1-3.16,)` (su versión lleva el prefijo de MC).
  El hielo de Iron's se llama Agua/Hidromancia; earth y wind son escuelas `nve_arts:*` que Saberes también rankea.
- `config/sparsestructures.json5`: no volver a un spread global alto; los jefes ya tienen distancias grandes en sus mods.
