"""Genera el contenido de datos de "Saberes" (kubejs/assets y kubejs/data) a partir de los jars instalados.

- Texturas de los tratados (8 escuelas x 4 rangos), dibujadas acá en pixel art (no copian ningún pack).
- Idiomas (en_us + es_*), logros de rango, libro de Patchouli "Saberes del Mundo".
- Tablas de loot de tratados y modificadores globales de NeoForge que los meten en los cofres,
  clasificando cada tabla de cofre por peligrosidad (rango) y temática (escuela).
- Lerasium de Allomancy: mucho más raro y solo en lugares de fin de juego.

La lógica (comprensión, práctica, bestiario) vive en kubejs/startup_scripts y kubejs/server_scripts.
Uso: python -I scripts/build_lore.py
"""
import glob, json, os, re, struct, sys, zlib, zipfile

sys.stdout.reconfigure(encoding='utf-8')
A, D = 'kubejs/assets/nve', 'kubejs/data'
import shutil
for old in (f'{D}/nve/loot_modifiers', f'{D}/nve/loot_table/tratados', f'{D}/nve/advancement/saberes'):
    shutil.rmtree(old, ignore_errors=True)  # sin restos de generaciones anteriores

SCHOOLS = {  # id: (color de tapa, color del emblema, emblema)
    'fire': ((178, 52, 30), (255, 196, 60), 'flame'),
    'ice': ((70, 130, 190), (220, 245, 255), 'flake'),
    'lightning': ((48, 60, 120), (120, 230, 255), 'bolt'),
    'holy': ((235, 225, 190), (230, 170, 40), 'sun'),
    'ender': ((40, 24, 60), (190, 90, 240), 'eye'),
    'blood': ((110, 14, 22), (230, 60, 60), 'drop'),
    'evocation': ((92, 98, 92), (200, 220, 120), 'fang'),
    'nature': ((52, 110, 40), (170, 230, 90), 'leaf'),
    'earth': ((120, 84, 50), (236, 200, 130), 'rock'),  # escuelas del addon nve_arts
    'wind': ((70, 150, 130), (220, 255, 240), 'gust'),
}
TIERS = [1, 2, 3, 4]  # Intermedio, Avanzado, Santo, Rey (Principiante no necesita tratado)
EMBLEMS = {
    'flame': ['..x..', '.xx..', '.xxx.', 'xxxxx', '.xxx.'],
    'flake': ['x.x.x', '.xxx.', 'xxxxx', '.xxx.', 'x.x.x'],
    'bolt': ['...xx', '..xx.', '.xxx.', '.xx..', 'xx...'],
    'sun': ['x.x.x', '.xxx.', 'xxxxx', '.xxx.', 'x.x.x'],
    'eye': ['.....', '.xxx.', 'xx.xx', '.xxx.', '.....'],
    'drop': ['..x..', '..x..', '.xxx.', 'xxxxx', '.xxx.'],
    'fang': ['x...x', 'xx.xx', '.x.x.', '.x.x.', '.....'],
    'leaf': ['...xx', '..xxx', '.xxx.', 'xxx..', 'x....'],
    'rock': ['.....', '.xxx.', 'xxxxx', 'xxxxx', '.....'],
    'gust': ['xxxx.', '....x', 'xxx..', '...x.', 'xx...'],
}

# ---------- PNG ----------
def png(path, px):
    raw = b''.join(b'\x00' + b''.join(bytes(p) for p in row) for row in px)
    def chunk(t, d): return struct.pack('>I', len(d)) + t + d + struct.pack('>I', zlib.crc32(t + d) & 0xffffffff)
    data = b'\x89PNG\r\n\x1a\n' + chunk(b'IHDR', struct.pack('>IIBBBBB', 16, 16, 8, 6, 0, 0, 0)) \
        + chunk(b'IDAT', zlib.compress(raw, 9)) + chunk(b'IEND', b'')
    os.makedirs(os.path.dirname(path), exist_ok=True)
    open(path, 'wb').write(data)

