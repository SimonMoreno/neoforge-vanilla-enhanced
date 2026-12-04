// NVE · Saberes: la magia de Iron's Spells se comprende, no se sube de nivel.
// - Pergamino = encantamiento escrito: cualquiera lo recita. Da práctica (x2).
// - Libro o espada imbuida = dominio: el rango de la escuela limita el nivel (rareza) del hechizo.
// - Rango = tratado leído (estudio) + lanzamientos de la escuela (práctica). Ver docs/MUNDO.md.
// Los datos viven en PlayerPersisted (sobreviven a la muerte).

const SpellRegistry = Java.loadClass('io.redspace.ironsspellbooks.api.registry.SpellRegistry')

// earth y wind son escuelas del addon nve_arts (Las Seis Escuelas); 'ice' se muestra como Agua (Hidromancia).
global.nveSchools = ['fire', 'ice', 'lightning', 'holy', 'ender', 'blood', 'evocation', 'nature', 'earth', 'wind']
global.nvePractice = [0, 15, 60, 200, 500]

global.nveTag = function (player) {
  const root = player.getPersistentData()
  const pp = root.getCompound('PlayerPersisted')
  if (!root.contains('PlayerPersisted')) root.put('PlayerPersisted', pp)
  const t = pp.getCompound('nve')
  if (!pp.contains('nve')) pp.put('nve', t)
  return t
}

global.nveRankText = function (r) { return Text.translatable('nve.rank.' + r) }
global.nveSchoolText = function (s) { return Text.translatable('nve.school.' + s) }

// Sube de rango mientras haya estudio y práctica suficientes. Devuelve true si subió.
global.nveTryAdvance = function (player, school) {
  const t = global.nveTag(player)
  let r = t.getInt('r_' + school)
  const studied = t.getInt('s_' + school)
  const p = t.getInt('p_' + school)
  let up = false
  while (r < 4 && studied >= r + 1 && p >= global.nvePractice[r + 1]) {
    r++
    up = true
    t.putInt('r_' + school, r)
    player.tell(Text.translatable('nve.msg.rank_up', global.nveSchoolText(school), global.nveRankText(r)).gold())
    const name = player.getScoreboardName()
    const server = player.getServer()
    server.runCommandSilent('advancement grant ' + name + ' only nve:saberes/' + school + '_' + r)
    server.runCommandSilent('playsound minecraft:ui.toast.challenge_complete player ' + name)
  }
  return up
}

function nveSchoolOf(schoolType) {
  const id = schoolType.getId()
  const ns = String(id.getNamespace())
  if (ns !== 'irons_spellbooks' && ns !== 'nve_arts') return null
  const path = String(id.getPath())
  return global.nveSchools.indexOf(path) >= 0 ? path : null
}

function nveIsMastery(source) {
  const s = String(source)
  return s === 'SPELLBOOK' || s === 'SWORD'
}

// Antes de lanzar: si ni la forma más débil del hechizo está al alcance, falla.
NativeEvents.onEvent('io.redspace.ironsspellbooks.api.events.SpellPreCastEvent', e => {
  try { nvePreCast(e) } catch (err) { console.error('NVE precast: ' + err) }
})
function nvePreCast(e) {
  const player = e.getEntity()
  if (player.level.isClientSide() || player.isCreative()) return
  if (!nveIsMastery(e.getCastSource())) return
  const school = nveSchoolOf(e.getSchoolType())
  if (!school) return
  const spell = SpellRegistry['getSpell(java.lang.String)'](String(e.getSpellId()))
  const rank = global.nveTag(player).getInt('r_' + school)
  if (spell.getMinRarity() > rank) {
    e.setCanceled(true)
    player.setStatusMessage(Text.translatable('nve.msg.cannot_cast', spell.getDisplayName(player),
      global.nveSchoolText(school), global.nveRankText(spell.getMinRarity())).red())
  }
}

// Al lanzar: el dominio limita el nivel; todo lanzamiento cuenta como práctica.
NativeEvents.onEvent('io.redspace.ironsspellbooks.api.events.SpellOnCastEvent', e => {
  try { nveOnCast(e) } catch (err) { console.error('NVE oncast: ' + err) }
})
function nveOnCast(e) {
  const player = e.getEntity()
  if (player.level.isClientSide()) return
  const school = nveSchoolOf(e.getSchoolType())
  if (!school) return
  const source = e.getCastSource()
  const t = global.nveTag(player)
  if (nveIsMastery(source) && !player.isCreative()) {
    const spell = SpellRegistry['getSpell(java.lang.String)'](String(e.getSpellId()))
    const rank = t.getInt('r_' + school)
    let lvl = e.getSpellLevel()
    while (lvl > spell.getMinLevel() && spell.getRarity(lvl).getValue() > rank) lvl--
    if (lvl < e.getSpellLevel()) {
      e.setSpellLevel(lvl)
      e.setManaCost(Math.min(e.getManaCost(), spell.getManaCost(lvl)))
      player.setStatusMessage(Text.translatable('nve.msg.capped', global.nveSchoolText(school), spell.getDisplayName(player), String(lvl)).yellow())
    }
  }
  const gain = String(source) === 'SCROLL' ? 2 : (nveIsMastery(source) ? 1 : 0)
  if (gain > 0) {
    t.putInt('p_' + school, t.getInt('p_' + school) + gain)
    global.nveTryAdvance(player, school)
  }
}

StartupEvents.registry('item', e => {
  const rarity = ['uncommon', 'rare', 'epic', 'epic']
  global.nveSchools.forEach(s => {
    for (let t = 1; t <= 4; t++) {
      e.create('nve:tratado_' + s + '_' + t)
        .maxStackSize(1)
        .rarity(rarity[t - 1])
        .glow(t === 4)
        .tooltip(Text.translatable('nve.tratado.lore.' + s).gray().italic())
        .tooltip(Text.translatable('nve.tratado.tip', Text.translatable('nve.rank.' + t), Text.translatable('nve.school.' + s)).darkAqua())
        .tooltip(Text.translatable('nve.tratado.tip2').darkGray())
    }
  })
})
