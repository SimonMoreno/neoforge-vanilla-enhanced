"""Genera los recursos del addon nve_arts: textos, modelos, estados de bloque, texturas y datos.

Uso (desde la raíz del repo):  python -I addon/tools/gen_resources.py
Los textos viven en tools/spells.json (nombre, guía y canto de cada hechizo) y tools/texts.json (el resto).
Las texturas se pintan a 64 px con brillo y núcleo, y se reducen a 16 px: el mismo aspecto pictórico de Iron's.
"""
import json
import math
import os
import random
import sys

from PIL import Image, ImageChops, ImageDraw, ImageFilter

HERE = os.path.dirname(os.path.abspath(__file__))
RES = os.path.join(HERE, '..', 'src', 'main', 'resources')
A = os.path.join(RES, 'assets', 'nve_arts')
D = os.path.join(RES, 'data')
LANGS = {'en_us': 'en', 'es_es': 'es', 'es_ar': 'es', 'es_mx': 'es'}


def write_json(path, obj):
    os.makedirs(os.path.dirname(path), exist_ok=True)
    with open(path, 'w', encoding='utf-8', newline='\n') as f:
        json.dump(obj, f, ensure_ascii=False, indent=1)
        f.write('\n')


def load(name):
    with open(os.path.join(HERE, name), encoding='utf-8') as f:
        return json.load(f)


# ------------------------------------------------------------------ textos
def gen_lang():
    spells = load('spells.json')
    texts = load('texts.json')
    for code, k in LANGS.items():
        out = dict(texts[k])
        for sid, v in spells.items():
            name, guide, chant = v[k]
            out[f'spell.nve_arts.{sid}'] = name
            out[f'spell.nve_arts.{sid}.guide'] = guide
            out[f'spell.nve_arts.{sid}.chant'] = chant
        write_json(os.path.join(A, 'lang', f'{code}.json'), out)
    return list(spells)


# ------------------------------------------------------------------ modelos
BLOCKS = {
    'conjured_earth': ('cube_all', 'minecraft:block/packed_mud', None),
    'conjured_stone': ('cube_all', 'minecraft:block/tuff', None),
    'conjured_ice': ('cube_all', 'minecraft:block/ice', 'minecraft:translucent'),
    'conjured_magma': ('cube_all', 'minecraft:block/magma', None),
    'earth_spike': ('cross', 'minecraft:block/pointed_dripstone_up_tip_merge', 'minecraft:cutout'),
}
FX = ['fx_water_orb', 'fx_fire_orb', 'fx_rock', 'fx_stone_cannon', 'fx_sand_orb', 'fx_light_orb', 'fx_icicle', 'fx_lamp_spirit']


def gen_models():
    for b, (parent, tex, rt) in BLOCKS.items():
        key = 'all' if parent == 'cube_all' else 'cross'
        m = {'parent': f'minecraft:block/{parent}', 'textures': {key: tex}}
        if rt:
            m['render_type'] = rt
        write_json(os.path.join(A, 'models', 'block', f'{b}.json'), m)
        write_json(os.path.join(A, 'blockstates', f'{b}.json'),
                   {'variants': {f'stable={s}': {'model': f'nve_arts:block/{b}'} for s in ('false', 'true')}})
    write_json(os.path.join(A, 'models', 'item', 'ice_blade.json'),
               {'parent': 'minecraft:item/handheld', 'textures': {'layer0': 'nve_arts:item/ice_blade'}})
    for it in ['wordless_treatise'] + FX:
        write_json(os.path.join(A, 'models', 'item', f'{it}.json'),
                   {'parent': 'minecraft:item/generated', 'textures': {'layer0': f'nve_arts:item/{it}'}})


# ------------------------------------------------------------------ datos
def gen_data():
    for s in ('earth', 'wind'):
        write_json(os.path.join(D, 'nve_arts', 'damage_type', f'{s}_magic.json'),
                   {'exhaustion': 0.0, 'message_id': f'{s}_magic', 'scaling': 'when_caused_by_living_non_player'})
    write_json(os.path.join(D, 'neoforge', 'tags', 'damage_type', 'is_magic.json'),
               {'values': ['nve_arts:earth_magic', 'nve_arts:wind_magic']})
    write_json(os.path.join(D, 'nve_arts', 'tags', 'item', 'earth_focus.json'), {'values': ['minecraft:amethyst_cluster']})
    write_json(os.path.join(D, 'nve_arts', 'tags', 'item', 'wind_focus.json'), {'values': ['minecraft:breeze_rod']})