def shade(c, f): return tuple(max(0, min(255, int(v * f))) for v in c) + (255,)

def book(school, tier):
    cover, glyph, emb = SCHOOLS[school]
    px = [[(0, 0, 0, 0)] * 16 for _ in range(16)]
    page, page_d = (236, 226, 200, 255), (196, 180, 150, 255)
    for y in range(3, 15):  # páginas (abajo y a la derecha)
        for x in range(4, 14): px[y][x] = page if (y + x) % 5 else page_d
    for y in range(1, 14):  # tapa
        for x in range(2, 13):
            f = 1.15 if (x < 5 or y < 3) else (0.85 if (x > 10 or y > 11) else 1.0)
            px[y][x] = shade(cover, f)
    for y in range(1, 14):  # contorno y lomo
        px[y][2] = shade(cover, 0.45); px[y][12] = shade(cover, 0.55); px[y][3] = shade(cover, 0.7)
    for x in range(2, 13): px[1][x] = shade(cover, 0.5); px[13][x] = shade(cover, 0.45)
    metal = {1: None, 2: (190, 190, 200), 3: (240, 200, 60), 4: (250, 215, 80)}[tier]
    if metal:  # esquinas de metal
        for (x, y) in [(11, 2), (12, 2), (12, 3), (11, 12), (12, 12), (12, 11)]: px[y][x] = shade(metal, 1.0)
    if tier >= 3:  # bandas en el lomo
        for y in (3, 11): px[y][3] = shade(metal, 0.9); px[y][4] = shade(metal, 1.1)
    for j, row in enumerate(EMBLEMS[emb]):  # emblema centrado en la tapa
        for i, ch in enumerate(row):
            if ch == 'x': px[5 + j][5 + i] = shade(glyph if tier < 4 else (255, 230, 120), 1.0)
    if tier == 4:  # gema
        px[7][7] = shade(glyph, 1.2)
    return px

for s in SCHOOLS:
    for t in TIERS:
        png(f'{A}/textures/item/tratado_{s}_{t}.png', book(s, t))

# ---------- idiomas ----------
NAMES = {
    'en_us': {'fire': 'Pyromancy', 'ice': 'Hydromancy', 'earth': 'Geomancy', 'wind': 'Aeromancy', 'lightning': 'the Storm', 'holy': 'the Light', 'ender': 'Distance',
              'blood': 'Hemomancy', 'evocation': 'Evocation', 'nature': 'the Green'},
    'es': {'fire': 'Piromancia', 'ice': 'Hidromancia', 'earth': 'Geomancia', 'wind': 'Aeromancia', 'lightning': 'la Tormenta', 'holy': 'la Luz', 'ender': 'la Distancia',
           'blood': 'Hemomancia', 'evocation': 'Evocación', 'nature': 'lo Verde'},
}
RANKS = {'en_us': ['Beginner', 'Intermediate', 'Advanced', 'Saint', 'King'],
         'es': ['Principiante', 'Intermedio', 'Avanzado', 'Santo', 'Rey']}
