#!/usr/bin/env python3
"""Validate local website navigation and required deployed assets."""
from html.parser import HTMLParser
from pathlib import Path
from urllib.parse import urlsplit, unquote
import sys
root = Path(sys.argv[1] if len(sys.argv)>1 else '_site')
class Page(HTMLParser):
    def __init__(self, path):
        super().__init__()
        self.ids=set()
        self.links=[]
        self.feed(path.read_text(encoding='utf-8'))
    def handle_starttag(self, tag, attrs):
        a=dict(attrs)
        if 'id' in a: self.ids.add(a['id'])
        if tag in ('a','link') and a.get('href'): self.links.append(a['href'])
        if tag in ('img','script') and a.get('src'): self.links.append(a['src'])
pages={p.resolve():Page(p) for p in root.rglob('*.html')}
errors=[]
for path,page in pages.items():
    for link in page.links:
        u=urlsplit(link)
        if u.scheme or u.netloc: continue
        dest=(path.parent/unquote(u.path)).resolve() if u.path else path
        if dest.is_dir(): dest=dest/'index.html'
        if not dest.exists():
            if 'assets/card-images/' in link: continue # artwork has a fallback
            errors.append(f'{path.name}: missing {link}')
        elif u.fragment and dest in pages and unquote(u.fragment) not in pages[dest].ids:
            errors.append(f'{path.name}: missing anchor {link}')
print(f'Checked {len(pages)} HTML pages; {len(errors)} problems')
for error in errors: print(error)
sys.exit(bool(errors))