# ------------------------------------------------------------------ pintura
S = 64  # lienzo de trabajo

PAL = {  # oscuro, brillante, núcleo
    'fire': ((46, 8, 2), (255, 128, 24), (255, 238, 170)),
    'water': ((4, 18, 52), (54, 140, 255), (200, 236, 255)),
    'ice': ((8, 30, 62), (130, 205, 255), (240, 252, 255)),
    'storm': ((22, 16, 44), (255, 222, 80), (255, 255, 225)),
    'wind': ((6, 38, 32), (110, 226, 186), (232, 255, 246)),
    'earth': ((34, 20, 8), (196, 142, 80), (244, 222, 172)),
    'sand': ((44, 32, 12), (230, 196, 120), (255, 244, 210)),
    'light': ((42, 34, 8), (255, 220, 120), (255, 255, 240)),
    'heal': ((8, 38, 20), (120, 240, 150), (240, 255, 236)),
    'mana': ((26, 10, 46), (168, 116, 255), (242, 224, 255)),
}


def lerp(a, b, t):
    return tuple(int(a[i] + (b[i] - a[i]) * t) for i in range(3))


def background(p1, p2=None):
    """Fondo oscuro con degradé diagonal (dos escuelas si es magia mixta), ruido y viñeta."""
    p2 = p2 or p1
    rnd = random.Random(sum(map(ord, p1 + p2)))
    img = Image.new('RGB', (S, S))
    px = img.load()
    for y in range(S):
        for x in range(S):
            t = (x + y) / (2 * S)
            base = lerp(PAL[p1][0], PAL[p2][0], t)
            hi = lerp(PAL[p1][1], PAL[p2][1], t)
            d = math.hypot(x - S / 2, y - S / 2) / (S * 0.72)
            k = max(0.0, 0.22 - 0.22 * d) + rnd.uniform(-0.025, 0.025)
            px[x, y] = lerp(base, hi, max(0.0, k))
    return img


def paint(img, mask, pal, glow=7, core=5, strength=1.0):
    """Pinta una figura: halo difuso, cuerpo brillante y núcleo claro."""
    dark, bright, light = PAL[pal]
    halo = mask.filter(ImageFilter.GaussianBlur(glow)).point(lambda v: int(v * 0.85 * strength))
    img.paste(Image.new('RGB', img.size, bright), (0, 0), halo)
    body = mask.filter(ImageFilter.GaussianBlur(1)).point(lambda v: int(v * strength))
    img.paste(Image.new('RGB', img.size, lerp(bright, light, 0.35)), (0, 0), body)
    if core:
        inner = mask.filter(ImageFilter.MinFilter(core if core % 2 else core + 1)).filter(ImageFilter.GaussianBlur(2))
        img.paste(Image.new('RGB', img.size, light), (0, 0), inner)
    return img


def new_mask():
    m = Image.new('L', (S, S), 0)
    return m, ImageDraw.Draw(m)


# ---- figuras (devuelven máscaras L de 64x64) ----
def m_orb(r=13, cx=36, cy=28, trail=True):
    m, d = new_mask()
    if trail:
        for i in range(6):
            rr = r * (0.9 - i * 0.13)
            ox, oy = cx - (i + 1) * 5.2, cy + (i + 1) * 5.2
            d.ellipse([ox - rr, oy - rr, ox + rr, oy + rr], fill=int(200 - i * 30))
    d.ellipse([cx - r, cy - r, cx + r, cy + r], fill=255)
    return m


def m_bigorb(rays=False):
    m, d = new_mask()
    if rays:
        for a in range(0, 360, 30):
            x, y = 32 + 30 * math.cos(math.radians(a)), 32 + 30 * math.sin(math.radians(a))
            d.line([32, 32, x, y], fill=170, width=4)
    d.ellipse([12, 12, 52, 52], fill=255)
    return m


def m_crescent(cx=32, cy=32, r=24, th=9, a0=200, a1=340):
    m, d = new_mask()
    d.arc([cx - r, cy - r, cx + r, cy + r], a0, a1, fill=255, width=th)
    d.arc([cx - r + 6, cy - r + 6, cx + r - 6, cy + r - 6], a0 + 15, a1 - 15, fill=140, width=3)
    return m


def m_pillar(w=16, top=6):
    m, d = new_mask()
    d.polygon([(32 - w / 2, 64), (32 - w / 2 + 2, top + 8), (32, top), (32 + w / 2 - 2, top + 8), (32 + w / 2, 64)], fill=255)
    d.ellipse([32 - w, 52, 32 + w, 64], fill=200)
    return m