LORE = {
    'en_us': {
        'fire': 'Fire is not summoned: it is persuaded. Every flame wants to burn; the caster only chooses where.',
        'ice': 'Water takes the shape of whatever holds it. The hydromancer is the vessel, and cold is only water at rest.',
        'earth': 'Earth forgets nothing. What the geomancer raises stays, if the geomancer can hold still long enough.',
        'wind': 'Wind is never seen, only what it moves. The aeromancer learns to push without touching.',
        'lightning': 'The storm keeps no promises. Those who call it must be faster than their own fear.',
        'holy': 'Light mends because it remembers the shape things had before they broke.',
        'ender': 'Distance is a habit of the world, not a law. Break the habit and the road folds.',
        'blood': 'Life pays for life. The hemomancer only keeps the ledger.',
        'evocation': 'To evoke is to borrow: a shape, a will, a servant. Borrowed things are always returned.',
        'nature': 'Roots do not hurry, and yet they split stone. Listen first; command later.',
    },
    'es': {
        'fire': 'El fuego no se invoca: se convence. Toda llama quiere arder; el mago solo elige dónde.',
        'ice': 'El agua toma la forma de lo que la contiene. El hidromante es el recipiente, y el frío es solo agua en reposo.',
        'earth': 'La tierra no olvida nada. Lo que el geomante levanta queda, si el geomante sabe quedarse quieto.',
        'wind': 'Al viento nunca se lo ve, solo a lo que mueve. El aeromante aprende a empujar sin tocar.',
        'lightning': 'La tormenta no cumple promesas. Quien la llama tiene que ser más rápido que su propio miedo.',
        'holy': 'La luz cura porque recuerda la forma que las cosas tenían antes de romperse.',
        'ender': 'La distancia es una costumbre del mundo, no una ley. Rompé la costumbre y el camino se pliega.',
        'blood': 'La vida se paga con vida. El hemomante solo lleva las cuentas.',
        'evocation': 'Evocar es tomar prestado: una forma, una voluntad, un sirviente. Lo prestado siempre se devuelve.',
        'nature': 'Las raíces no se apuran, y aun así parten la piedra. Primero escuchá; después mandá.',
    },
}
MSG = {
    'en_us': {
        'nve.tratado.name': 'Treatise of %s (%s)',
        'nve.tratado.tip': 'Read it (right click) to study the rank %s of %s.',
        'nve.tratado.tip2': 'Study and practice together raise your understanding. It is not consumed.',
        'nve.msg.rank_up': 'Your understanding of %s deepens: you are now %s.',
        'nve.msg.studied': 'You study the treatise. Rank %s of %s will come with practice: %s/%s casts.',
        'nve.msg.studied_now': 'The last pieces fall into place.',
        'nve.msg.too_advanced': 'The words slip away from you. First reach %s in %s.',
        'nve.msg.known': 'You already know everything this treatise can teach you.',
        'nve.msg.cannot_cast': '%s is beyond your understanding of %s (requires %s).',
        'nve.msg.capped': 'Your understanding of %s limits %s to level %s.',
        'nve.msg.bestiary': 'You know %s better: +%s%% damage dealt, -%s%% damage taken.',
        'nve.msg.welcome': 'Knowledge, not levels: read "Lore of the World" to understand how magic works here.',
        'nve.cmd.header': '— Understanding of the Arts —',
        'nve.cmd.line': '%s: %s · practice %s%s',
        'nve.cmd.next': ' (next: %s casts%s)',
        'nve.cmd.need_text': ', needs the %s treatise',
        'nve.cmd.beast': '— Bestiary (most studied) —',
        'nve.cmd.beast_line': '%s: %s kills · tier %s',
        'nve.cmd.eldritch': 'Eldritch: learned through its own research (manuscripts).',
        'advancements.nve.root.title': 'Lore of the World',
        'advancements.nve.root.description': 'Magic is understood, not leveled.',
        'advancements.nve.rank.description': 'Reach the rank %s in %s.',
    },
    'es': {
        'nve.tratado.name': 'Tratado de %s (%s)',
        'nve.tratado.tip': 'Leelo (clic derecho) para estudiar el rango %s de %s.',
        'nve.tratado.tip2': 'Estudio y práctica juntos suben la comprensión. No se consume.',
        'nve.msg.rank_up': 'Tu comprensión de %s se profundiza: ahora sos %s.',
        'nve.msg.studied': 'Estudiás el tratado. El rango %s de %s llegará con la práctica: %s/%s lanzamientos.',
        'nve.msg.studied_now': 'Las últimas piezas encajan.',
        'nve.msg.too_advanced': 'Las palabras se te escapan. Primero alcanzá %s en %s.',
        'nve.msg.known': 'Ya sabés todo lo que este tratado puede enseñarte.',
        'nve.msg.cannot_cast': '%s está más allá de tu comprensión de %s (requiere %s).',
        'nve.msg.capped': 'Tu comprensión de %s limita %s al nivel %s.',
        'nve.msg.bestiary': 'Conocés mejor a: %s. +%s%% de daño causado, -%s%% de daño recibido.',
        'nve.msg.welcome': 'Conocimiento, no niveles: leé "Saberes del Mundo" para entender cómo funciona la magia acá.',
        'nve.cmd.header': '— Comprensión de las Artes —',
        'nve.cmd.line': '%s: %s · práctica %s%s',
        'nve.cmd.next': ' (siguiente: %s lanzamientos%s)',
        'nve.cmd.need_text': ', falta el tratado de %s',
        'nve.cmd.beast': '— Bestiario (lo más estudiado) —',
        'nve.cmd.beast_line': '%s: %s muertes · grado %s',
        'nve.cmd.eldritch': 'Eldritch: se aprende con su propia investigación (manuscritos).',
        'advancements.nve.root.title': 'Saberes del Mundo',
        'advancements.nve.root.description': 'La magia se comprende, no se sube de nivel.',
        'advancements.nve.rank.description': 'Alcanzá el rango %s en %s.',
    },
}
BOOK = json.load(open('scripts/lore_book.json', encoding='utf-8'))  # textos del libro (en_us / es)

