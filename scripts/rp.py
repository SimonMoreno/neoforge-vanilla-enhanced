import zipfile, json, os, sys, re
sys_ = __import__('sys'); sys_.stdout.reconfigure(encoding='utf-8')
from collections import Counter
d=sys.argv[1]
info={}
for f in sorted(os.listdir(d)):
    if not f.endswith('.zip'): continue
    z=zipfile.ZipFile(os.path.join(d,f)); n=[x for x in z.namelist() if not x.endswith('/')]
    try: m=json.loads(re.sub(r'^\ufeff','',z.read('pack.mcmeta').decode('utf-8','replace')),strict=False)
    except Exception as e: m={'pack':{'description':'ERR '+str(e)[:40]}}
    p=m.get('pack',{}); desc=p.get('description'); desc=desc if isinstance(desc,str) else json.dumps(desc)[:80]
    ns=Counter(x.split('/')[1] for x in n if x.startswith('assets/') and x.count('/')>1)
    feats=[k for k in ('optifine/cit','optifine/ctm','optifine/sky','optifine/emissive','optifine/random','optifine/cem','etf','emf','celestial','fabricskyboxes','nuit','sky') if any(('/'+k+'/') in x or x.startswith('assets/minecraft/'+k) for x in n)]
    ov=[o.get('directory') for o in m.get('overlays',{}).get('entries',[])]
    info[f]=set(n)
    print(f"{f[:45]:45} fmt={p.get('pack_format')} sup={p.get('supported_formats')} files={len(n)} ns={dict(ns.most_common(5))} feats={feats} overlays={ov} | {re.sub(r'§.','',str(desc))[:70]}")