def m_flames():
    m, d = new_mask()
    for x, h in ((12, 30), (24, 44), (36, 36), (48, 46), (58, 26)):
        d.polygon([(x - 9, 64), (x - 3, 64 - h * 0.6), (x, 64 - h), (x + 4, 64 - h * 0.55), (x + 9, 64)], fill=255)
    return m


def m_spikes(n=5, radial=False):
    m, d = new_mask()
    if radial:
        for i in range(10):
            a = math.radians(i * 36 + 18)
            tip = (32 + 30 * math.cos(a), 32 + 30 * math.sin(a))
            l = (32 + 8 * math.cos(a + 0.5), 32 + 8 * math.sin(a + 0.5))
            r = (32 + 8 * math.cos(a - 0.5), 32 + 8 * math.sin(a - 0.5))
            d.polygon([l, tip, r], fill=255)
        d.ellipse([22, 22, 42, 42], fill=255)
        return m
    xs = [6 + i * (52 / (n - 1)) for i in range(n)]
    for i, x in enumerate(xs):
        h = 22 + (i * 17 % 26)
        d.polygon([(x - 6, 62), (x, 62 - h - 10), (x + 6, 62)], fill=255)
    return m


def m_wall():
    m, d = new_mask()
    d.rectangle([4, 26, 60, 62], fill=255)
    for y in (36, 47):
        d.line([4, y, 60, y], fill=90, width=2)
    for y0, off in ((26, 0), (36, 9), (47, 0)):
        for x in range(4 + off, 60, 18):
            d.line([x, y0, x, y0 + 10], fill=90, width=2)
    return m


def m_sheet():
    m, d = new_mask()
    for i in range(7):
        x = 10 + i * 7.5
        d.line([x, 6, x + 4 * math.sin(i), 60], fill=170 + (i % 2) * 85, width=5)
    return m


def m_wave(rows=3, amp=7):
    m, d = new_mask()
    for r in range(rows):
        pts = [(x, 18 + r * 14 + amp * math.sin(x / 7 + r)) for x in range(0, 65, 2)]
        d.line(pts, fill=255 - r * 50, width=6)
    return m


def m_gust():
    m, d = new_mask()
    for i, (y, l) in enumerate(((16, 46), (30, 54), (44, 40))):
        pts = [(6 + t, y + 3 * math.sin(t / 6)) for t in range(0, l, 2)]
        d.line(pts, fill=255, width=5)
        ex, ey = pts[-1]
        d.arc([ex - 8, ey - 12, ex + 4, ey], 270, 120, fill=255, width=5)
    return m


def m_spiral(turns=2.6, horiz=False):
    m, d = new_mask()
    pts = []
    for i in range(240):
        t = i / 240
        a = t * turns * 2 * math.pi
        r = 4 + 24 * t
        pts.append((32 + r * math.cos(a), 32 + r * math.sin(a) * (0.55 if horiz else 1)))
    d.line(pts, fill=255, width=5)
    return m


def m_funnel():
    m, d = new_mask()
    for i in range(9):
        y = 6 + i * 6.5
        w = 28 - i * 3
        d.ellipse([32 - w + i, y - 3, 32 + w + i, y + 4], outline=255, width=4)
    return m


def m_burst(n=12, inner=8, outer=30):
    m, d = new_mask()
    for i in range(n):
        a = math.radians(i * 360 / n)
        d.line([32 + inner * math.cos(a), 32 + inner * math.sin(a), 32 + outer * math.cos(a), 32 + outer * math.sin(a)], fill=255, width=4)
    d.ellipse([22, 22, 42, 42], fill=255)
    return m


def m_rings():
    m, d = new_mask()
    for r, f in ((26, 150), (18, 210), (10, 255)):
        d.ellipse([32 - r, 32 - r, 32 + r, 32 + r], outline=f, width=4)
    return m


def m_arcs():
    m, d = new_mask()
    for r, f in ((12, 255), (22, 210), (32, 160)):
        d.arc([10 - r, 32 - r, 10 + r, 32 + r], -50, 50, fill=f, width=5)
    return m


def m_cloud(rain=False, bolt=False):
    m, d = new_mask()
    for cx, cy, r in ((20, 22, 12), (34, 16, 14), (46, 24, 11), (30, 28, 12)):
        d.ellipse([cx - r, cy - r, cx + r, cy + r], fill=255)
    if rain:
        for x in range(12, 56, 8):
            d.line([x, 40, x - 4, 58], fill=200, width=3)
    if bolt:
        d.line([(34, 34), (26, 46), (36, 46), (28, 62)], fill=255, width=5)
    return m