def lang(code):
    k = 'en_us' if code == 'en_us' else 'es'
    out = dict(MSG[k])
    for i, r in enumerate(RANKS[k]): out[f'nve.rank.{i}'] = r
    for s in SCHOOLS:
        out[f'nve.school.{s}'] = NAMES[k][s]
        out[f'nve.tratado.lore.{s}'] = LORE[k][s]
        for t in TIERS:
            out[f'item.nve.tratado_{s}_{t}'] = MSG[k]['nve.tratado.name'] % (NAMES[k][s], RANKS[k][t])
            out[f'advancements.nve.{s}_{t}.title'] = f'{RANKS[k][t]}: {NAMES[k][s]}'
            out[f'advancements.nve.{s}_{t}.description'] = MSG[k]['advancements.nve.rank.description'] % (RANKS[k][t], NAMES[k][s])
    out.update(BOOK[k])
    return out

os.makedirs(f'{A}/lang', exist_ok=True)
for code in ['en_us', 'es_es', 'es_ar', 'es_mx']:
    json.dump(lang(code), open(f'{A}/lang/{code}.json', 'w', encoding='utf-8'), ensure_ascii=False, indent=1)

# ---------- logros ----------
def adv(path, obj):
    p = f'{D}/nve/advancement/{path}.json'
    os.makedirs(os.path.dirname(p), exist_ok=True)
    json.dump(obj, open(p, 'w', encoding='utf-8'), indent=1)
adv('saberes/root', {'display': {'icon': {'id': 'nve:tratado_holy_1'}, 'title': {'translate': 'advancements.nve.root.title'},
    'description': {'translate': 'advancements.nve.root.description'}, 'background': 'minecraft:textures/block/bookshelf.png',
    'show_toast': False, 'announce_to_chat': False}, 'criteria': {'tick': {'trigger': 'minecraft:tick'}}})
for s in SCHOOLS:
    parent = 'nve:saberes/root'
    for t in TIERS:
        adv(f'saberes/{s}_{t}', {'parent': parent, 'display': {'icon': {'id': f'nve:tratado_{s}_{t}'},
            'title': {'translate': f'advancements.nve.{s}_{t}.title'}, 'description': {'translate': f'advancements.nve.{s}_{t}.description'},
            'frame': 'task' if t < 3 else ('goal' if t == 3 else 'challenge')}, 'criteria': {'rank': {'trigger': 'minecraft:impossible'}}})
        parent = f'nve:saberes/{s}_{t}'

