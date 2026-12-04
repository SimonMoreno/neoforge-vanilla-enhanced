// NVE · Saberes (servidor): estudio de tratados, /saber, bestiario y lo que enseña cada guardián.
// La lógica de comprensión está en startup_scripts/nve_saberes.js (global.nve*).

// ---------- Estudio ----------
ItemEvents.rightClicked(e => {
  const id = String(e.item.id)
  const m = id.match(/^nve:tratado_([a-z]+)_([1-4])$/)
  if (!m) return
  const player = e.player
  const school = m[1]
  const tier = parseInt(m[2])
  const t = global.nveTag(player)
  const rank = t.getInt('r_' + school)
  const studied = t.getInt('s_' + school)
  player.addItemCooldown(e.item.item, 20)
  // Ojo: en KubeJS e.cancel() termina el handler, así que va al final de cada rama.
  if (rank >= tier || studied >= tier) {
    player.setStatusMessage(Text.translatable('nve.msg.known').gray())
    e.cancel()
  }
  if (tier > rank + 1) {
    player.setStatusMessage(Text.translatable('nve.msg.too_advanced', global.nveRankText(tier - 1), global.nveSchoolText(school)).red())
    e.cancel()
  }
  t.putInt('s_' + school, tier)
  player.getServer().runCommandSilent('playsound minecraft:item.book.page_turn player ' + player.getScoreboardName())
  if (!global.nveTryAdvance(player, school)) {
    player.tell(Text.translatable('nve.msg.studied', global.nveRankText(tier), global.nveSchoolText(school),
      String(t.getInt('p_' + school)), String(global.nvePractice[tier])).aqua())
  }
  e.cancel()
})

// ---------- Bestiario ----------
const NVE_BOSSES = {
  // Ascent: enseñan rango Avanzado (2). Summit: Santo (3). Pinnacle: Rey (4). null = la escuela que más te sirva.
  'twilightforest:naga': [2, 'nature'], 'twilightforest:lich': [2, 'blood'], 'twilightforest:minoshroom': [2, 'nature'],
  'mowziesmobs:ferrous_wroughtnaut': [2, null], 'mowziesmobs:umvuthi': [2, 'holy'], 'irons_spellbooks:dead_king': [2, 'blood'],
  'aether:slider': [2, null], 'born_in_chaos_v1:lord_pumpkinhead': [2, 'fire'], 'born_in_chaos_v1:krampus': [2, 'ice'],
  'born_in_chaos_v1:lifestealer_true_form': [2, 'blood'],
  'minecraft:wither': [3, 'blood'], 'minecraft:elder_guardian': [3, null], 'twilightforest:hydra': [3, 'fire'],
  'twilightforest:knight_phantom': [3, null], 'twilightforest:ur_ghast': [3, 'fire'], 'twilightforest:alpha_yeti': [3, 'ice'],
  'mowziesmobs:frostmaw': [3, 'ice'], 'mowziesmobs:sculptor': [3, 'nature'], 'aether:valkyrie_queen': [3, 'lightning'],
  'irons_spellbooks:fire_boss': [3, 'fire'], 'cataclysm:netherite_monstrosity': [3, 'fire'], 'cataclysm:ender_guardian': [3, 'ender'],
  'minecraft:ender_dragon': [4, 'ender'], 'twilightforest:snow_queen': [4, 'ice'], 'aether:sun_spirit': [4, 'holy'],
  'cataclysm:ignis': [4, 'fire'], 'cataclysm:the_leviathan': [4, null], 'cataclysm:the_harbinger': [4, 'lightning'],
  'cataclysm:ancient_remnant': [4, 'nature'], 'cataclysm:maledictus': [4, null], 'cataclysm:scylla': [4, 'lightning']
}
// Magos errantes: enseñan lo básico de su escuela (Intermedio) a veces.
const NVE_MAGES = {
  'irons_spellbooks:pyromancer': 'fire', 'irons_spellbooks:cryomancer': 'ice', 'irons_spellbooks:necromancer': 'blood',
  'irons_spellbooks:archevoker': 'evocation', 'irons_spellbooks:apothecarist': 'nature', 'irons_spellbooks:cultist': 'ender'
}
const NVE_BEAST_STEPS = [10, 40, 120]
const NVE_BOSS_STEPS = [1, 3, 6]

function nveBeastTier(kills, boss) {
  const steps = boss ? NVE_BOSS_STEPS : NVE_BEAST_STEPS
  let tier = 0
  while (tier < 3 && kills >= steps[tier]) tier++
  return tier
}

