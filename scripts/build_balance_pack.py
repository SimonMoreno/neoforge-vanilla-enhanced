"""Regenera config/paxi (datapack nve_balance + resourcepack nve_assets) a partir de los jars de Apotheosis y Enhanced Celestials.
Uso: python -I scripts/build_balance_pack.py  (desde la raíz de la instancia)"""
import json, zipfile, os, sys
sys.stdout.reconfigure(encoding='utf-8')
root = 'config/paxi/datapacks/nve_balance'
rp = 'config/paxi/resourcepacks/nve_assets'
def w(path, obj):
    os.makedirs(os.path.dirname(path), exist_ok=True)
    json.dump(obj, open(path, 'w', encoding='utf-8', newline='\n'), indent=2, ensure_ascii=False)
w(f'{root}/pack.mcmeta', {'pack': {'pack_format': 48, 'description': 'NVE: progresion no lineal y balance'}})
w(f'{rp}/pack.mcmeta', {'pack': {'pack_format': 34, 'description': 'NVE: textos de progresion y arreglos de modelos'}})
apo = zipfile.ZipFile('mods/Apotheosis-1.21.1-8.9.0.jar')
bosses = {
 'ascent': ['twilightforest:naga', 'twilightforest:lich', 'twilightforest:minoshroom', 'mowziesmobs:ferrous_wroughtnaut',
            'mowziesmobs:umvuthi', 'irons_spellbooks:dead_king', 'aether:slider', 'born_in_chaos_v1:lord_pumpkinhead',
            'born_in_chaos_v1:krampus', 'born_in_chaos_v1:lifestealer_true_form'],
 'summit': ['minecraft:wither', 'minecraft:elder_guardian', 'twilightforest:hydra', 'twilightforest:knight_phantom',
            'twilightforest:ur_ghast', 'twilightforest:alpha_yeti', 'mowziesmobs:frostmaw', 'mowziesmobs:sculptor',
            'aether:valkyrie_queen', 'irons_spellbooks:fire_boss', 'cataclysm:netherite_monstrosity', 'cataclysm:ender_guardian'],
 'pinnacle': ['minecraft:ender_dragon', 'twilightforest:snow_queen', 'aether:sun_spirit', 'cataclysm:ignis',
              'cataclysm:the_leviathan', 'cataclysm:the_harbinger', 'cataclysm:ancient_remnant', 'cataclysm:maledictus',
              'cataclysm:scylla'],
}
old_kill = {'ascent': 'kill_apothic_invader', 'summit': 'kill_wither', 'pinnacle': 'kill_ender_dragon'}
for tier, ids in bosses.items():
    w(f'{root}/data/nve/tags/entity_type/{tier}_bosses.json', {'replace': False, 'values': [{'id': i, 'required': False} for i in ids]})
    adv = json.loads(apo.read(f'data/apotheosis/advancement/progression/{tier}.json'))
    crit = adv['criteria']; ok = old_kill[tier]
    kill = {'trigger': 'minecraft:player_killed_entity', 'conditions': {'entity': [{'condition': 'minecraft:entity_properties', 'entity': 'this', 'predicate': {'type': f'#nve:{tier}_bosses'}}]}}
    crit['kill_boss'] = kill
    reqs = [r for r in adv['requirements'] if r != [ok]]
    if tier == 'ascent':   # invasor O cualquier jefe de la lista
        reqs.append([ok, 'kill_boss'])
    else:
        del crit[ok]; reqs.append(['kill_boss'])
    adv['requirements'] = reqs
    w(f'{root}/data/apotheosis/advancement/progression/{tier}.json', adv)
# Enhanced Celestials: lunas de sangre menos frecuentes, menos picos de entidades, mas recompensa
ec = zipfile.ZipFile('mods/Enhanced-Celestials-NeoForge-1.21.1-6.0.2.6.jar')
tune = {'blood_moon': (0.07, 6, 1.75, 1.25), 'super_blood_moon': (0.03, 30, 2.5, 1.75)}
for ev, (ch, gap, mult, xp) in tune.items():
    p = f'data/enhancedcelestials/enhancedcelestials/lunar/event/{ev}.json'
    d = json.loads(ec.read(p))
    o = d['dimension_chances']['minecraft:overworld']; o['chance'] = ch; o['min_number_of_nights_between'] = gap
    d['mob_settings']['spawn_category_multiplier']['monster'] = mult
    d['xp_amplifier'] = xp
    w(f'{root}/{p}', d)
lang = {
 'advancements.apotheosis.progression.ascent.desc': 'Equip a full set of Uncommon gear and slay an Invader or any early boss (Naga, Lich, Minoshroom, Wroughtnaut, Umvuthi, Dead King, Slider, Pumpkinhead, Krampus...)',
 'advancements.apotheosis.progression.ascent.criteria.kill_boss': 'Slay an early boss',
 'advancements.apotheosis.progression.summit.desc': 'Equip a full set of Rare gear and slay a mid-game boss: Wither, Elder Guardian, Hydra, Knight Phantom, Ur-Ghast, Frostmaw, Valkyrie Queen, Tyros, Netherite Monstrosity...',
 'advancements.apotheosis.progression.summit.criteria.kill_boss': 'Slay a mid-game boss',
 'advancements.apotheosis.progression.pinnacle.desc': 'Equip a full set of Epic gear and slay a legendary foe: Ender Dragon, Snow Queen, Sun Spirit, Ignis, Leviathan, Harbinger, Ancient Remnant, Maledictus or Scylla',
 'advancements.apotheosis.progression.pinnacle.criteria.kill_boss': 'Slay a legendary boss',
}
es = {
 'advancements.apotheosis.progression.ascent.desc': 'Equipá un set completo Poco Común y vencé a un Invasor o a cualquier jefe temprano (Naga, Liche, Minoshroom, Wroughtnaut, Umvuthi, Rey Muerto, Slider, Pumpkinhead, Krampus...)',
 'advancements.apotheosis.progression.ascent.criteria.kill_boss': 'Vencer a un jefe temprano',
 'advancements.apotheosis.progression.summit.desc': 'Equipá un set completo Raro y vencé a un jefe intermedio: Wither, Guardián Anciano, Hidra, Caballero Fantasma, Ur-Ghast, Frostmaw, Reina Valquiria, Tyros, Monstruosidad de Netherita...',
 'advancements.apotheosis.progression.summit.criteria.kill_boss': 'Vencer a un jefe intermedio',
 'advancements.apotheosis.progression.pinnacle.desc': 'Equipá un set completo Épico y vencé a un enemigo legendario: Dragón del End, Reina de las Nieves, Espíritu Solar, Ignis, Leviatán, Heraldo, Remanente Ancestral, Maledictus o Scylla',
 'advancements.apotheosis.progression.pinnacle.criteria.kill_boss': 'Vencer a un jefe legendario',
}
w(f'{rp}/assets/apotheosis/lang/en_us.json', lang)
for l in ('es_es', 'es_ar', 'es_mx'): w(f'{rp}/assets/apotheosis/lang/{l}.json', es)
print('ok')