# ---------- Patchouli ----------
# Patchouli no lee libros de datapacks: los externos van en <juego>/patchouli_books/<id> y su id es patchouli:<id>.
# El contenido va en la misma carpeta (<id>/en_us/...), no en assets: el cargador de use_resource_pack lista archivos
# y no ve el recurso virtual de KubeJS (las claves de idioma sí funcionan, por eso i18n). Probado en juego.
shutil.rmtree(f'{D}/nve/patchouli_books', ignore_errors=True)
shutil.rmtree(f'{A}/patchouli_books', ignore_errors=True)
shutil.rmtree('kubejs/assets/patchouli', ignore_errors=True)
bdir = 'patchouli_books/saberes'
shutil.rmtree(bdir, ignore_errors=True)
os.makedirs(bdir, exist_ok=True)
json.dump({'name': 'nve.book.name', 'landing_text': 'nve.book.landing', 'i18n': True,
           'version': 1, 'model': 'patchouli:book_brown', 'show_progress': False, 'creative_tab': 'minecraft:tools_and_utilities'},
          open(f'{bdir}/book.json', 'w', encoding='utf-8'), indent=1)
cdir = f'{bdir}/en_us'
for sub in ('categories', 'entries/mundo'):
    os.makedirs(f'{cdir}/{sub}', exist_ok=True)
json.dump({'name': 'nve.book.cat', 'description': 'nve.book.cat.desc', 'icon': 'minecraft:writable_book'},
          open(f'{cdir}/categories/mundo.json', 'w', encoding='utf-8'), indent=1)
ENTRIES = [('fractura', 'minecraft:amethyst_shard', 3), ('artes', 'nve:tratado_fire_1', 4), ('alomancia', 'minecraft:iron_nugget', 3),
           ('velo', 'minecraft:ender_eye', 3), ('noche', 'minecraft:wither_skeleton_skull', 2), ('bestiario', 'minecraft:bone', 2),
           ('viaje', 'minecraft:compass', 3),
           # Leyes de la magia (addon nve_arts)
           ('escuelas', 'nve:tratado_earth_1', 3), ('canto', 'nve_arts:wordless_treatise', 3), ('forma', 'minecraft:amethyst_shard', 2),
           ('recipiente', 'minecraft:glass_bottle', 2), ('mixta', 'minecraft:water_bucket', 3), ('materia', 'minecraft:packed_mud', 2)]
for i, (e, icon, pages) in enumerate(ENTRIES):
    json.dump({'name': f'nve.book.{e}', 'icon': icon, 'category': 'patchouli:mundo', 'sortnum': i,
               'pages': [{'type': 'patchouli:text', 'text': f'nve.book.{e}.{p}'} for p in range(pages)]},
              open(f'{cdir}/entries/mundo/{e}.json', 'w', encoding='utf-8'), indent=1)

# ---------- loot de tratados ----------
VANILLA = ['abandoned_mineshaft', 'ancient_city', 'bastion_bridge', 'bastion_other', 'bastion_treasure', 'buried_treasure',
           'desert_pyramid', 'end_city_treasure', 'igloo_chest', 'jungle_temple', 'nether_bridge', 'pillager_outpost',
           'ruined_portal', 'shipwreck_map', 'shipwreck_treasure', 'simple_dungeon', 'stronghold_corridor', 'stronghold_crossing',
           'stronghold_library', 'underwater_ruin_big', 'woodland_mansion', 'village/village_temple', 'village/village_cartographer',
           'village/village_weaponsmith', 'village/village_plains_house', 'village/village_taiga_house', 'village/village_snowy_house',
           'village/village_desert_house', 'village/village_savanna_house', 'trial_chambers/reward', 'trial_chambers/reward_ominous']
ids = {'minecraft:chests/' + v for v in VANILLA}
for j in glob.glob('mods/*.jar'):
    try: z = zipfile.ZipFile(j)
    except zipfile.BadZipFile: continue
    for n in z.namelist():
        m = re.match(r'data/([^/]+)/loot_tables?/(chests/.+)\.json$', n)
        if m and m.group(1) != 'minecraft': ids.add(m.group(1) + ':' + m.group(2))

