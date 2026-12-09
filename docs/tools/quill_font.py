"""Builds a quill bitmap font from a config: docs/tools/quill_font.json (map notes), quill_pixel_font.json or quill_script_font.json (journal text).

    python3 docs/tools/quill_font.py [--config FILE] [--only SCRIPT] [--preview PNG] [--force]

Every script of the config becomes textures/font/<name>_<script>.png; font/<name>.json lists them in config order, then
a reference to minecraft:default for characters no sheet holds. A glyph is a hand-drawn override, else a base letter
plus a drawn accent (compose), else the font rasterised (supersampled, block mean, threshold). Cell sizes and override
rows count sheet texels; texels (default 1) is texels per font unit, so 2 draws a sheet at double resolution and the
font json gets height and ascent divided by it. Drawn accents are scaled up by texels. Fonts missing locally are
downloaded from their url into ~/.cache/quill_font.
"""
import argparse
import json
import sys
import unicodedata
import urllib.request
from pathlib import Path

import numpy as np
from fontTools.ttLib import TTFont
from PIL import Image, ImageDraw, ImageFont

TOOLS = Path(__file__).resolve().parent
ASSETS = TOOLS.parents[1] / 'common/src/main/resources/assets/wanderers_journal'
TEXTURES = ASSETS / 'textures/font'
CACHE = Path.home() / '.cache/quill_font'
SCRIPT_KEYS = ('font', 'size', 'supersample', 'threshold', 'height', 'ascent', 'cell_width', 'columns')
PAPER = (249, 237, 218)
INK = (51, 0, 0)


class Script:
    def __init__(self, config, entry, base):
        self.name = entry['name']
        for key in SCRIPT_KEYS:
            setattr(self, key, entry.get(key, config.get(key)))
        self.texels = entry.get('texels', config.get('texels', 1))
        if self.height % self.texels or self.ascent % self.texels:
            sys.exit(f'script {self.name}: height and ascent must be multiples of texels')
        self.requested = [char for char in listed(entry.get('chars', [])) + listed(entry.get('ranges', [])) if char not in entry.get('exclude', '')]
        self.overrides = {char: drawing(override, base) for char, override in entry.get('overrides', {}).items()}
        self.compose = {}
        for rule in entry.get('compose', []):
            for index, char in enumerate(rule.get('chars', rule.get('char'))):
                base = rule['bases'][index] if 'bases' in rule else rule.get('base', unicodedata.normalize('NFD', char)[0])
                self.compose[char] = (base, rule.get('accent'))
        self.chars = ''


def listed(items):
    """Characters of literal strings and U+XXXX-YYYY ranges, in order."""
    chars = []
    for item in [items] if isinstance(items, str) else items:
        if item.startswith('U+'):
            first, _, last = item[2:].partition('-')
            chars += [chr(code) for code in range(int(first, 16), int(last or first, 16) + 1)]
        else:
            chars += list(item)
    return chars


def drawing(override, base):
    """Rows of an override, from ASCII art or from the alpha of a PNG next to the config."""
    if 'png' in override:
        alpha = np.array(Image.open(base / override['png']).convert('RGBA'))[:, :, 3] > 0
        return override['top'], alpha
    return override['top'], np.array([[mark == '#' for mark in row.ljust(max(map(len, override['rows'])), '.')] for row in override['rows']])


def font_file(entry, base):
    local = base / entry['file']
    if local.exists():
        return local
    cached = CACHE / Path(entry['file']).name
    if not cached.exists():
        CACHE.mkdir(parents=True, exist_ok=True)
        urllib.request.urlretrieve(entry['url'], cached)
    return cached


def trimmed(glyph):
    columns = np.nonzero(glyph.any(0))[0]
    return glyph[:, columns.min():columns.max() + 1] if len(columns) else glyph[:, :0]


def shifted(glyph, source, target):
    """Moves a glyph from the cell of one script to the cell of another, keeping its baseline."""
    out = np.zeros((target.height, glyph.shape[1]), bool)
    for row in range(source.height):
        line = row + target.ascent - source.ascent
        if 0 <= line < target.height:
            out[line] = glyph[row]
    return out


