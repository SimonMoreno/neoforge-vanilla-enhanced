"""Check required deps / incompatibilities / MC range over a set of jars (incl. jar-in-jar)."""
import zipfile, io, os, sys, re, tomllib, json
sys.stdout.reconfigure(encoding='utf-8')
def vkey(v):
    v = re.sub(r'^(?:mc)?1\.21(?:\.\d)?[-+]', '', str(v).strip())
    parts = re.split(r'[.\-+_]', v)
    out = []
    for p in parts:
        m = re.match(r'(\d+)(.*)', p)
        out.append((0, int(m.group(1)), m.group(2)) if m else (-1, 0, p))
    return out
def cmp(a, b):
    ka, kb = vkey(a), vkey(b)
    for x, y in zip(ka, kb):
        if x != y: return -1 if x < y else 1
    return (len(ka) > len(kb)) - (len(ka) < len(kb))
def inrange(ver, rng):
    rng = (rng or '').strip()
    if rng in ('', '*') or ver in (None, 'None') or '${' in str(ver): return True
    if rng[0] not in '[(':  # soft requirement
        return cmp(ver, rng) >= 0
    ok = False
    for part in re.findall(r'[\[(][^\])]*[\])]', rng):
        lo_inc, hi_inc = part[0] == '[', part[-1] == ']'
        body = part[1:-1]
        if ',' not in body:
            ok |= cmp(ver, body.strip()) == 0; continue
        lo, hi = [x.strip() for x in body.split(',', 1)]
        c1 = True if not lo else (cmp(ver, lo) >= 0 if lo_inc else cmp(ver, lo) > 0)
        c2 = True if not hi else (cmp(ver, hi) <= 0 if hi_inc else cmp(ver, hi) < 0)
        ok |= c1 and c2
    return ok
provided, reqs = {}, []
def scan(name, data, owner):
    try: z = zipfile.ZipFile(io.BytesIO(data))
    except Exception: return
    n = set(z.namelist())
    mf = z.read('META-INF/MANIFEST.MF').decode('utf-8', 'replace') if 'META-INF/MANIFEST.MF' in n else ''
    implv = (re.search(r'Implementation-Version:\s*(\S+)', mf) or [None, None])[1]
    for t in ('META-INF/neoforge.mods.toml', 'META-INF/mods.toml'):
        if t in n:
            try: d = tomllib.loads(z.read(t).decode('utf-8', 'replace'))
            except Exception as e: print('TOMLERR', name, e); break
            for m in d.get('mods', []):
                v = str(m.get('version'))
                if '${' in v: v = implv or v
                (provided.__setitem__(m['modId'], (v, owner)) if m['modId'] not in provided or cmp(v, provided[m['modId']][0]) > 0 else None)
            for mid, deps in (d.get('dependencies') or {}).items():
                for dep in deps:
                    typ = str(dep.get('type', 'required' if dep.get('mandatory', True) else 'optional')).lower()
                    if typ in ('required', 'incompatible', 'optional'):
                        reqs.append((owner, mid, dep.get('modId'), dep.get('versionRange', ''), typ, dep.get('side', 'BOTH')))
            break
    if 'fabric.mod.json' in n:
        try:
            fj = json.loads(z.read('fabric.mod.json').decode('utf-8', 'replace'), strict=False)
            provided.setdefault(fj['id'], (fj.get('version'), owner))
            for p in fj.get('provides', []): provided.setdefault(p, (fj.get('version'), owner))
        except Exception: pass
    for x in n:
        if x.startswith('META-INF/jarjar/') and x.endswith('.jar') or x.startswith('META-INF/jars/') and x.endswith('.jar'):
            scan(x, z.read(x), owner)
files = [os.path.join(sys.argv[1], f) for f in os.listdir(sys.argv[1]) if f.endswith('.jar')]
for f in files: scan(f, open(f, 'rb').read(), os.path.basename(f))
provided.update({'minecraft': ('1.21.1', 'mc'), 'neoforge': (sys.argv[2], 'nf'), 'forge': (sys.argv[2], 'nf'), 'java': ('21', 'java')})
bad = 0
for owner, mid, dep, rng, typ, side in reqs:
    have = provided.get(dep)
    if typ == 'required':
        if not have: print(f'MISSING  {owner} ({mid}) needs {dep} {rng} [{side}]'); bad += 1
        elif not inrange(have[0], rng): print(f'VERSION  {owner} ({mid}) needs {dep} {rng}, have {have[0]} from {have[1]}'); bad += 1
    elif typ == 'optional' and have and not inrange(have[0], rng):
        print(f'OPTIONAL {owner} ({mid}) supports {dep} {rng} only, have {have[0]} from {have[1]}'); bad += 1
    elif typ == 'incompatible' and have and inrange(have[0], rng):
        print(f'CONFLICT {owner} ({mid}) incompatible with {dep} {rng} (have {have[0]} from {have[1]})'); bad += 1
dups = {}
print(f'{len(files)} jars, {len(provided)} mod ids, {bad} problems')