def m_bolt(big=True):
    m, d = new_mask()
    if big:
        d.polygon([(38, 2), (16, 36), (30, 36), (22, 62), (48, 24), (34, 24), (44, 2)], fill=255)
    else:
        d.line([(14, 10), (30, 28), (24, 34), (50, 54)], fill=255, width=6)
        for x, y in ((48, 14), (14, 48), (52, 36)):
            d.ellipse([x - 3, y - 3, x + 3, y + 3], fill=220)
    return m


def m_cross(sparkle=False, rays=False):
    m, d = new_mask()
    if rays:
        for a in range(0, 360, 45):
            d.line([32, 32, 32 + 30 * math.cos(math.radians(a + 22)), 32 + 30 * math.sin(math.radians(a + 22))], fill=150, width=3)
    d.rectangle([26, 10, 38, 54], fill=255)
    d.rectangle([10, 26, 54, 38], fill=255)
    if sparkle:
        for x, y in ((50, 12), (14, 50)):
            d.polygon([(x, y - 7), (x + 2, y), (x, y + 7), (x - 2, y)], fill=255)
            d.polygon([(x - 7, y), (x, y + 2), (x + 7, y), (x, y - 2)], fill=255)
    return m


def m_drop(cx=32, cy=36, r=16):
    m, d = new_mask()
    d.ellipse([cx - r, cy - r, cx + r, cy + r], fill=255)
    d.polygon([(cx - r * 0.86, cy - r * 0.5), (cx, cy - r * 2.1), (cx + r * 0.86, cy - r * 0.5)], fill=255)
    return m


def m_drops():
    m, d = new_mask()
    for i in range(8):
        a = math.radians(i * 45)
        x, y = 32 + 22 * math.cos(a), 32 + 22 * math.sin(a)
        d.ellipse([x - 5, y - 5, x + 5, y + 5], fill=255)
    d.ellipse([24, 24, 40, 40], fill=200)
    return m


def m_sword():
    m, d = new_mask()
    d.polygon([(58, 6), (54, 18), (22, 50), (14, 42), (46, 10)], fill=255)
    d.line([(10, 36), (28, 54)], fill=230, width=6)
    d.line([(16, 48), (6, 58)], fill=200, width=6)
    return m


def m_icicle(n=1):
    m, d = new_mask()
    starts = [(10, 54)] if n == 1 else [(8, 40), (20, 56), (4, 58)]
    for sx, sy in starts:
        d.polygon([(sx - 4, sy - 4), (sx + 4, sy + 4), (sx + 46 * (0.9 if n == 1 else 0.7), sy - 46 * (0.9 if n == 1 else 0.7))], fill=255)
    return m


def m_snowflake():
    m, d = new_mask()
    for a in range(0, 180, 60):
        r = math.radians(a)
        d.line([32 - 28 * math.cos(r), 32 - 28 * math.sin(r), 32 + 28 * math.cos(r), 32 + 28 * math.sin(r)], fill=255, width=5)
        for s in (-1, 1):
            bx, by = 32 + s * 18 * math.cos(r), 32 + s * 18 * math.sin(r)
            for off in (0.8, -0.8):
                d.line([bx, by, bx + s * 8 * math.cos(r + off), by + s * 8 * math.sin(r + off)], fill=255, width=4)
    return m


def m_mist():
    m, d = new_mask()
    for i, y in enumerate((14, 28, 42, 54)):
        d.rounded_rectangle([4 + (i % 2) * 8, y - 5, 60 - ((i + 1) % 2) * 8, y + 5], 5, fill=210)
    return m.filter(ImageFilter.GaussianBlur(3))


def m_rock(big=False, fall=False):
    m, d = new_mask()
    r = 20 if big else 15
    cx, cy = (34, 36) if fall else (32, 32)
    pts = [(cx + r * math.cos(a) * (0.8 + 0.25 * math.sin(a * 3)), cy + r * math.sin(a) * (0.8 + 0.25 * math.cos(a * 2)))
           for a in [i * math.pi / 5 for i in range(10)]]
    d.polygon(pts, fill=255)
    if fall:
        for x in (22, 32, 44):
            d.line([x, 4, x, 14], fill=170, width=3)
    return m


def m_shell():
    m, d = new_mask()
    d.polygon([(10, 44), (12, 30), (34, 20), (56, 26), (34, 46)], fill=255)
    for x in (16, 22):
        d.line([x, 30, x - 2, 44], fill=120, width=2)
    d.line([(4, 50), (16, 40)], fill=160, width=3)
    return m


