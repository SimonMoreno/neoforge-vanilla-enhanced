import hashlib, os, sys, json, urllib.request
d = sys.argv[1]
hashes = {}
for f in sorted(os.listdir(d)):
    if f.endswith('.jar'):
        hashes[hashlib.sha1(open(os.path.join(d,f),'rb').read()).hexdigest()] = f
def post(url, body):
    req = urllib.request.Request(url, data=json.dumps(body).encode(), headers={'Content-Type':'application/json','User-Agent':'modpack-audit/1.0'})
    return json.load(urllib.request.urlopen(req, timeout=60))
cur = post('https://api.modrinth.com/v2/version_files', {'hashes': list(hashes), 'algorithm':'sha1'})
upd = post('https://api.modrinth.com/v2/version_files/update', {'hashes': list(hashes), 'algorithm':'sha1','loaders':['neoforge'],'game_versions':['1.21.1']})
res = {}
for h, f in hashes.items():
    c = cur.get(h); u = upd.get(h)
    res[f] = {'on_mr': bool(c), 'project': c and c['project_id'], 'cur': c and c['version_number'], 'new': u and u['version_number'], 'new_file': u and u['files'][0]['filename'], 'new_type': u and u['version_type'], 'new_date': u and u['date_published'][:10]}
json.dump(res, open(sys.argv[2],'w'), indent=0)
nm = [f for f,r in res.items() if not r['on_mr']]
print('NOT ON MODRINTH (%d):' % len(nm), '; '.join(nm))
print('UPDATES:')
for f, r in res.items():
    if r['on_mr'] and r['new'] and r['new'] != r['cur']:
        print(f"{f} | {r['cur']} -> {r['new']} ({r['new_type']} {r['new_date']})")
