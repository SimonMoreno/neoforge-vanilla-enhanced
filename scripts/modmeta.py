import zipfile, sys, os, re, json, tomllib
d = sys.argv[1]
out = {}
for f in sorted(os.listdir(d)):
    if not f.endswith('.jar'): continue
    p = os.path.join(d, f)
    try:
        z = zipfile.ZipFile(p)
    except Exception as e:
        out[f] = {'err': str(e)}; continue
    names = set(z.namelist())
    rec = {'size_kb': os.path.getsize(p)//1024}
    toml = None
    for t in ('META-INF/neoforge.mods.toml', 'META-INF/mods.toml'):
        if t in names:
            toml = t; break
    if toml:
        rec['loader'] = 'neo' if 'neoforge' in toml else 'forge-toml'
        raw = z.read(toml).decode('utf-8', 'replace')
        try:
            data = tomllib.loads(raw)
        except Exception as e:
            data = {}
            rec['tomlerr'] = str(e)[:80]
        mods = data.get('mods', [])
        rec['ids'] = [(m.get('modId'), str(m.get('version'))) for m in mods]
        if rec['ids'] and '${' in rec['ids'][0][1] or (rec['ids'] and rec['ids'][0][1] in ('None','${file.jarVersion}')):
            mf = z.read('META-INF/MANIFEST.MF').decode('utf-8','replace') if 'META-INF/MANIFEST.MF' in names else ''
            m = re.search(r'Implementation-Version:\s*(\S+)', mf)
            if m: rec['ids'] = [(i, m.group(1)) for i,_ in rec['ids']]
        deps = []
        for k, v in (data.get('dependencies') or {}).items():
            for dep in v:
                typ = dep.get('type', 'required' if dep.get('mandatory', True) else 'optional')
                if str(typ).lower() in ('required',) or dep.get('mandatory') is True:
                    if dep.get('modId') not in ('minecraft', 'neoforge', 'forge', 'java'):
                        deps.append(f"{dep.get('modId')}{dep.get('versionRange','')}")
                if str(typ).lower() in ('incompatible','discouraged'):
                    deps.append(f"!{typ[:5]}:{dep.get('modId')}{dep.get('versionRange','')}")
                if dep.get('modId') == 'minecraft':
                    rec['mc'] = dep.get('versionRange')
        rec['deps'] = sorted(set(deps))
        rec['mixins'] = len([n for n in names if n.endswith('.mixins.json') or (n.endswith('.json') and 'mixin' in n.lower() and '/' not in n)])
    elif 'fabric.mod.json' in names:
        rec['loader'] = 'FABRIC'
        try:
            fj = json.loads(z.read('fabric.mod.json').decode('utf-8','replace'), strict=False)
            rec['ids'] = [(fj.get('id'), fj.get('version'))]
            rec['deps'] = sorted(k for k in (fj.get('depends') or {}) if k not in ('minecraft','fabricloader','java'))
            rec['mc'] = (fj.get('depends') or {}).get('minecraft')
        except Exception as e:
            rec['err'] = str(e)[:80]
    else:
        rec['loader'] = 'none'
        if 'pack.mcmeta' in names: rec['loader'] = 'datapack-jar'
    out[f] = rec
json.dump(out, open(sys.argv[2], 'w'), indent=0)
# compact print
for f, r in out.items():
    ids = ','.join(f"{i}@{v}" for i, v in r.get('ids', [])) if r.get('ids') else ''
    print(f"{r.get('loader','?')[:5]}|{ids}|mc={r.get('mc','')}|deps={' '.join(r.get('deps',[]))}|{r.get('size_kb')}k{'|ERR '+r['err'] if 'err' in r else ''}{'|TOMLERR' if 'tomlerr' in r else ''}")