def m_dome():
    m, d = new_mask()
    d.pieslice([6, 14, 58, 66], 180, 360, fill=255)
    d.rectangle([26, 46, 38, 64], fill=0)
    d.arc([6, 14, 58, 66], 180, 360, fill=255, width=4)
    return m


def m_ring_ground():
    m, d = new_mask()
    d.ellipse([4, 40, 60, 60], outline=255, width=5)
    d.ellipse([16, 45, 48, 55], fill=200)
    for x in (16, 32, 48):
        d.line([x, 50, x + 2, 30], fill=140, width=3)
    return m


def m_shield():
    m, d = new_mask()
    d.polygon([(32, 6), (54, 14), (52, 36), (32, 58), (12, 36), (10, 14)], outline=255, fill=120)
    d.line([(32, 12), (32, 50)], fill=255, width=3)
    return m


def m_cube():
    m, d = new_mask()
    f, b = [(10, 22), (40, 22), (40, 52), (10, 52)], [(24, 10), (54, 10), (54, 40), (24, 40)]
    for p in (f, b):
        d.polygon(p, outline=255, width=4)
    for a, c in zip(f, b):
        d.line([a, c], fill=255, width=4)
    return m


def m_lamps():
    m, d = new_mask()
    for x, y, r in ((18, 20, 7), (44, 16, 8), (34, 44, 9)):
        d.ellipse([x - r, y - r, x + r, y + r], fill=255)
    return m


def m_broken():
    m, d = new_mask()
    d.ellipse([10, 10, 54, 54], outline=255, width=6)
    d.ellipse([24, 24, 40, 40], fill=200)
    for a in (40, 160, 280):
        r = math.radians(a)
        d.line([32 + 14 * math.cos(r), 32 + 14 * math.sin(r), 32 + 32 * math.cos(r), 32 + 32 * math.sin(r)], fill=0, width=5)
    return m


def m_hand():
    m, d = new_mask()
    d.rounded_rectangle([18, 34, 46, 60], 8, fill=255)
    for i, x in enumerate((20, 27, 34, 41)):
        d.rounded_rectangle([x, 18 + (i in (0, 3)) * 5, x + 5, 40], 3, fill=255)
    for x in (22, 32, 42):
        d.line([x, 14, x + 3, 2], fill=160, width=3)
    return m


def m_stream(diag=True):
    m, d = new_mask()
    if diag:
        for w, f in ((14, 150), (8, 255)):
            d.line([(4, 60), (60, 8)], fill=f, width=w)
        d.ellipse([46, 0, 64, 18], fill=200)
    else:
        for x in (22, 32, 42):
            d.line([x, 0, x + (x - 32) * 0.3, 52], fill=255, width=7)
        d.ellipse([10, 48, 54, 62], fill=190)
    return m


def m_mud():
    m, d = new_mask()
    d.ellipse([4, 34, 60, 62], fill=200)
    for r in (20, 12, 5):
        d.ellipse([32 - r, 48 - r / 2, 32 + r, 48 + r / 2], outline=255, width=3)
    for x in (16, 46):
        d.ellipse([x - 4, 22, x + 4, 30], fill=255)
    return m