SKIP_NS = {'farmersdelight', 'chefsdelight', 'sawmill', 'twigs', 'artifacts', 'lootr'}
SKIP = ['food', 'farm', 'wheat', 'hay', 'junk', 'trash', 'gummies', 'disc', 'just_bones', 'stew', 'ingredient', 'storage', 'construction',
        'minerals', 'resources', 'vegetation', 'fire_ale', 'cask', '/pot', 'empty', 'brewing', 'tnt', 'slime', 'basic_chest', 'cape_config',
        'elytra', 'mess', 'consumable', 'barrel', 'wardrobe', 'supplies', 'filler', 'additional_', 'dispenser', 'crafting', 'aqua',
        'archer_chest', 'trough', 'firewell', 'farm_drop', 'shater', 'chest_level', 'mechanism']
T3 = ['vault', 'reward', 'ancient_city', 'end_city', 'tomb_pharaoh', 'pharaoh_hidden', 'dragon_arena/epic', 'grand_library',
      'keep_kayra', 'shiraz_palace', 'heavenly_conqueror', 'gold_dungeon', 'bastion_treasure', 'intact_treasure', 'intact_gold',
      'large_arena/treasure', 'betterstrongholds:chests/treasure', 'betterjungletemples:chests/treasure', 'tome_tower', 'citadel_tomes',
      'cataclysm:chests/acropolis', 'cataclysm:chests/desert', 'cataclysm:chests/frosted', 'cataclysm:chests/abandoned_treasure']
T2 = ['dungeon', 'stronghold', 'mansion', 'temple', 'pyramid', 'fortress', 'nether_bridge', 'bastion', 'catacomb', 'crypt', 'tower',
      'library', 'monastery', 'arena', 'mines_treasure', 'outpost', 'illager', 'bandit', 'pirate', 'asylum', 'foundry', 'typhon', 'nest',
      'thornborn', 'evoker_fort', 'palace', 'sanctuary', 'lab', 'tomb', 'citadel', 'ice_spider', 'mangrove_hut', 'icebreaker', 'trial', 'treasure']
T2_NS = {'twilightforest', 'aether', 'mowziesmobs', 'mns', 'cataclysm', 'dungeons_arise', 'apotheosis'}
THEMES = [  # (escuela, palabras); gana la primera que aparece
    ('fire', ['nether', 'bastion', 'pyromancer', 'scorched', 'ruined_portal', 'piglin', 'foundry', 'blaze', 'firewell']),
    ('ice', ['igloo', 'ice', 'snow', 'frost', 'frozen', 'shipwreck', 'underwater', 'ocean', 'drowned', 'leviathan']),
    ('blood', ['catacomb', 'crypt', 'coffin', 'burial', 'tomb', 'grave', 'dead_king', 'plague', 'asylum', 'undead', 'pharaoh', 'prison']),
    ('holy', ['temple', 'monastery', 'priest', 'church', 'chapel', 'sanctuary', 'shrine', 'kisegi', 'gold_dungeon']),
    ('wind', ['aviary', 'blimp', 'sky', 'mountain', 'windmill', 'cloud', 'heavenly']),
    ('lightning', ['aether:', 'lighthouse', 'storm']),
    ('ender', ['end_city', 'stronghold', 'ancient_city']),
    ('evocation', ['illager', 'mansion', 'outpost', 'pillager', 'evoker', 'bandit', 'citadel']),
    ('earth', ['desert', 'pyramid', 'mineshaft', 'mines_', 'badlands', 'mesa', 'canyon', 'dwarf', 'quarry', 'cave', 'foundry']),
    ('nature', ['jungle', 'mangrove', 'witch', 'mushroom', 'greenwood', 'umvuthana', 'grove', 'twilightforest', 'swamp']),
]
LIB = ['library', 'bookshelf', 'tome', 'cartographer', 'priest']

