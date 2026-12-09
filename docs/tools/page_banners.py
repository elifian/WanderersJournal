"""Renders the CurseForge page banners into docs/page/images with FilmCraft.

Paper plates and the faint map under the title come from docs/page/art (1x pixel art), texts from docs/page/art/banners.json.
Text is typeset at 2x the plate, snapped to the ink colour and scaled 2x more with nearest neighbour,
so each output pixel block is 4x4 plate pixels for paper and 2x2 for letters.
Needs filmcraft-cli on PATH and the Marck Script font installed.
"""
import glob
import json
import os
import subprocess
import sys
import tempfile
from pathlib import Path

import numpy as np
from PIL import Image

DOCS = Path(__file__).resolve().parent.parent
ART = DOCS / 'page' / 'art'
OUT = DOCS / 'page' / 'images'
ICON = DOCS.parent / 'common/src/main/resources/assets/wanderers_journal/textures/item/journal.png'
INK = (0x5b, 0x3a, 0x2c)
FONT = 'Marck Script'
TYPESET_SCALE = 2
OUTPUT_SCALE = 2
# Summed RGB distance from the bare paper above which a rendered pixel becomes ink.
INK_THRESHOLD = 240


def plate(name):
    paper = Image.open(ART / name).convert('RGBA')
    return paper.resize((paper.width * TYPESET_SCALE, paper.height * TYPESET_SCALE), Image.NEAREST)


def typeset(background, texts, work):
    """texts: (text, size, baseline_y) lines centred horizontally."""
    width, height = background.size
    background_path = work / 'background.png'
    background.save(background_path)
    out = work / 'frame.png'
    commands = [
        {"id": "file.newSequence", "params": {"name": "banner", "width": width, "height": height, "fps": 24}},
        {"id": "graphics.newFromFile", "params": {"path": str(background_path), "track": 0}},
    ]
    for index, (text, size, baseline) in enumerate(texts):
        params = {"text": text, "size": size, "font": FONT, "position": [width // 2, baseline], "seconds": 5}
        if index == 0:
            params["track"] = 1
        commands.append({"id": "graphics.newText", "params": params})
        commands.append({"id": "graphics.set", "params": {"layer": 0, "props": {"align": "center", "fill_color": '#%02x%02x%02x' % INK, "position": [width // 2, baseline]}}})
    commands.append({"id": "file.exportMedia", "params": {"path": str(out), "format": "png", "alpha": True}})
    script = work / 'banner.jsonl'
    script.write_text('\n'.join(json.dumps(command) for command in commands))
    run = subprocess.run(['filmcraft-cli', '--empty', '--compact', 'run', str(script)], capture_output=True, text=True)
    frames = sorted(glob.glob(str(work / 'frame[0-9][0-9][0-9].png')))
    if not frames:
        sys.exit(run.stdout + run.stderr)
    rendered = np.asarray(Image.open(frames[0]).convert('RGBA')).astype(int)
    for frame in frames:
        os.remove(frame)
    paper = np.asarray(background).astype(int)
    inked = paper.copy()
    inked[np.abs(rendered[..., :3] - paper[..., :3]).sum(-1) > INK_THRESHOLD] = [*INK, 255]
    return Image.fromarray(inked.astype(np.uint8))


def save(image, name):
    image.resize((image.width * OUTPUT_SCALE, image.height * OUTPUT_SCALE), Image.NEAREST).save(OUT / f'{name}.png')


def section(name, text, work):
    background = plate('section_paper.png')
    save(typeset(background, [(text, background.height // 2, background.height * 7 // 12)], work), name)


def title(name, heading, tagline, work):
    background = plate('title_paper.png')
    background.alpha_composite(plate('title_map.png'))
    icon = Image.open(ICON).convert('RGBA')
    icon = icon.resize((icon.width * 4, icon.height * 4), Image.NEAREST)
    background.alpha_composite(icon, ((background.width - icon.width) // 2, background.height * 11 // 100))
    texts = [(heading, background.height * 27 // 100, background.height * 62 // 100), (tagline, background.height * 11 // 100, background.height * 76 // 100)]
    save(typeset(background, texts, work), name)


def main():
    spec = json.loads((ART / 'banners.json').read_text(encoding='utf-8'))
    OUT.mkdir(parents=True, exist_ok=True)
    with tempfile.TemporaryDirectory() as temp:
        work = Path(temp)
        for lang, sections in spec['sections'].items():
            suffix = '' if lang == 'en' else '_' + lang
            for key, text in sections.items():
                section(key + suffix, text, work)
        for lang, (heading, tagline) in spec['title'].items():
            title('logo' + ('' if lang == 'en' else '_' + lang), heading, tagline, work)


if __name__ == '__main__':
    main()
