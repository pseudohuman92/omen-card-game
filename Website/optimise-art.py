"""Generate web-only derivatives; never modify original client assets."""
import json
import sys
from pathlib import Path
from PIL import Image
root=Path(sys.argv[1] if len(sys.argv)>1 else '_site')
assets=root/'assets'
cards=json.loads((assets/'omen_cards.json').read_text())['cards']
manifest={}
for c in cards:
    src=assets/'card-images'/c['id'].split('.')[0]/(c['name']+'.png')
    if not src.is_file():continue
    entry={}
    with Image.open(src) as im:
        for kind,width in [('thumb',420),('detail',1200)]:
            dst=assets/'web-art'/kind/(c['id']+'.webp')
            dst.parent.mkdir(parents=True,exist_ok=True)
            image=im.copy();image.thumbnail((width,width*2))
            image.save(dst,'WEBP',quality=82,method=4)
            entry[kind]=dst.relative_to(root).as_posix()
    manifest[c['id']]=entry
(assets/'artwork-web.json').write_text(json.dumps(manifest))
print('Optimised card illustrations:',len(manifest))
