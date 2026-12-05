"""Synchronise public Drive artwork into the website's expected card paths."""
import urllib.request, re, html, pathlib, json, os, shutil, unicodedata
root=pathlib.Path(__file__).resolve().parent
images=root/'assets/card-images'
cards=json.loads(pathlib.Path(os.environ.get('OMEN_CARD_DATABASE',root/'assets/omen_cards.json')).read_text(encoding='utf-8'))['cards']
def get(url):
    with urllib.request.urlopen(url,timeout=45) as r:return r.read()
def keys(c):
    setname, stable=c['id'].split('.',1)
    return [setname+'/'+c['name']+'.png',setname+'/'+stable+'.png',setname+'/'+c['id']+'.png']
def dest(c):return images/keys(c)[0]
def valid(p):
    if not p.is_file():return False
    with p.open('rb') as f:return f.read(8)==b'\x89PNG\r\n\x1a\n'
def match(entries,c):
    for key in keys(c):
        k=key.casefold()
        hits=[v for n,v in entries if n.casefold()==k or n.casefold().endswith('/'+k)]
        if len(set(hits))==1:return hits[0]
    def norm(p):
        return '/'.join(''.join(ch for ch in unicodedata.normalize('NFKC', part).casefold() if ch.isalnum()) for part in p.split('/'))
    for key in keys(c):
        k=norm(key)
        hits=[v for n,v in entries if norm(n)==k or norm(n).endswith('/'+k)]
        if len(set(hits))==1:return hits[0]
    return None
report={}
local=[(p.relative_to(images).as_posix(),p) for p in images.rglob('*.png')]
for c in cards:
    if valid(dest(c)):report[c['id']]={'status':'cached','path':keys(c)[0]};continue
    p=match(local,c)
    if p and valid(p):
        dest(c).parent.mkdir(parents=True,exist_ok=True)
        shutil.copyfile(p,dest(c))
        report[c['id']]={'status':'local-alias','source':p.relative_to(images).as_posix(),'path':keys(c)[0]}
pending=[c for c in cards if c['id'] not in report]
seen=set(); entries=[]
def scan(id,prefix='',depth=0):
    if id in seen or depth>5:return
    seen.add(id)
    page=get('https://drive.google.com/embeddedfolderview?id='+id).decode('utf8')
    for href,label in re.findall(r'<a\b[^>]*href\s*=\s*["\']([^"\']+)["\'][^>]*>(.*?)</a>',page,re.I|re.S):
        name=html.unescape(re.sub('<[^>]+>','',label)).strip();href=html.unescape(href)
        if not name or '/' in name or '\\' in name or name in ('.','..'):continue
        folder=re.search(r'/folders/([\w-]+)',href);file=re.search(r'/file/d/([\w-]+)',href)
        if folder:scan(folder[1],prefix+name+'/',depth+1)
        elif file and pathlib.Path(name).suffix.lower()=='.png':entries.append((prefix+name,file[1]))
scan_error=None
if pending:
    try:scan('1WSF5v_nwU24isfVdMM6Vt4LBmwcoqtDA')
    except Exception as e:scan_error=str(e);print('Drive scan:',e)
for c in pending:
    file=match(entries,c)
    if not file:
        # Preserve the old root-folder display-name lookup, only when unique.
        hits=[v for n,v in entries if n.casefold()==(c['name']+'.png').casefold()]
        if len(set(hits))==1:file=hits[0]
    if not file:report[c['id']]={'status':'unmatched','candidates':keys(c)};continue
    try:
        data=get('https://drive.usercontent.google.com/download?id='+file+'&export=download&confirm=t')
        if not data.startswith(b'\x89PNG\r\n\x1a\n'):raise ValueError('Not PNG')
        p=dest(c);p.parent.mkdir(parents=True,exist_ok=True);tmp=p.with_suffix('.tmp');tmp.write_bytes(data);tmp.replace(p)
        report[c['id']]={'status':'downloaded','source':next(n for n,v in entries if v==file),'path':keys(c)[0]}
    except Exception as e:report[c['id']]={'status':'download-error','error':str(e)}
missing=sum(not valid(dest(c)) for c in cards)
(root/'assets/artwork-sync.json').write_text(json.dumps({'total':len(cards),'missing':missing,'scanError':scan_error,'cards':report,'discoveredPaths':[n for n,v in entries]},indent=2),encoding='utf-8')
print('Artwork available:',len(cards)-missing,'of',len(cards))
raise SystemExit(1 if missing else 0)
