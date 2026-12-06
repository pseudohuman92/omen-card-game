# Native OMEN artwork and visual regression tools

Install the Python dependency in an isolated virtual environment using native-art-tools-requirements.txt.
From the repository root:

    python Scripts/artwork_audit.py > artwork-report.json
    python Scripts/artwork_audit.py --strict
    python -m unittest discover -s Scripts -p test_native_art_tools.py
    python Scripts/visual_compare.py baseline-directory candidate-directory

The audit uses Guides/omen_cards.json and exact set/name PNG paths in Card Art.
It reports missing and orphaned art, decoded dimensions, transparency, possible solid
edge borders and exact decoded-pixel duplicates. Existing files are never modified.
Border flags are review candidates, not artistic judgements. Near-duplicates and
card-specific semantic accuracy require separate review. Strict mode is opt-in
because the current catalogue intentionally has missing artwork.

Visual comparison consumes existing graphical regression evidence from
Client/tests/VisualEvidence.gd and the revision-specific runner-reports evidence
directories. Use matching renderer, viewport, fixtures and checkpoint sets.
Default tolerance: a pixel changes when any RGB channel differs by more than 12;
a checkpoint fails above 1% changed pixels. Missing, extra, empty or differently
sized captures fail. These defaults are provisional and should be calibrated
against repeated captures. No baseline is automatically approved or overwritten.
Existing client regression workflows remain authoritative for live gameplay,
GIFs and graphical acceptance. This tool does not launch Godot or replace them.

The native artwork workflow runs unit tests and a non-strict catalogue audit,
publishing the JSON as a workflow artifact. Review legacy findings before enabling
strict enforcement. No artwork is generated or deployed by this workflow.

## Client assets

Run `python Scripts/client_asset_audit.py` for raster dimensions, alpha bounds, exact file/pixel hashes, approximate grayscale difference-hash candidates, SVG XML metadata, and database icon coverage. SVGs are not rasterized. Literal references are a lower bound: dynamic paths, manifests and external consumers can use unreferenced files. Padding may be intentional for registered layers or nine-slice controls; never automatically crop or delete. Near matches are review candidates. CI publishes client-assets.json on runner-reports.
