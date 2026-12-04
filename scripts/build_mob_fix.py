"""Genera resourcepacks/NVE Mob Fix.zip a partir de los packs que ya tenés instalados.

Problema: EFA (Excalibur x Fresh Animations) trae modelos de esqueleto, stray, esqueleto wither y ghast pensados
para las texturas de Excalibur (64x32), pero no trae esas texturas. mobs-refreshed-fa está más arriba que Excalibur
y gana con texturas de 64x64 de otro layout: el esqueleto se ve sin cuerpo y el ghast con la piel corrida.
Las calaveras tienen el problema inverso (modelo de mobs-refreshed con textura de Excalibur).

Este pack va justo arriba de mobs-refreshed-fa y debajo de Freshly Modded y EFA, y repone:
- las texturas de Excalibur para esos cuatro mobs (y su capa de stray),
- el modelo de capa de stray de Fresh Animations (el de mobs-refreshed espera su propia textura),
- la calavera de esqueleto wither de Excalibur y una calavera de esqueleto con layout vanilla 64x32,
- los modelos de Fresh Animations para enderman, endermite, hoglin, zoglin, strider, silverfish y la cabeza de creeper:
  ahí mobs-refreshed gana con el modelo, pero EFA gana con la textura (de Excalibur), y no coinciden.

No se commitea (contiene archivos de otros packs). Uso: python -I scripts/build_mob_fix.py
"""
import glob, json, os, sys, zipfile

sys.stdout.reconfigure(encoding='utf-8')
RP = 'resourcepacks'
def pack(pattern):
    hits = sorted(glob.glob(os.path.join(RP, pattern)))
    if not hits:
        sys.exit(f'falta el resourcepack {pattern}')
    return zipfile.ZipFile(hits[-1])

ex, fa, mr = pack('Excalibur_V1*.zip'), pack('FreshAnimations_v*.zip'), pack('mobs-refreshed-fa-*.zip')
T = 'assets/minecraft/textures/entity/'
C = 'assets/minecraft/optifine/cem/'
files = {}
for p in ['skeleton/skeleton.png', 'skeleton/stray.png', 'skeleton/stray_overlay.png', 'skeleton/wither_skeleton.png',
          'skeleton/wither_skeleton_scabbard.png', 'ghast/ghast.png', 'ghast/ghast_shooting.png',
          'ghast/ghast_shooting_emit.png']:
    if T + p in ex.namelist():
        files[T + p] = ex.read(T + p)
files[C + 'stray_outer.jem'] = fa.read(C + 'stray_outer.jem')
# El caso inverso: mobs-refreshed trae modelos de más resolución, pero EFA pisa sus texturas con las de Excalibur
# (layout de Fresh Animations). Volvemos al modelo de Fresh Animations, que es el que esas texturas esperan.
for m in ['enderman', 'endermite', 'head_creeper', 'hoglin', 'zoglin', 'strider', 'silverfish']:
    files[C + m + '.jem'] = fa.read(C + m + '.jem')
# El silverfish base de mobs-refreshed no tiene par en EFA, pero sus variantes de altura sí: todo a Excalibur
files[T + 'silverfish.png'] = ex.read(T + 'silverfish.png')
files[C + 'head_wither_skeleton.jem'] = ex.read(C + 'head_wither_skeleton.jem')
# Calavera de esqueleto: misma geometría que la de mobs-refreshed pero con el layout vanilla de 64x32
head = json.loads(mr.read(C + 'head_skeleton.jem'))
head['textureSize'] = [64, 32]
for m in head['models']:
    m['boxes'] = [dict(b, textureOffset=[0, 0]) for b in m.get('boxes', [])[:1]]
files[C + 'head_skeleton.jem'] = json.dumps(head, indent=1).encode()
files['pack.mcmeta'] = json.dumps({'pack': {'pack_format': 34, 'supported_formats': [15, 64],
    'description': 'NVE: texturas de Excalibur para los modelos de EFA (esqueletos, ghast)'}}, indent=1).encode()

out = os.path.join(RP, 'NVE Mob Fix.zip')
with zipfile.ZipFile(out, 'w', zipfile.ZIP_DEFLATED) as z:
    for n, b in sorted(files.items()):
        z.writestr(n, b)
print(out, len(files), 'archivos')