# hechizo -> (figura, paleta, paleta2)
ICONS = {
    'fire_bullet': (lambda: m_orb(), 'fire', None),
    'heat_hand': (m_hand, 'fire', None),
    'heat_island': (m_ring_ground, 'fire', None),
    'burning_place': (m_flames, 'fire', None),
    'flame_slice': (lambda: m_crescent(), 'fire', None),
    'flame_pillar': (lambda: m_pillar(18), 'fire', None),
    'ex_flame': (lambda: m_bigorb(), 'fire', None),
    'exodus_flame': (lambda: m_bigorb(True), 'fire', None),
    'magma_gush': (lambda: m_wave(2, 6), 'fire', 'earth'),
    'flash_over': (lambda: m_burst(16, 4, 31), 'fire', None),
    'water_ball': (lambda: m_orb(), 'water', None),
    'water_shield': (m_sheet, 'water', None),
    'ice_blade': (m_sword, 'ice', None),
    'waterfall': (lambda: m_stream(False), 'water', None),
    'water_cannon': (lambda: m_stream(True), 'water', None),
    'ice_pillar': (lambda: m_pillar(18), 'ice', None),
    'water_splash': (m_drops, 'water', None),
    'icicle_edge': (lambda: m_icicle(1), 'ice', None),
    'flood_flush': (lambda: m_wave(3, 7), 'water', None),
    'icicle_field': (lambda: m_spikes(6), 'ice', None),
    'icicle_break': (lambda: m_icicle(3), 'ice', None),
    'blizzard_storm': (lambda: m_spikes(radial=True), 'ice', None),
    'squall': (lambda: m_cloud(rain=True), 'water', None),
    'frost_nova': (m_rings, 'ice', 'wind'),
    'deep_mist': (m_mist, 'water', 'fire'),
    'cumulonimbus': (lambda: m_cloud(bolt=True), 'storm', 'water'),
    'absolute_zero': (m_snowflake, 'ice', None),
    'electric': (lambda: m_bolt(False), 'storm', None),
    'lightning': (lambda: m_bolt(True), 'storm', None),
    'wind_blast': (m_gust, 'wind', None),
    'vacuum_wave': (lambda: m_crescent(a0=150, a1=300), 'wind', None),
    'wind_bind': (m_rings, 'wind', None),
    'blast': (lambda: m_burst(10, 6, 28), 'wind', 'fire'),
    'sonic_blast': (m_arcs, 'wind', None),
    'tornado_impact': (lambda: m_spiral(3.2, True), 'wind', None),
    'bora_blast': (m_gust, 'wind', 'ice'),
    'violent_storm': (lambda: m_spiral(2.4), 'wind', None),
    'tornado': (m_funnel, 'wind', None),
    'rock_bullet': (lambda: m_rock(), 'earth', None),
    'earth_wall': (m_wall, 'earth', None),
    'sand_cloud': (lambda: m_cloud(), 'sand', None),
    'stone_cannon': (m_shell, 'earth', None),
    'earth_lance': (lambda: m_spikes(4), 'earth', None),
    'earth_pillar': (lambda: m_rock(True, True), 'earth', None),
    'quagmire': (m_mud, 'earth', 'water'),
    'earth_fortress': (m_dome, 'earth', None),
    'earth_hedgehog': (lambda: m_spikes(radial=True), 'earth', None),
    'sandstorm': (lambda: m_spiral(2.4), 'sand', None),
    'healing': (lambda: m_cross(), 'heal', None),
    'x_healing': (lambda: m_cross(sparkle=True), 'heal', None),
    'shine_healing': (lambda: m_cross(rays=True), 'light', None),
    'detoxification': (lambda: m_drop(), 'heal', None),
    'magic_shield': (m_shield, 'light', None),
    'physical_shield': (m_sheet, 'light', None),
    'exorcist_light': (lambda: m_orb(11, trail=False), 'light', None),
    'confinement_barrier': (m_cube, 'light', None),
    'lamplight_spirits': (m_lamps, 'light', 'mana'),
    'disturb_magic': (m_broken, 'mana', None),
}


def shrink(img, size=16):
    return img.resize((size, size), Image.LANCZOS)


def gen_spell_icons(ids):
    out = os.path.join(A, 'textures', 'gui', 'spell_icons')
    os.makedirs(out, exist_ok=True)
    missing = [i for i in ids if i not in ICONS]
    if missing:
        sys.exit(f'faltan iconos: {missing}')
    for sid, (fig, p1, p2) in ICONS.items():
        img = background(p1, p2)
        mask = fig()
        if p2:  # mitad y mitad: la figura se pinta en las dos paletas con un degradé
            grad = Image.linear_gradient('L').rotate(45, expand=False).resize((S, S))
            paint(img, ImageChops.multiply(mask, ImageChops.invert(grad)), p1)
            paint(img, ImageChops.multiply(mask, grad), p2)
        else:
            paint(img, mask, p1)
        shrink(img).save(os.path.join(out, f'{sid}.png'))


def sprite(mask, pal, size=16, glow=4):
    """Figura sobre fondo transparente (efectos y proyectiles)."""
    dark, bright, light = PAL[pal]
    rgb = Image.new('RGB', (S, S), dark)
    paint(rgb, mask, pal, glow=glow, core=7)
    alpha = ImageChops.lighter(mask, mask.filter(ImageFilter.GaussianBlur(glow)).point(lambda v: int(v * 0.8)))
    rgb.putalpha(alpha)
    # borde oscuro de 1 px para que se lea sobre cualquier fondo
    small = rgb.resize((size, size), Image.LANCZOS)
    a = small.getchannel('A').point(lambda v: 255 if v > 90 else (v if v > 30 else 0))
    small.putalpha(a)
    return small


