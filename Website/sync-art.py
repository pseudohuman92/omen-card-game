"""Run from the website directory with network access to the public Drive folder."""
import urllib.request, urllib.parse, re, html, pathlib, json
root=pathlib.Path(__file__).resolve().parent
repo='https://raw.githubusercontent.com/pseudohuman92/visitor-godot-client/work'
def get(url):
    with urllib.request.urlopen(url,timeout=45) as r:return r.read()
cards=json.loads(get(repo+'/assets/card-data/omen_cards.json'))['cards']
expected={(c['id'].split('.')[0]+'/'+c['name']+'.png').casefold():c for c in cards}
expected={k:c for k,c in expected.items() if not (root/'assets/card-images'/c['id'].split('.')[0]/(c['name']+'.png')).is_file()}
if not expected:
    print('All card artwork already cached')
    raise SystemExit(0)
seen=set(); found={}
failed=0
def scan(id,prefix='',depth=0):
    if id in seen or depth>5:return
    seen.add(id)
    page=get('https://drive.google.com/embeddedfolderview?id='+id).decode('utf8')
    for href,label in re.findall(r'<a\b[^>]*href\s*=\s*["\']([^"\']+)["\'][^>]*>(.*?)</a>',page,re.I|re.S):
        name=html.unescape(re.sub('<[^>]+>','',label)).strip(); href=html.unescape(href)
        if not name or '/' in name or '\\' in name or name in ('.','..'):continue
        folder=re.search(r'/folders/([\w-]+)',href); file=re.search(r'/file/d/([\w-]+)',href)
        if folder:scan(folder[1],prefix+name+'/',depth+1)
        elif file and pathlib.Path(name).suffix.lower()=='.png':
            relative=(prefix+name).casefold()
            for key in expected:
                if relative==key or relative.endswith('/'+key) or (not prefix and relative==key.split('/',1)[1]):found[key]=file[1]
scan('1WSF5v_nwU24isfVdMM6Vt4LBmwcoqtDA')
for key,id in found.items():
    c=expected[key]; dest=root/'assets/card-images'/c['id'].split('.')[0]/(c['name']+'.png')
    if dest.exists():continue
    try:
        data=get('https://drive.usercontent.google.com/download?id='+id+'&export=download&confirm=t')
        if not data.startswith(b'\x89PNG\r\n\x1a\n'):raise ValueError('Not PNG')
        dest.parent.mkdir(parents=True,exist_ok=True);tmp=dest.with_suffix(".tmp");tmp.write_bytes(data);tmp.replace(dest)
    except Exception as e:
        failed+=1
        print(c['name'],e)
print('Matched',len(found),'of',len(expected),'cards')

raise SystemExit(1 if failed or len(found)<len(expected) else 0)