function nveKills(player) {
  const t = global.nveTag(player)
  const k = t.getCompound('kills')
  if (!t.contains('kills')) t.put('kills', k)
  return k
}

// Escuela que más le sirve al jugador para un tratado de ese rango: la que ya está lista para estudiarlo.
function nvePickSchool(player, tier) {
  const t = global.nveTag(player)
  const ready = global.nveSchools.filter(s => t.getInt('r_' + s) >= tier - 1 && t.getInt('s_' + s) < tier)
  const pool = ready.length > 0 ? ready : global.nveSchools
  return pool[Math.floor(Math.random() * pool.length)]
}

EntityEvents.death(e => {
  const player = e.source.player
  if (!player || e.entity.isPlayer()) return
  const type = String(e.entity.type)
  const boss = NVE_BOSSES[type]
  const kills = nveKills(player)
  const n = kills.getInt(type) + 1
  kills.putInt(type, n)
  const before = nveBeastTier(n - 1, !!boss)
  const after = nveBeastTier(n, !!boss)
  if (after > before) {
    player.tell(Text.translatable('nve.msg.bestiary', e.entity.getType().getDescription(), String(after * 5), String(after * 5)).green())
  }
  if (boss) {
    const school = boss[1] || nvePickSchool(player, boss[0])
    e.entity.spawnAtLocation(Item.of('nve:tratado_' + school + '_' + boss[0]))
  } else if (NVE_MAGES[type] && Math.random() < 0.3) {
    e.entity.spawnAtLocation(Item.of('nve:tratado_' + NVE_MAGES[type] + '_1'))
  }
})

EntityEvents.beforeHurt(e => {
  const victim = e.entity
  const attacker = e.source.actual
  if (!attacker || !victim) return
  if (attacker.isPlayer() && !victim.isPlayer()) {
    const type = String(victim.type)
    const tier = nveBeastTier(nveKills(attacker).getInt(type), !!NVE_BOSSES[type])
    if (tier > 0) e.setDamage(e.damage * (1 + 0.05 * tier))
  } else if (victim.isPlayer() && !attacker.isPlayer()) {
    const type = String(attacker.type)
    const tier = nveBeastTier(nveKills(victim).getInt(type), !!NVE_BOSSES[type])
    if (tier > 0) e.setDamage(e.damage * (1 - 0.05 * tier))
  }
})

// ---------- /saber ----------
ServerEvents.commandRegistry(e => {
  const Commands = e.commands
  e.register(Commands.literal('saber').executes(ctx => {
    const player = ctx.source.player
    if (!player) return 0
    const t = global.nveTag(player)
    player.tell(Text.translatable('nve.cmd.header').gold())
    global.nveSchools.forEach(s => {
      const r = t.getInt('r_' + s)
      const p = t.getInt('p_' + s)
      let next = Text.of('')
      if (r < 4) {
        const need = t.getInt('s_' + s) >= r + 1 ? Text.of('') : Text.translatable('nve.cmd.need_text', global.nveRankText(r + 1))
        next = Text.translatable('nve.cmd.next', String(global.nvePractice[r + 1]), need)
      }
      player.tell(Text.translatable('nve.cmd.line', Text.translatable('school.irons_spellbooks.' + s), global.nveRankText(r), String(p), next))
    })
    player.tell(Text.translatable('nve.cmd.eldritch').darkGray())
    const kills = nveKills(player)
    const keys = []
    kills.getAllKeys().forEach(k => keys.push(String(k)))
    keys.sort((a, b) => kills.getInt(b) - kills.getInt(a))
    if (keys.length > 0) {
      player.tell(Text.translatable('nve.cmd.beast').gold())
      keys.slice(0, 8).forEach(k => {
        const name = Text.translatable('entity.' + k.replace(':', '.'))
        player.tell(Text.translatable('nve.cmd.beast_line', name, String(kills.getInt(k)), String(nveBeastTier(kills.getInt(k), !!NVE_BOSSES[k]))))
      })
    }
    return 1
  }))
})

// ---------- Bienvenida ----------
PlayerEvents.loggedIn(e => {
  const player = e.player
  const t = global.nveTag(player)
  if (t.getBoolean('book')) return
  t.putBoolean('book', true)
  player.give(Item.of('patchouli:guide_book[patchouli:book="patchouli:saberes"]'))
  player.tell(Text.translatable('nve.msg.welcome').gold())
})