def gen_effects():
    out = os.path.join(A, 'textures', 'mob_effect')
    os.makedirs(out, exist_ok=True)
    for name, fig, pal in (('soaked', m_drop, 'water'), ('mired', m_mud, 'earth'), ('frozen_solid', m_snowflake, 'ice'),
                           ('wind_bound', m_rings, 'wind'), ('paralyzed', lambda: m_bolt(True), 'storm'),
                           ('disturbed', m_broken, 'mana'), ('magic_shield', m_shield, 'light')):
        sprite(fig(), pal, 18, glow=3).save(os.path.join(out, f'{name}.png'))


def gen_fx():
    out = os.path.join(A, 'textures', 'item')
    os.makedirs(out, exist_ok=True)
    orb = lambda r=20: m_orb(r, 32, 32, False)
    for name, mask, pal in (('fx_water_orb', orb(), 'water'), ('fx_fire_orb', orb(), 'fire'), ('fx_sand_orb', orb(18), 'sand'),
                            ('fx_light_orb', orb(16), 'light'), ('fx_lamp_spirit', orb(12), 'light')):
        sprite(mask, pal, glow=6).save(os.path.join(out, f'{name}.png'))
    # roca, proyectil y carámbano: materia, no luz -> sin halo, con sombreado
    for name, fig, base, hi in (('fx_rock', lambda: m_rock(True).resize((74, 74)).crop((5, 5, 69, 69)), (92, 84, 76), (168, 156, 140)),
                                ('fx_stone_cannon', lambda: m_shell().resize((80, 80)).crop((8, 8, 72, 72)), (104, 92, 80), (196, 180, 156)),
                                ('fx_icicle', lambda: m_icicle(1), (120, 190, 240), (236, 250, 255))):
        mask = fig()
        img = Image.new('RGBA', (S, S), (0, 0, 0, 0))
        shade = Image.linear_gradient('L').rotate(135).resize((S, S))
        col = Image.composite(Image.new('RGB', (S, S), hi), Image.new('RGB', (S, S), base), shade)
        img.paste(Image.new('RGBA', (S, S), (40, 34, 30, 255)), (0, 0), mask.filter(ImageFilter.MaxFilter(7)))
        img.paste(col, (0, 0), mask)
        small = img.resize((16, 16), Image.LANCZOS)
        small.putalpha(small.getchannel('A').point(lambda v: 255 if v > 100 else 0))
        small.save(os.path.join(out, f'{name}.png'))


def pixel_art(rows, colors):
    img = Image.new('RGBA', (len(rows[0]), len(rows)), (0, 0, 0, 0))
    for y, row in enumerate(rows):
        for x, ch in enumerate(row):
            if ch != '.':
                img.putpixel((x, y), colors[ch])
    return img


def gen_items():
    out = os.path.join(A, 'textures', 'item')
    # Espada de hielo: hoja en diagonal, guarda escarchada, empuñadura de hielo oscuro.
    core = {}
    for i in range(6, 14):
        core[(i, 15 - i)] = 'c'
        core[(i + 1, 15 - i)] = 'b'
        core[(i, 14 - i)] = 'b'
    core[(14, 1)] = 'c'
    for p in ((3, 8), (4, 9), (5, 10), (6, 11), (7, 12)):
        core[p] = 'g'
    for p in ((4, 11), (3, 12), (2, 13)):
        core[p] = 'h'
    core[(1, 14)] = 'p'
    grid = [['.'] * 16 for _ in range(16)]
    for (x, y), ch in core.items():
        grid[y][x] = ch
    for (x, y) in list(core):
        for dx, dy in ((1, 0), (-1, 0), (0, 1), (0, -1)):
            nx, ny = x + dx, y + dy
            if 0 <= nx < 16 and 0 <= ny < 16 and grid[ny][nx] == '.':
                grid[ny][nx] = 'a'
    pixel_art([''.join(r) for r in grid], {
        'a': (24, 62, 110, 255), 'b': (138, 206, 250, 255), 'c': (232, 250, 255, 255), 'g': (86, 156, 216, 255),
        'h': (60, 92, 136, 255), 'p': (176, 228, 255, 255)}).save(os.path.join(out, 'ice_blade.png'))
    # Tratado sin palabras: tapa negra violácea, un sello dorado de una boca cerrada.
    book = [
        '................',
        '..kkkkkkkkkk....',
        '..kvvvvvvvvkw...',
        '..kvvvvvvvvkww..',
        '..kvvgggggvkww..',
        '..kvgvvvvgvkww..',
        '..kvgvyyvgvkww..',
        '..kvgyvvygvkww..',
        '..kvgvyyvgvkww..',
        '..kvgvvvvgvkww..',
        '..kvvgggggvkww..',
        '..kvvvvvvvvkww..',
        '..kvvvvvvvvkww..',
        '..kkkkkkkkkkww..',
        '...wwwwwwwwwww..',
        '................',
    ]
    pixel_art(book, {'k': (20, 10, 30, 255), 'v': (58, 28, 84, 255), 'g': (212, 170, 60, 255), 'y': (255, 226, 120, 255),
                     'w': (226, 218, 196, 255)}).save(os.path.join(out, 'wordless_treatise.png'))


