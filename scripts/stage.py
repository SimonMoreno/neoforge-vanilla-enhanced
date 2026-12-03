"""Stage mod updates/additions from Modrinth into a staging dir (verified sha512)."""
import hashlib, os, sys, json, urllib.request, urllib.parse, fnmatch
sys.stdout.reconfigure(encoding='utf-8')
MODS, STAGE, PLAN = sys.argv[1], sys.argv[2], json.load(open(sys.argv[3], encoding='utf-8'))
os.makedirs(STAGE, exist_ok=True)
H = {'User-Agent': 'modpack-audit/1.0', 'Content-Type': 'application/json'}
def req(u, body=None):
    r = urllib.request.Request(u, data=json.dumps(body).encode() if body else None, headers=H)
    return json.load(urllib.request.urlopen(r, timeout=120))
def dl(f):
    path = os.path.join(STAGE, f['filename'])
    if not os.path.exists(path):
        data = urllib.request.urlopen(urllib.request.Request(f['url'], headers=H), timeout=300).read()
        assert hashlib.sha512(data).hexdigest() == f['hashes']['sha512'], 'hash mismatch ' + f['filename']
        open(path, 'wb').write(data)
    return f['filename']
removed = [f for f in os.listdir(MODS) if any(fnmatch.fnmatch(f, p) for p in PLAN['remove'])]
hashes = {hashlib.sha1(open(os.path.join(MODS, f), 'rb').read()).hexdigest(): f for f in os.listdir(MODS) if f.endswith('.jar') and f not in removed}
upd = req('https://api.modrinth.com/v2/version_files/update', {'hashes': list(hashes), 'algorithm': 'sha1', 'loaders': ['neoforge'], 'game_versions': ['1.21.1']})
replace = {}
for h, v in upd.items():
    old = hashes[h]
    if any(fnmatch.fnmatch(old, p) for p in PLAN['keep_version']): continue
    pf = next(f for f in v['files'] if f['primary']) if any(f['primary'] for f in v['files']) else v['files'][0]
    if pf['filename'] != old:
        replace[old] = dl(pf)
added = {}
for slug in PLAN['add']:
    q = urllib.parse.urlencode({'loaders': '["neoforge"]', 'game_versions': '["1.21.1"]'})
    vs = req(f'https://api.modrinth.com/v2/project/{slug}/version?{q}')
    rel = [v for v in vs if v['version_type'] == 'release'] or vs
    v = rel[0]
    pf = next((f for f in v['files'] if f['primary']), v['files'][0])
    added[slug] = dl(pf)
json.dump({'removed': removed, 'replace': replace, 'added': added}, open(os.path.join(STAGE, '_result.json'), 'w'), indent=1)
print('REMOVED', len(removed), removed); print('REPLACED', len(replace)); [print('  ', o, '->', n) for o, n in replace.items()]
print('ADDED', len(added)); [print('  ', s, n) for s, n in added.items()]
