#!/usr/bin/env python3
"""Validate assembled OMEN website links, assets, CSS URLs, landmarks, retired terms, and omen_cards.json parity."""
from html.parser import HTMLParser
from pathlib import Path
from urllib.parse import parse_qs, unquote, urlsplit
import json
import re
import sys

FORBIDDEN_PATTERNS = [
    (re.compile(r'visitor-godot-client', re.I), 'obsolete visitor-godot-client reference'),
    (re.compile(r'Visitor(%20|\s|-|_)[^"\')\s]*Card(%20|\s|_)Back', re.I), 'legacy Visitor card-back placeholder'),
    (re.compile(r'drive\.google\.com|drive\.usercontent\.google\.com|1WSF5v_nwU24isfVdMM6Vt4LBmwcoqtDA', re.I), 'retired Google Drive reference'),
    (re.compile(r'Adapt and Harvest require', re.I), 'stale Adapt/Harvest implementation disclaimer'),
    (re.compile(r'Research and Graft', re.I), 'retired Research/Graft disclaimer'),
    (re.compile(r'Research is retired', re.I), 'stale Research retirement note'),
    (re.compile(r'runtime migration is pending|pending runtime migration', re.I), 'stale runtime migration disclaimer'),
    (re.compile(r'implementation has not been independently verified', re.I), 'stale implementation verification disclaimer'),
]

CSS_URL_RE = re.compile(r'url\(\s*["\']?([^"\')]+)["\']?\s*\)')


class Page(HTMLParser):
    def __init__(self, path: Path):
        super().__init__()
        self.text = path.read_text(encoding='utf-8')
        self.ids: set[str] = set()
        self.links: list[str] = []
        self.card_refs: list[str] = []
        self.titles: list[str] = []
        self.h1s: list[str] = []
        self._in_title = False
        self._in_h1 = False
        self._buf: list[str] = []
        self.feed(self.text)

    def handle_starttag(self, tag: str, attrs: list[tuple[str, str | None]]):
        attr_map = dict(attrs)
        if 'id' in attr_map and attr_map['id']:
            self.ids.add(attr_map['id'])
        if tag in ('a', 'link') and attr_map.get('href'):
            self.links.append(attr_map['href'])
        if tag in ('img', 'script') and attr_map.get('src'):
            self.links.append(attr_map['src'])
        if attr_map.get('data-open-card'):
            self.card_refs.append(attr_map['data-open-card'])
        if tag == 'title':
            self._in_title = True
            self._buf = []
        elif tag == 'h1':
            self._in_h1 = True
            self._buf = []

    def handle_endtag(self, tag: str):
        if tag == 'title' and self._in_title:
            self.titles.append(''.join(self._buf).strip())
            self._in_title = False
        elif tag == 'h1' and self._in_h1:
            self.h1s.append(''.join(self._buf).strip())
            self._in_h1 = False

    def handle_data(self, data: str):
        if self._in_title or self._in_h1:
            self._buf.append(data)


def main() -> int:
    root = Path(sys.argv[1] if len(sys.argv) > 1 else '_site').resolve()
    repo_root = Path(__file__).resolve().parent.parent
    guides_db = repo_root / 'Guides/omen_cards.json'
    site_db = root / 'assets/omen_cards.json'

    pages = {p.resolve(): Page(p) for p in sorted(root.rglob('*.html'))}
    errors: list[str] = []

    if not pages:
        errors.append(f'No HTML pages found under {root}')

    # 1. Dynamic omen_cards.json parity (never hardcode card counts).
    valid_card_ids: set[str] = set()
    if not site_db.is_file():
        errors.append(f'Missing {site_db.relative_to(root)}')
    else:
        site_cards = json.loads(site_db.read_text(encoding='utf-8')).get('cards', [])
        valid_card_ids = {c['id'] for c in site_cards}
        if guides_db.is_file():
            guides_cards = json.loads(guides_db.read_text(encoding='utf-8')).get('cards', [])
            guides_ids = {c['id'] for c in guides_cards}
            if len(site_cards) != len(guides_cards) or valid_card_ids != guides_ids:
                errors.append(
                    f'omen_cards.json drift: site has {len(site_cards)} cards, Guides/omen_cards.json has {len(guides_cards)}'
                )

    # 2. HTML links, anchors, landmarks, nav parity, and card IDs.
    for path, page in pages.items():
        if not any(page.titles):
            errors.append(f'{path.name}: missing non-empty <title>')
        if not any(page.h1s):
            errors.append(f'{path.name}: missing non-empty <h1> landmark')
        if 'lore.html' not in page.links:
            errors.append(f'{path.name}: missing lore.html navigation link')

        for link in page.links:
            u = urlsplit(link)
            if u.scheme or u.netloc:
                continue
            dest = (path.parent / unquote(u.path)).resolve() if u.path else path
            if dest.is_dir():
                dest = dest / 'index.html'
            if not dest.exists():
                errors.append(f'{path.name}: missing local asset/link {link}')
            elif u.fragment and dest in pages and unquote(u.fragment) not in pages[dest].ids:
                errors.append(f'{path.name}: missing anchor {link}')
            if valid_card_ids and u.query:
                for cid in parse_qs(u.query).get('card', []):
                    if cid not in valid_card_ids:
                        errors.append(f'{path.name}: unknown card ID in link ?card={cid}')

        for cid in page.card_refs:
            if valid_card_ids and cid not in valid_card_ids:
                errors.append(f'{path.name}: unknown data-open-card={cid}')

    # 3. CSS url(...) integrity.
    for css_path in sorted(root.rglob('*.css')):
        css_text = css_path.read_text(encoding='utf-8')
        for raw_url in CSS_URL_RE.findall(css_text):
            u = urlsplit(raw_url)
            if u.scheme or u.netloc or raw_url.startswith('data:'):
                continue
            target = (css_path.parent / unquote(u.path)).resolve()
            if not target.exists():
                errors.append(f'{css_path.name}: missing CSS url({raw_url})')

    # 4. Forbidden/retired terms across HTML, CSS, JS, and Website/sync-art.py.
    scan_files = [
        *sorted(root.rglob('*.html')),
        *sorted(root.rglob('*.css')),
        *sorted(root.rglob('*.js')),
    ]
    sync_script = Path(__file__).resolve().parent / 'sync-art.py'
    if sync_script.is_file():
        scan_files.append(sync_script)

    for file_path in scan_files:
        text = file_path.read_text(encoding='utf-8', errors='ignore')
        for pattern, label in FORBIDDEN_PATTERNS:
            if pattern.search(text):
                errors.append(f'{file_path.name}: forbidden {label}')

    # 5. Ash Front color-pie invariant: no Trample in Ash faction section.
    factions_page = root / 'factions.html'
    if factions_page.is_file():
        ftext = factions_page.read_text(encoding='utf-8')
        ash_match = re.search(r'<section[^>]*id="ash"[^>]*>.*?</section>', ftext, re.S)
        if ash_match and re.search(r'\bTrample\b', ash_match.group(0), re.I):
            errors.append('factions.html: Ash Front section mentions Trample (violates color-pie invariant)')

    print(f'Checked {len(pages)} HTML pages, {len(valid_card_ids)} cards; {len(errors)} problems')
    for error in errors:
        print(error)
    return 1 if errors else 0


if __name__ == '__main__':
    raise SystemExit(main())