groups = {}
for i in sorted(ids):
    ns = i.split(':')[0]
    if ns in SKIP_NS or any(k in i for k in SKIP): continue
    tier = 3 if any(k in i for k in T3) else (2 if (ns in T2_NS or any(k in i for k in T2)) else 1)
    school = next((s for s, ks in THEMES if any(k in i for k in ks)), 'mixto')
    lib = any(k in i for k in LIB)
    groups.setdefault((tier, school, lib), []).append(i)

CHANCE = {1: [(1, 0.10)], 2: [(2, 0.12), (1, 0.15)], 3: [(3, 0.05), (2, 0.15)]}  # (rango del tratado, probabilidad)
def pool(rank, school, chance):
    ents = [{'type': 'minecraft:item', 'name': f'nve:tratado_{s}_{rank}', 'weight': (9 if s == school else 1) if school != 'mixto' else 2}
            for s in SCHOOLS]
    total = sum(e['weight'] for e in ents)
    ents.append({'type': 'minecraft:empty', 'weight': round(total * (1 - chance) / chance)})
    return {'rolls': 1, 'entries': ents}

mods_list = []
for (tier, school, lib), tables in sorted(groups.items()):
    name = f't{tier}_{school}' + ('_lib' if lib else '')
    lt = {'type': 'minecraft:chest', 'pools': [pool(r, school, min(0.5, c * (2 if lib else 1))) for r, c in CHANCE[tier]]}
    wordless = {2: 0.06, 3: 0.04}.get(tier, 0) * (1 if lib else 0) + (0.02 if tier == 3 and not lib else 0)
    if wordless:  # el Tratado del lanzamiento sin palabras (nve_arts): silencio desde Intermedio
        lt['pools'].append({'rolls': 1, 'entries': [{'type': 'minecraft:item', 'name': 'nve_arts:wordless_treatise', 'weight': 1},
                                                    {'type': 'minecraft:empty', 'weight': round((1 - wordless) / wordless)}]})
    p = f'{D}/nve/loot_table/tratados/{name}.json'
    os.makedirs(os.path.dirname(p), exist_ok=True)
    json.dump(lt, open(p, 'w', encoding='utf-8'), indent=1)
    gp = f'{D}/nve/loot_modifiers/tratados_{name}.json'
    os.makedirs(os.path.dirname(gp), exist_ok=True)
    json.dump({'type': 'neoforge:add_table', 'table': f'nve:tratados/{name}', 'conditions': [{'condition': 'minecraft:any_of',
               'terms': [{'condition': 'neoforge:loot_table_id', 'loot_table_id': t} for t in tables]}]},
              open(gp, 'w', encoding='utf-8'), indent=1)
    mods_list.append(f'nve:tratados_{name}')
    print(f'{name:22} {len(tables):3} tablas')

# Lerasium: un evento por mundo, no un hallazgo de mazmorra común
lp = f'{D}/allomancy/loot_modifiers/lerasium_loot.json'
os.makedirs(os.path.dirname(lp), exist_ok=True)
json.dump({'type': 'allomancy:lerasium_loot', 'chance_one_in': 12, 'conditions': [{'condition': 'minecraft:any_of', 'terms': [
    {'condition': 'neoforge:loot_table_id', 'loot_table_id': t} for t in
    ['minecraft:chests/ancient_city', 'minecraft:chests/end_city_treasure', 'minecraft:chests/woodland_mansion',
     'minecraft:chests/bastion_treasure', 'cataclysm:chests/acropolis_treasure']]}]}, open(lp, 'w', encoding='utf-8'), indent=1)

os.makedirs(f'{D}/neoforge/loot_modifiers', exist_ok=True)
json.dump({'replace': False, 'entries': mods_list}, open(f'{D}/neoforge/loot_modifiers/global_loot_modifiers.json', 'w'), indent=1)
print(len(ids), 'tablas de cofres vistas;', sum(len(v) for v in groups.values()), 'con tratados;', len(mods_list), 'modificadores')