def gen_walls():
    out = os.path.join(A, 'textures', 'entity')
    os.makedirs(out, exist_ok=True)
    n = 32
    # barrera: retícula hexagonal tenue, repetible
    bar = Image.new('RGBA', (n, n), (220, 240, 255, 40))
    px = bar.load()
    for y in range(n):
        for x in range(n):
            u, v = x / n * 2 * math.pi, y / n * 2 * math.pi
            h = max(abs(math.sin(u * 2)), abs(math.sin(u + v * 1.732 / 1.732)), abs(math.sin(u - v)))
            if h > 0.96:
                px[x, y] = (240, 250, 255, 200)
    bar.save(os.path.join(out, 'barrier.png'))
    # muro de agua: ondas verticales que se repiten
    wat = Image.new('RGBA', (n, n))
    px = wat.load()
    for y in range(n):
        for x in range(n):
            u, v = x / n * 2 * math.pi, y / n * 2 * math.pi
            s = 0.5 + 0.25 * math.sin(u * 3 + math.sin(v * 2) * 1.5) + 0.25 * math.sin(v * 4 + u)
            px[x, y] = (int(60 + 150 * s), int(140 + 100 * s), 255, int(120 + 110 * s))
    wat.save(os.path.join(out, 'water_wall.png'))


# Iron's pide un pergamino y un anillo de afinidad por escuela: dibujos propios con el color de cada una.
SCHOOL_ART = {'earth': ((150, 104, 56), (226, 180, 110), (92, 60, 30)), 'wind': ((70, 170, 140), (180, 245, 220), (30, 96, 80))}
SCROLL = [
    '................',
    '................',
    '...oooooooooo...',
    '..oPPPPPPPPPPo..',
    '..oPpppppppPPo..',
    '...opppppppPo...',
    '...opllllllpo...',
    '...opppppppPo...',
    '...opllllpppo...',
    '...opppppppPo...',
    '...oppppssppo...',
    '...opppsSSspo...',
    '..oPPPPPssPPPo..',
    '..oPPPPPPPPPPo..',
    '...oooooooooo...',
    '................',
]
RING = [
    '................',
    '................',
    '......oooo......',
    '.....oSSSSo.....',
    '.....oSssSo.....',
    '......oSSo......',
    '.....ommmmo.....',
    '....omMMMMmo....',
    '...omMo..oMmo...',
    '...omo....omo...',
    '...omo....omo...',
    '...omMo..oMmo...',
    '....omMMMMmo....',
    '.....ommmmo.....',
    '................',
    '................',
]


def gen_school_items():
    out = os.path.join(A, 'textures', 'item')
    for school, (mid, light, dark) in SCHOOL_ART.items():
        pixel_art(SCROLL, {'o': (60, 44, 30, 255), 'P': (214, 196, 160, 255), 'p': (238, 226, 196, 255), 'l': (150, 132, 104, 255),
                           's': mid + (255,), 'S': light + (255,)}).save(os.path.join(out, f'scroll_{school}.png'))
        pixel_art(RING, {'o': (40, 34, 30, 255), 'm': (176, 150, 70, 255), 'M': (236, 206, 110, 255),
                         's': mid + (255,), 'S': light + (255,)}).save(os.path.join(out, f'affinity_ring_{school}.png'))
        for it in (f'scroll_{school}', f'affinity_ring_{school}'):
            write_json(os.path.join(A, 'models', 'item', f'{it}.json'),
                       {'parent': 'minecraft:item/generated', 'textures': {'layer0': f'nve_arts:item/{it}'}})


def main():
    ids = gen_lang()
    gen_models()
    gen_data()
    gen_spell_icons(ids)
    gen_effects()
    gen_fx()
    gen_items()
    gen_walls()
    gen_school_items()
    print(f'{len(ids)} hechizos, recursos en {os.path.normpath(RES)}')


if __name__ == '__main__':
    main()