def dotless(glyph):
    """Clears every row above the first blank row under the top ink: the dot of i or j."""
    rows = np.nonzero(glyph.any(1))[0]
    gap = next(row for row in range(rows[0], glyph.shape[0]) if not glyph[row].any())
    out = glyph.copy()
    out[:gap] = False
    return out


class Builder:
    def __init__(self, config, base):
        self.config = config
        self.scripts = [Script(config, entry, base) for entry in config['scripts']]
        self.fonts = {key: font_file(entry, base) for key, entry in config.get('fonts', {}).items()}
        self.faces = {}
        self.covered = {key: TTFont(path).getBestCmap() for key, path in self.fonts.items()}
        self.accents = {name: np.array([[mark == '#' for mark in row] for row in rows]) for name, rows in config['accents'].items()}
        self.glyphs = {}
        self.missing = {}
        for script in self.scripts:
            available = [char for char in script.requested if char in script.overrides or char in script.compose or ord(char) in self.covered.get(script.font, {})]
            script.chars = ''.join(available)
            self.missing[script.name] = ''.join(char for char in script.requested if char not in available)
        self.home = {char: script for script in reversed(self.scripts) for char in script.chars}

    def glyph(self, char, script):
        if (char, script.name) not in self.glyphs:
            self.glyphs[char, script.name] = self.drawn(char, script)
        return self.glyphs[char, script.name]

    def drawn(self, char, script):
        if char in script.overrides:
            top, rows = script.overrides[char]
            glyph = np.zeros((script.height, rows.shape[1]), bool)
            glyph[top:top + rows.shape[0]] = rows
            return trimmed(glyph)
        if char in script.compose:
            return self.composed(char, script)
        return self.rasterised(char, script)

    def rasterised(self, char, script):
        scale = script.supersample
        if (script.font, script.size * scale) not in self.faces:
            self.faces[script.font, script.size * scale] = ImageFont.truetype(str(self.fonts[script.font]), script.size * scale)
        width = script.size * scale * 3
        image = Image.new('L', (width, script.height * scale), 0)
        ImageDraw.Draw(image).text((script.size * scale, script.ascent * scale), char, font=self.faces[script.font, script.size * scale], fill=255, anchor='ls')
        coverage = np.array(image, dtype=float).reshape(script.height, scale, width // scale, scale).mean((1, 3))
        return trimmed(coverage >= script.threshold)

    def composed(self, char, script):
        base_char, accent_name = script.compose[char]
        owner = self.home.get(base_char, script)
        base = shifted(self.glyph(base_char, owner), owner, script)
        if base_char in self.config['dotless']:
            base = dotless(base)
        if accent_name is None:
            return trimmed(base)
        accent = np.kron(self.accents[accent_name], np.ones((script.texels, script.texels), bool))
        top = np.nonzero(base.any(1))[0][0]
        first = top - self.config['accent_gap'] * script.texels - accent.shape[0]
        if first < 0:
            first = top - accent.shape[0]
        if first < 0:
            sys.exit(f'{char}: the accent needs a taller cell in script {script.name}')
        width = accent.shape[1]
        left = round(np.nonzero(base[top])[0].mean() - (width - 1) / 2)
        pad_left = max(0, -left)
        glyph = np.pad(base, ((0, 0), (pad_left, max(0, left + width - base.shape[1]))))
        glyph[first:first + accent.shape[0], left + pad_left:left + pad_left + width] = accent
        return trimmed(glyph)

    def sheet(self, script):
        rows = [script.chars[i:i + script.columns] for i in range(0, len(script.chars), script.columns)]
        image = Image.new('RGBA', (script.cell_width * script.columns, script.height * len(rows)), (0, 0, 0, 0))
        for row, line in enumerate(rows):
            for column, char in enumerate(line):
                glyph = self.glyph(char, script)
                if glyph.shape[1] > script.cell_width:
                    sys.exit(f'{char}: {glyph.shape[1]} pixels wide, wider than the cell of script {script.name}')
                for y, x in zip(*np.nonzero(glyph)):
                    image.putpixel((column * script.cell_width + int(x), row * script.height + int(y)), (255, 255, 255, 255))
        return image

    def provider(self, script):
        rows = [script.chars[i:i + script.columns] for i in range(0, len(script.chars), script.columns)]
        return {'type': 'bitmap', 'file': f'wanderers_journal:font/{self.config["name"]}_{script.name}.png', 'height': script.height // script.texels, 'ascent': script.ascent // script.texels, 'chars': [line + '\0' * (script.columns - len(line)) for line in rows]}

    def font_json(self):
        advance = self.config['space_advance']
        providers = [{'type': 'space', 'advances': {' ': advance, '\u00a0': advance}}]
        providers += [self.provider(script) for script in self.scripts]
        providers.append({'type': 'reference', 'id': 'minecraft:default'})
        return {'providers': providers}

    def preview(self, scripts, path, scale=4):
        """Every glyph of the scripts on paper, one block of rows per script."""
        tallest = max(script.height for script in scripts)
        columns = max(script.columns for script in scripts)
        lines = sum((len(script.chars) + columns - 1) // columns for script in scripts)
        pitch = scripts[0].cell_width + 2
        image = Image.new('RGB', (columns * pitch * scale, (lines * (tallest + 2) + len(scripts) * 4) * scale), PAPER)
        top = 0
        for script in scripts:
            for index, char in enumerate(script.chars):
                left = index % columns * pitch
                cell_top = top + index // columns * (tallest + 2) + tallest - script.height
                for y, x in zip(*np.nonzero(self.glyph(char, script))):
                    image.paste(INK, ((left + int(x)) * scale, (cell_top + int(y)) * scale, (left + int(x) + 1) * scale, (cell_top + int(y) + 1) * scale))
            top += (len(script.chars) + columns - 1) // columns * (tallest + 2) + 4
        image.save(path)


def shipped_chars(font_json):
    """Characters of each sheet in the current font json."""
    if not font_json.exists():
        return {}
    providers = json.loads(font_json.read_text(encoding='utf-8'))['providers']
    return {provider['file']: set(''.join(provider['chars'])) - {'\0'} for provider in providers if provider['type'] == 'bitmap'}


def main():
    parser = argparse.ArgumentParser(description=__doc__, formatter_class=argparse.RawDescriptionHelpFormatter)
    parser.add_argument('--config', type=Path, default=TOOLS / 'quill_font.json')
    parser.add_argument('--only', help='write only this script sheet')
    parser.add_argument('--preview', type=Path, help='write a sample sheet of the built scripts here')
    parser.add_argument('--force', action='store_true', help='write sheets even when they lose characters')
    arguments = parser.parse_args()
    builder = Builder(json.loads(arguments.config.read_text(encoding='utf-8')), arguments.config.parent)
    selected = [script for script in builder.scripts if arguments.only in (None, script.name)]
    if not selected:
        sys.exit(f'no script named {arguments.only}')
    font_json = builder.font_json()
    font_path = ASSETS / f'font/{builder.config["name"]}.json'
    shipped = shipped_chars(font_path)
    for script in builder.scripts:
        print(f'{script.name}: {len(script.chars)} glyphs, missing in font: {builder.missing[script.name] or "none"}')
    dropped = {script.name: shipped.get(builder.provider(script)['file'], set()) - set(script.chars) for script in builder.scripts}
    dropped = {name: chars for name, chars in dropped.items() if chars}
    if dropped and not arguments.force:
        sys.exit('\n'.join(f'{name} would drop {"".join(sorted(chars))}; rerun with --force' for name, chars in dropped.items()))
    for script in selected:
        builder.sheet(script).save(TEXTURES / f'{builder.config["name"]}_{script.name}.png')
    font_path.write_text(json.dumps(font_json, indent=2, ensure_ascii=False) + '\n', encoding='utf-8')
    if arguments.preview:
        builder.preview(selected, arguments.preview)


if __name__ == '__main__':
    main()
