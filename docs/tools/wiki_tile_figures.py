#!/usr/bin/env python3
"""Rebuilds the numbered figures of the tile wiki pages into docs/wiki/images/tiles.

    python3 docs/tools/wiki_tile_figures.py

Every figure is drawn from the shipped tile sheets and parchment textures. Map fragments follow the client
autotile rules (Autotile, TileObjects): quarter shapes, edge and inside variants, flows_into grounds and the
dithered blend between stitched tiles. Tile definitions come from common/src/generated (run datagen first).
Figures carry only numbers and arrows, so the en and ru pages share them.
"""
import os
import sys

import numpy as np
from PIL import Image, ImageDraw, ImageFont

sys.dont_write_bytecode = True
sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
import map_preview  # noqa: E402

ROOT = map_preview.ROOT
TEXTURES = ROOT + '/common/src/main/resources/assets/wanderers_journal/textures/'
OUT = ROOT + '/docs/wiki/images/tiles'
TEXTURE_IDS = 'wanderers_journal:textures/tiles/'
QUARTER = 8
CHUNK = 16
PAPER = (240, 225, 200, 255)
LINE = (40, 28, 22, 255)
MARGIN = 16
GAP = 32
# One colour per badge number, kept the same in every figure.
COLOURS = [(230, 25, 75), (60, 180, 75), (67, 99, 216), (245, 130, 49), (145, 30, 180), (66, 212, 244), (240, 50, 230), (128, 128, 0)]
FONT_FILES = ['/usr/share/fonts/TTF/DejaVuSans-Bold.ttf', '/usr/share/fonts/truetype/dejavu/DejaVuSans-Bold.ttf', '/Library/Fonts/Arial Bold.ttf', 'C:/Windows/Fonts/arialbd.ttf']

# TileObjects constants.
WASH = 200
SAME_COLOUR = 24
FAINT_INK = 100
BLEND_EIGHTHS = 3
BAYER = [0, 8, 2, 10, 12, 4, 14, 6, 3, 11, 1, 9, 15, 7, 13, 5]


def font(size):
    for file in FONT_FILES:
        if os.path.exists(file):
            return ImageFont.truetype(file, size)
    return ImageFont.load_default(size)


def texture(path):
    return np.asarray(Image.open(TEXTURES + path).convert('RGBA')).astype(np.int32)


class Tiles:
    """Tile sets as the client links them, with sheets as 0-255 integer arrays."""

    def __init__(self):
        self.sheets = map_preview.Sheets()
        self.sets = map_preview.load_sets(self.sheets)
        self.none = map_preview.TileSet('none', {})
        self.pixels = {}
        self.exteriors = {}

    def set(self, name):
        return self.sets['wanderers_journal:' + name]

    def image(self, texture_id):
        if texture_id not in self.pixels:
            self.pixels[texture_id] = (self.sheets.image(texture_id) * 255).round().astype(np.int32)
        return self.pixels[texture_id]

    def fill(self, texture_id):
        return None if self.sheets.fill(texture_id) is None else self.image(texture_id[:-len('.png')] + '_fill.png')

    def exterior(self, texture_id):
        """TileObjects.exterior: edge art texels past the drawn outline, flooded from the open sides of each quarter."""
        if texture_id in self.exteriors:
            return self.exteriors[texture_id]
        sheet = self.image(texture_id)
        exterior = np.zeros(sheet.shape[:2], bool)
        for row in range(6):
            for column in range(4):
                if 1 <= column <= 2 and 3 <= row <= 4:
                    continue
                side_x = 0 if column % 2 == 0 else QUARTER - 1
                end_y = 0 if row % 2 == 0 else QUARTER - 1
                seeds = [(side_x, end_y)] if concave(column, row) else []
                for i in range(QUARTER):
                    if side_open(column, row):
                        seeds.append((side_x, i))
                    if end_open(column, row):
                        seeds.append((i, end_y))
                stack = []
                for x, y in seeds:
                    flood(sheet, exterior, stack, column, row, x, y)
                while stack:
                    x, y = stack.pop()
                    for nx, ny in ((x - 1, y), (x + 1, y), (x, y - 1), (x, y + 1)):
                        if 0 <= nx < QUARTER and 0 <= ny < QUARTER:
                            flood(sheet, exterior, stack, column, row, nx, ny)
        self.exteriors[texture_id] = exterior
        return exterior


def concave(column, row):
    return row < 2 and column >= 2


def side_open(column, row):
    return not concave(column, row) and (row < 2 or column in (0, 3))


def end_open(column, row):
    return not concave(column, row) and (row < 2 or row in (2, 5))


def difference(first, second):
    return int(np.abs(first - second).sum())


def flood(sheet, exterior, stack, column, row, x, y):
    sx, sy = column * QUARTER + x, row * QUARTER + y
    if exterior[sy, sx]:
        return
    pixel = sheet[sy, sx]
    plain = sheet[(4 - row % 2) * QUARTER + y, (2 - column % 2) * QUARTER + x]
    if pixel[3] >= WASH or difference(pixel, plain) <= SAME_COLOUR:
        return
    if plain[3] < pixel[3] < FAINT_INK:
        return
    exterior[sy, sx] = True
    stack.append((x, y))


def full(ground, x, y):
    """TileObjects.full: the texel of a neighbour's fill quarter at the same spot."""
    return ground[(4 - y // QUARTER % 2) * QUARTER + y % QUARTER, (2 - x // QUARTER % 2) * QUARTER + x % QUARTER]


def ground_at(side, end, x, y):
    column, row = x // QUARTER, y // QUARTER
    if concave(column, row):
        return side
    to_side = x % QUARTER if column % 2 == 0 else QUARTER - 1 - x % QUARTER
    to_end = y % QUARTER if row % 2 == 0 else QUARTER - 1 - y % QUARTER
    return side if side_open(column, row) and (not end_open(column, row) or to_side <= to_end) else end


def blend_source(sheet, side, end, corner, x, y):
    """TileObjects.blendSource: the stitched neighbour fill this fill texel dithers to, or None."""
    if side is None and end is None and corner is None:
        return None
    if difference(sheet[y, x], full(sheet, x, y)) > SAME_COLOUR:
        return None
    to_side = x % QUARTER if x // QUARTER % 2 == 0 else QUARTER - 1 - x % QUARTER
    to_end = y % QUARTER if y // QUARTER % 2 == 0 else QUARTER - 1 - y % QUARTER
    reach = max(1, QUARTER * BLEND_EIGHTHS // 8)
    distance, source = reach, None
    if side is not None and to_side < distance:
        distance, source = to_side, side
    if end is not None and to_end < distance:
        distance, source = to_end, end
    if corner is not None and max(to_side, to_end) < distance:
        distance, source = max(to_side, to_end), corner
    if source is None:
        return None
    share = 0.5 - 0.25 * distance / max(1, reach - 1)
    return source if (BAYER[(y & 3) * 4 + (x & 3)] + 0.5) / 16 < share else None


class Fragment:
    """A rendered map fragment: chunk tiles at 16 texels per chunk on paper, with the shape of every quarter."""

    def __init__(self, tiles, rows, legend, origin=(0, 0)):
        self.tiles = tiles
        self.names = {}
        for z, line in enumerate(rows):
            for x, key in enumerate(line):
                if key in legend:
                    self.names[(x, z)] = legend[key]
        self.width = len(rows[0])
        self.height = len(rows)
        self.origin = origin
        self.shapes = {}
        self.textures = {}
        self.top = np.zeros((self.height * CHUNK, self.width * CHUNK, 4), np.int32)
        for (x, z) in self.names:
            self.draw_chunk(x, z)

    def at(self, x, z):
        name = self.names.get((x, z))
        return self.tiles.set(name) if name else self.tiles.none

    def variant(self, tile, variation):
        return tile.textures[variation % len(tile.textures)]

    def draw_chunk(self, x, z):
        tile = self.at(x, z)
        north, south, west, east = self.at(x, z - 1), self.at(x, z + 1), self.at(x - 1, z), self.at(x + 1, z)
        north_west, north_east, south_west, south_east = self.at(x - 1, z - 1), self.at(x + 1, z - 1), self.at(x - 1, z + 1), self.at(x + 1, z + 1)
        chunk_x, chunk_z = self.origin[0] + x, self.origin[1] + z
        variation = map_preview.variation(chunk_x + 1, chunk_z + 1)
        inside = all(tile.stitches_horizontally(side) for side in (west, east)) and all(tile.stitches_vertically(side) for side in (north, south)) and all(tile.stitches_to(corner) for corner in (north_west, north_east, south_west, south_east))
        texture_id = (tile.textures if inside else tile.edge_textures)[variation % len(tile.edge_textures if not inside else tile.textures)]
        self.textures[(x, z)] = texture_id
        parts = ((0, 0, west, north, north_west, east, south), (1, 0, east, north, north_east, west, south), (0, 1, west, south, south_west, east, north), (1, 1, east, south, south_east, west, north))
        for part in parts:
            self.draw_quarter(tile, texture_id, variation, chunk_x, chunk_z, x, z, *part)

    def draw_quarter(self, tile, texture_id, variation, chunk_x, chunk_z, x, z, part_u, part_v, side_h, side_v, diagonal, far_h, far_v):
        kind = map_preview.shape(tile, side_h, side_v, diagonal, far_h, far_v)
        self.shapes[(x, z, part_u, part_v)] = kind
        column, row = map_preview.COLUMNS[kind](part_u), map_preview.ROWS[kind](part_v)
        target = self.top[z * CHUNK + part_v * QUARTER:z * CHUNK + (part_v + 1) * QUARTER, x * CHUNK + part_u * QUARTER:x * CHUNK + (part_u + 1) * QUARTER]
        fill = self.tiles.fill(texture_id)
        if kind == 'FULL' and fill is not None:
            fill_x = (chunk_x * 2 + part_u) % (fill.shape[1] // QUARTER)
            fill_z = (chunk_z * 2 + part_v) % (fill.shape[0] // QUARTER)
            target[:] = fill[fill_z * QUARTER:(fill_z + 1) * QUARTER, fill_x * QUARTER:(fill_x + 1) * QUARTER]
            return

        def ground(neighbour):
            return self.tiles.image(self.variant(neighbour, variation)) if tile.draws_over(neighbour) else None

        def blend(neighbour):
            return self.tiles.image(self.variant(neighbour, variation)) if neighbour is not tile and tile.draws_over(neighbour) else None

        side = None if kind == 'FULL' else ground(diagonal if kind == 'CONCAVE' else side_h)
        end = None if kind == 'FULL' else ground(diagonal if kind == 'CONCAVE' else side_v)
        blend_side = blend(side_h) if tile.stitches_horizontally(side_h) else None
        blend_end = blend(side_v) if tile.stitches_vertically(side_v) else None
        blend_corner = blend(diagonal) if kind == 'FULL' else None
        sheet = self.tiles.image(texture_id)
        exterior = self.tiles.exterior(texture_id)
        for py in range(QUARTER):
            for px in range(QUARTER):
                sx, sy = column * QUARTER + px, row * QUARTER + py
                source = ground_at(side, end, sx, sy) if exterior[sy, sx] else blend_source(sheet, blend_side, blend_end, blend_corner, sx, sy)
                target[py, px] = sheet[sy, sx] if source is None else full(source, sx, sy)

    def image(self, scale):
        return on_paper(self.top, scale)


def on_paper(pixels, scale):
    """Composites RGBA texels over paper and scales them up with nearest neighbour."""
    alpha = pixels[..., 3:4] / 255
    rgb = pixels[..., :3] * alpha + np.array(PAPER[:3]) * (1 - alpha)
    image = Image.fromarray(np.dstack([rgb.round(), np.full(pixels.shape[:2], 255)]).astype(np.uint8))
    return image.resize((image.width * scale, image.height * scale), Image.NEAREST)


class Figure:
    def __init__(self, width, height):
        self.image = Image.new('RGBA', (width, height), PAPER)
        self.draw = ImageDraw.Draw(self.image)
        self.draw.rectangle((0, 0, width - 1, height - 1), outline=(150, 120, 90, 255), width=2)

    def paste(self, picture, x, y, scale=1):
        """Places a texel picture; returns a mapper from texel coordinates to figure pixels."""
        self.image.alpha_composite(picture if isinstance(picture, Image.Image) else on_paper(picture, scale), (x, y))
        return lambda tx, ty: (x + tx * scale, y + ty * scale)

    def grid(self, at, width, height, step, colour=(40, 28, 22, 70)):
        """Thin lines every `step` texels over a placed picture."""
        layer = Image.new('RGBA', self.image.size)
        draw = ImageDraw.Draw(layer)
        x0, y0 = at(0, 0)
        x1, y1 = at(width, height)
        for tx in range(step, width, step):
            draw.line((at(tx, 0)[0], y0, at(tx, 0)[0], y1 - 1), fill=colour, width=1)
        for ty in range(step, height, step):
            draw.line((x0, at(0, ty)[1], x1 - 1, at(0, ty)[1]), fill=colour, width=1)
        self.image.alpha_composite(layer)

    def box(self, at, x0, y0, x1, y1, number, width=3):
        """Outlines texels x0..x1, y0..y1 (exclusive end) in the colour of `number`."""
        left, top = at(x0, y0)
        right, bottom = at(x1, y1)
        self.draw.rectangle((left, top, right - 1, bottom - 1), outline=COLOURS[number - 1], width=width)

    def badge(self, x, y, number, radius=15):
        self.draw.rectangle((x - radius, y - radius, x + radius, y + radius), fill=COLOURS[number - 1])
        self.draw.text((x, y + 1), str(number), font=font(int(radius * 1.25)), fill=(255, 255, 255), anchor='mm')

    def arrow(self, start, end, number=None, width=5):
        colour = COLOURS[number - 1] if number else (255, 255, 255)
        direction = np.subtract(end, start).astype(float)
        direction /= np.hypot(*direction)
        normal = np.array([-direction[1], direction[0]])
        tip = np.array(end, float)
        base = tip - direction * 20
        head = [tuple(tip), tuple(base + normal * 11), tuple(base - normal * 11)]
        self.draw.line((start, tuple(base)), fill=colour, width=width)
        self.draw.polygon(head, fill=colour)

    def save(self, name):
        self.image.save(OUT + '/' + name, optimize=True)


def centre(at, x0, y0, x1, y1):
    left, top = at(x0, y0)
    right, bottom = at(x1, y1)
    return (left + right) // 2, (top + bottom) // 2


def beside(at, x0, y0, x1, y1, where, gap=24):
    """A badge spot just outside texels x0..x1, y0..y1."""
    cx, cy = centre(at, x0, y0, x1, y1)
    left, top = at(x0, y0)
    right, bottom = at(x1, y1)
    return {'above': (cx, top - gap), 'below': (cx, bottom + gap), 'left': (left - gap, cy), 'right': (right + gap, cy)}[where]


def quarter_box(cx, cz, u, v):
    x, y = cx * CHUNK + u * QUARTER, cz * CHUNK + v * QUARTER
    return x, y, x + QUARTER, y + QUARTER


def chunk_box(cx, cz, width=1, height=1):
    return cx * CHUNK, cz * CHUNK, (cx + width) * CHUNK, (cz + height) * CHUNK


# Tile Textures


def sheet_layout(tiles):
    """The water sheet with its five kinds of pieces, and a small lake drawn from them."""
    sheet = tiles.image(tiles.set('water').textures[0])
    lake = Fragment(tiles, ['......', '.WWWW.', '.WWWW.', '.WW...', '.WW.W.', '......'], {'W': 'water'})
    sheet_scale, map_scale = 10, 5
    figure = Figure(MARGIN * 2 + 32 * sheet_scale + GAP * 2 + 96 * map_scale, MARGIN * 2 + 48 * sheet_scale)
    at = figure.paste(sheet, MARGIN, MARGIN, sheet_scale)
    figure.grid(at, 32, 48, QUARTER)
    figure.box(at, 0, 0, 16, 16, 1)
    figure.box(at, 16, 0, 32, 16, 2)
    for x, y in ((0, 16), (24, 16), (0, 40), (24, 40)):
        figure.box(at, x, y, x + 8, y + 8, 3)
    for x0, y0, x1, y1 in ((8, 16, 24, 24), (8, 40, 24, 48), (0, 24, 8, 40), (24, 24, 32, 40)):
        figure.box(at, x0, y0, x1, y1, 4)
    figure.box(at, 8, 24, 24, 40, 5)
    figure.badge(*centre(at, 0, 0, 16, 16), 1)
    figure.badge(*centre(at, 16, 0, 32, 16), 2)
    figure.badge(*centre(at, 0, 16, 8, 24), 3)
    figure.badge(*centre(at, 8, 16, 24, 24), 4)
    figure.badge(*centre(at, 8, 24, 24, 40), 5)
    at = figure.paste(lake.top, MARGIN + 32 * sheet_scale + GAP * 2, MARGIN, map_scale)
    figure.box(at, *chunk_box(4, 4), 1, 3)
    figure.badge(*beside(at, *chunk_box(4, 4), 'below'), 1)
    figure.box(at, *quarter_box(2, 2, 1, 1), 2, 3)
    figure.badge(*beside(at, *quarter_box(2, 2, 1, 1), 'right'), 2)
    figure.box(at, *quarter_box(1, 1, 0, 0), 3, 3)
    figure.badge(*beside(at, *quarter_box(1, 1, 0, 0), 'above'), 3)
    figure.box(at, *quarter_box(3, 1, 0, 0), 4, 3)
    figure.badge(*beside(at, *quarter_box(3, 1, 0, 0), 'above'), 4)
    figure.box(at, *quarter_box(2, 2, 0, 0), 5, 3)
    figure.badge(*beside(at, *quarter_box(2, 2, 0, 0), 'left'), 5)
    figure.save('sheet_layout.png')


def sheet_swap(tiles):
    """The middle 16x16 of the forest sheet and how inside chunks draw its quarters crosswise."""
    sheet = tiles.image(tiles.set('forest').textures[0])
    patch = Fragment(tiles, ['FFFF'] * 4, {'F': 'forest'})
    scale = 10
    figure = Figure(MARGIN * 2 + 32 * scale * 2 + GAP * 3, MARGIN * 2 + 32 * scale)
    at = figure.paste(sheet[16:48], MARGIN, MARGIN, scale)
    figure.grid(at, 32, 32, QUARTER)
    for number, (x, y) in enumerate(((8, 8), (16, 8), (8, 16), (16, 16)), 1):
        figure.box(at, x, y, x + QUARTER, y + QUARTER, number, 3)
        figure.badge(*centre(at, x, y, x + QUARTER, y + QUARTER), number)
    left = MARGIN + 32 * scale + GAP * 3
    figure.arrow((left - GAP * 3 + 10, MARGIN + 16 * scale), (left - 10, MARGIN + 16 * scale))
    at = figure.paste(patch.top[16:48, 16:48], left, MARGIN, scale)
    for cz in range(2):
        for cx in range(2):
            for number, (u, v) in zip((4, 3, 2, 1), ((0, 0), (1, 0), (0, 1), (1, 1))):
                figure.box(at, *quarter_box(cx, cz, u, v), number, 2)
                figure.badge(*centre(at, *quarter_box(cx, cz, u, v)), number, 13)
    for cz in range(2):
        for cx in range(2):
            figure.draw.rectangle((*at(cx * CHUNK, cz * CHUNK), at((cx + 1) * CHUNK, (cz + 1) * CHUNK)[0] - 1, at((cx + 1) * CHUNK, (cz + 1) * CHUNK)[1] - 1), outline=LINE, width=4)
    figure.save('sheet_swap.png')


def seam_bands(figure, at, colour):
    """Shades the seam pixels of a placed sheet: columns 15, 16, 31 and rows 0, 15, 31, 32."""
    layer = Image.new('RGBA', figure.image.size)
    draw = ImageDraw.Draw(layer)
    for column in (15, 16, 31):
        draw.rectangle((*at(column, 0), at(column + 1, 48)[0] - 1, at(column + 1, 48)[1] - 1), fill=colour + (120,))
    for row in (0, 15, 31, 32):
        draw.rectangle((*at(0, row), at(32, row + 1)[0] - 1, at(32, row + 1)[1] - 1), fill=colour + (120,))
    figure.image.alpha_composite(layer)


def variants(tiles):
    """Snow: the rolled sheet, a variant with the same seam pixels, and a snowfield mixing them."""
    field = Fragment(tiles, ['SSSSSSS'] * 5, {'S': 'snow'})
    rolled = tiles.set('snow').textures[0]
    other = TEXTURE_IDS + 'overworld/snow/snow6.png'
    sheet_scale, map_scale = 5, 4
    sheet_height = 48 * sheet_scale + 56
    map_height = 5 * CHUNK * map_scale
    figure = Figure(MARGIN * 2 + 32 * sheet_scale * 2 + GAP + GAP * 2 + 7 * CHUNK * map_scale, MARGIN * 2 + sheet_height)
    for index, texture_id in enumerate((rolled, other)):
        at = figure.paste(tiles.image(texture_id), MARGIN + index * (32 * sheet_scale + GAP), MARGIN, sheet_scale)
        seam_bands(figure, at, COLOURS[2])
        figure.badge(*beside(at, 0, 0, 32, 48, 'below', 28), index + 1)
    figure.badge(*centre(at, 16, 20, 17, 28), 3)
    at = figure.paste(field.top, MARGIN + 32 * sheet_scale * 2 + GAP * 3, MARGIN + (sheet_height - map_height) // 2, map_scale)
    for (cx, cz), texture_id in sorted(field.textures.items()):
        if texture_id == other:
            figure.box(at, *chunk_box(cx, cz), 2, 3)
    first = min((cz, cx) for (cx, cz), texture_id in field.textures.items() if texture_id == other)
    figure.badge(*beside(at, *chunk_box(first[1], first[0]), 'above', 22), 2)
    figure.box(at, *chunk_box(3, 4), 1, 3)
    figure.badge(*beside(at, *chunk_box(3, 4), 'below', 22), 1)
    figure.save('variants.png')


def fill_picture(tiles):
    """Deep frozen ocean: its sheet, its 64x64 fill picture, and the fill laid by world position on the map."""
    texture_id = tiles.set('deep_frozen_ocean').textures[0]
    rows = ['OOOOOOOOOOOO'] * 3 + ['OOOOOOOOO..O', 'OOOOOOOO...O', 'OOOOOOOOO.OO', 'OOOOOOOOOOOO']
    sea = Fragment(tiles, rows, {'O': 'deep_frozen_ocean'}, origin=(0, -1))
    crop = sea.top[CHUNK:CHUNK * 6, CHUNK:CHUNK * 11]
    sheet_scale, fill_scale, map_scale = 6, 4, 4
    width = MARGIN * 2 + 10 * CHUNK * map_scale
    figure = Figure(width, MARGIN * 2 + 48 * sheet_scale + GAP + 5 * CHUNK * map_scale)
    at = figure.paste(tiles.image(texture_id), MARGIN + 60, MARGIN, sheet_scale)
    figure.badge(*beside(at, 0, 0, 32, 48, 'left', 34), 1)
    at = figure.paste(tiles.fill(texture_id), width - MARGIN - 60 - 64 * fill_scale, MARGIN + (48 * sheet_scale - 64 * fill_scale) // 2, fill_scale)
    figure.box(at, 0, 0, 64, 64, 2, 3)
    figure.badge(*beside(at, 0, 0, 64, 64, 'left', 34), 2)
    at = figure.paste(crop, MARGIN, MARGIN + 48 * sheet_scale + GAP, map_scale)
    # The crop starts at fragment chunk 1, which is world chunk x 1, z 0; the fill repeats every 4 world chunks.
    figure.box(at, *chunk_box(3, 0, 4, 4), 2, 4)
    figure.badge(*centre(at, *chunk_box(3, 0, 4, 4)), 2)
    figure.box(at, *chunk_box(7, 2, 3, 3), 1, 3)
    figure.badge(*beside(at, *chunk_box(7, 2, 3, 3), 'above', 22), 1)
    figure.save('fill_picture.png')


def meet_land(tiles):
    """Default meeting, stitch and flows_into between land tiles."""
    rows = ['...........',
            '.PPPPPSSSS.',
            '.PUUPPSSSS.',
            '.PUUPPSIIS.',
            '.PPPPPSIIS.',
            '......SSSS.',
            '...........']
    land = Fragment(tiles, rows, {'P': 'plains', 'U': 'sunflowers', 'S': 'snow', 'I': 'ice'})
    scale = 5
    figure = Figure(MARGIN * 2 + 11 * CHUNK * scale, MARGIN * 2 + 7 * CHUNK * scale)
    at = figure.paste(land.top, MARGIN, MARGIN, scale)
    figure.box(at, 5 * CHUNK + 8, CHUNK, 6 * CHUNK + 8, 5 * CHUNK, 1, 3)
    figure.badge(*beside(at, 5 * CHUNK + 8, CHUNK, 6 * CHUNK + 8, 5 * CHUNK, 'below', 22), 1)
    figure.box(at, *chunk_box(2, 2, 2, 2), 2, 3)
    figure.badge(*beside(at, *chunk_box(2, 2, 2, 2), 'below', 22), 2)
    figure.box(at, *chunk_box(7, 3, 2, 2), 3, 3)
    figure.badge(*beside(at, *chunk_box(7, 3, 2, 2), 'above', 22), 3)
    figure.save('meet_land.png')


def meet_water(tiles):
    """A river blending into the sea, and a beach between the sea and plains."""
    rows = ['....R.....',
            '....R.....',
            'WWWWWWWB..',
            'WWWWWWWBP.',
            'WWWWWWBBPP',
            'WWWWWBBPPP']
    coast = Fragment(tiles, rows, {'W': 'water', 'R': 'ow_river', 'B': 'shore', 'P': 'plains'})
    scale = 5
    figure = Figure(MARGIN * 2 + 10 * CHUNK * scale, MARGIN * 2 + 6 * CHUNK * scale)
    at = figure.paste(coast.top, MARGIN, MARGIN, scale)
    figure.box(at, 4 * CHUNK - 4, 2 * CHUNK - 6, 5 * CHUNK + 4, 2 * CHUNK + 6, 1, 3)
    figure.badge(*beside(at, 4 * CHUNK - 4, 2 * CHUNK - 6, 5 * CHUNK + 4, 2 * CHUNK + 6, 'right', 26), 1)
    figure.box(at, *chunk_box(7, 2, 1, 2), 2, 3)
    figure.badge(*beside(at, *chunk_box(7, 2, 1, 2), 'above', 22), 2)
    figure.box(at, 6 * CHUNK + 8, 2 * CHUNK, 7 * CHUNK, 4 * CHUNK, 3, 3)
    figure.badge(*beside(at, 6 * CHUNK + 8, 2 * CHUNK, 7 * CHUNK, 4 * CHUNK, 'left', 26), 3)
    figure.box(at, 8 * CHUNK - 4, 3 * CHUNK, 8 * CHUNK + 8, 4 * CHUNK, 4, 3)
    figure.badge(*beside(at, 8 * CHUNK - 4, 3 * CHUNK, 8 * CHUNK + 8, 4 * CHUNK, 'right', 30), 4)
    figure.save('meet_water.png')


# Biome Tiles


def biome_votes(tiles):
    """The surface scan of one coastal chunk: ocean, beach and plains columns, and the tile that wins."""
    kinds = np.zeros((16, 16), int)
    order = sorted(((x + z + (x * 7 + z * 3) % 5 * 0.3, x, z) for z in range(16) for x in range(16)))
    for rank, (_, x, z) in enumerate(order):
        kinds[z, x] = 0 if rank < 60 else 1 if rank < 106 else 2
    sources = []
    for name in ('water', 'shore', 'plains'):
        sheet = tiles.image(tiles.set(name).textures[0])
        block = np.concatenate([np.concatenate([sheet[32:40, 16:24], sheet[32:40, 8:16]], 1), np.concatenate([sheet[24:32, 16:24], sheet[24:32, 8:16]], 1)], 0)
        sources.append(np.tile(block, (5, 5, 1)))
    cell = 5
    columns = np.zeros((16 * cell, 16 * cell, 4), np.int32)
    for z in range(16):
        for x in range(16):
            columns[z * cell:(z + 1) * cell, x * cell:(x + 1) * cell] = sources[kinds[z, x]][z * cell:(z + 1) * cell, x * cell:(x + 1) * cell]
    result = Fragment(tiles, ['W'], {'W': 'water'}).top
    scale = 4
    side = 16 * cell * scale
    figure = Figure(MARGIN * 2 + side * 2 + GAP * 4, MARGIN * 2 + side)
    at = figure.paste(columns, MARGIN, MARGIN, scale)
    figure.grid(at, 16 * cell, 16 * cell, cell, (40, 28, 22, 90))
    for kind, number in ((0, 1), (1, 2), (2, 3)):
        spots = [(x, z) for z in range(16) for x in range(16) if kinds[z, x] == kind]
        x, z = sorted(spots, key=lambda spot: abs(spot[0] - np.mean([s[0] for s in spots])) + abs(spot[1] - np.mean([s[1] for s in spots])))[0]
        figure.badge(*centre(at, x * cell, z * cell, (x + 1) * cell, (z + 1) * cell), number)
    left = MARGIN + side + GAP * 4
    figure.arrow((left - GAP * 4 + 12, MARGIN + side // 2), (left - 12, MARGIN + side // 2))
    at = figure.paste(result, left, MARGIN, side // CHUNK)
    figure.badge(*centre(at, 0, 0, CHUNK, CHUNK), 4)
    figure.save('biome_votes.png')


def biome_hills(tiles):
    """The shipped plains rule: plains, hills for hilly chunks and bare mountains for peaks."""
    rows = ['PPPPHHHMMM',
            'PPPHHHHMMM',
            'PPPPHHHHMM',
            'PPPPPHHHMM',
            'PPPPPHHHHM']
    land = Fragment(tiles, rows, {'P': 'plains', 'H': 'hills', 'M': 'mountains_naked'})
    scale = 5
    figure = Figure(MARGIN * 2 + 10 * CHUNK * scale, MARGIN * 2 + 5 * CHUNK * scale)
    at = figure.paste(land.top, MARGIN, MARGIN, scale)
    figure.badge(*centre(at, *chunk_box(1, 2)), 1)
    figure.badge(*centre(at, *chunk_box(5, 2)), 2)
    figure.badge(*centre(at, *chunk_box(8, 1)), 3)
    figure.save('biome_hills.png')


def biome_structures(tiles):
    """A Nether fortress crossing over lava: tile_x and tile_z spans and the crossing piece."""
    rows = ['LLLLLZLLLL',
            'LLLLLZLLLL',
            'LXXXXCXXXL',
            'LLLLLZLLLL',
            'LLLLLZLLLL']
    fortress = Fragment(tiles, rows, {'L': 'lava', 'X': 'nether_bridge_x', 'Z': 'nether_bridge_z', 'C': 'nether_bridge'})
    scale = 5
    figure = Figure(MARGIN * 2 + 10 * CHUNK * scale, MARGIN * 2 + 5 * CHUNK * scale)
    at = figure.paste(fortress.top, MARGIN, MARGIN, scale)
    figure.box(at, *chunk_box(1, 2, 4, 1), 1, 3)
    figure.badge(*beside(at, *chunk_box(1, 2, 4, 1), 'above', 22), 1)
    figure.box(at, *chunk_box(5, 3, 1, 2), 2, 3)
    figure.badge(*beside(at, *chunk_box(5, 3, 1, 2), 'right', 26), 2)
    figure.box(at, *chunk_box(5, 2), 3, 3)
    figure.badge(*beside(at, *chunk_box(5, 2), 'above', 22), 3)
    figure.save('biome_structures.png')


# Map Paper

PARCHMENT = 'gui/journal/parchment/'
BLEED_ROWS = ((0, -1), (1, 0), (0, 1), (-1, 0), (1, -1), (1, 1), (-1, 1), (-1, -1))


def bleed_cells(explored, width, height):
    """Parchment.drawBleed: (cell, row of bleed.png) for every unexplored cell beside an explored one."""
    cells = []
    for z in range(height):
        for x in range(width):
            if (x, z) in explored:
                continue
            near = [(x + dx, z + dz) in explored for dx, dz in BLEED_ROWS]
            for row in range(4):
                if near[row]:
                    cells.append(((x, z), row))
            for row, (first, second) in zip(range(4, 8), ((0, 1), (2, 1), (2, 3), (0, 3))):
                if near[row] and not near[first] and not near[second]:
                    cells.append(((x, z), row))
    return cells


def stamp(top, art, x, y):
    """Alpha-composites texel art onto a fragment."""
    height, width = art.shape[:2]
    target = top[y:y + height, x:x + width]
    alpha = art[..., 3:4] / 255
    target[..., :3] = (art[..., :3] * alpha + target[..., :3] * (1 - alpha)).round()
    target[..., 3] = np.maximum(target[..., 3], art[..., 3])


def draw_bleed(fragment, bleed):
    explored = set(fragment.names)
    for (x, z), row in bleed_cells(explored, fragment.width, fragment.height):
        variant = (x * 7 + z * 13) % 4
        stamp(fragment.top, bleed[row * CHUNK:(row + 1) * CHUNK, variant * CHUNK:(variant + 1) * CHUNK], x * CHUNK, z * CHUNK)


def paper_bleed(tiles):
    """bleed.png with its eight rows, and where each row is drawn around explored cells."""
    bleed = texture(PARCHMENT + 'bleed.png')
    rows = ['.......',
            '..FFF..',
            '..FFFF.',
            '...FF..',
            '.......',
            '.......']
    patch = Fragment(tiles, rows, {'F': 'forest'})
    draw_bleed(patch, bleed)
    sheet_scale, map_scale = 3, 5
    map_height = len(rows) * CHUNK * map_scale
    figure = Figure(MARGIN * 2 + 44 + 64 * sheet_scale + GAP * 2 + len(rows[0]) * CHUNK * map_scale, MARGIN * 2 + map_height)
    at = figure.paste(bleed, MARGIN + 44, MARGIN + (map_height - 128 * sheet_scale) // 2, sheet_scale)
    figure.grid(at, 64, 128, CHUNK, (40, 28, 22, 110))
    for row in range(8):
        figure.badge(*beside(at, 0, row * CHUNK, 16, (row + 1) * CHUNK, 'left', 26), row + 1)
    at = figure.paste(patch.top, MARGIN + 44 + 64 * sheet_scale + GAP * 2, MARGIN, map_scale)
    cells = bleed_cells(set(patch.names), patch.width, patch.height)
    for row in range(8):
        # One cell per row, picked among cells that draw only that row so the badge is unambiguous.
        x, z = next(cell for cell, drawn in cells if drawn == row and sum(1 for other, _ in cells if other == cell) == 1)
        figure.badge(*centre(at, *chunk_box(x, z)), row + 1, 14)
    figure.save('paper_bleed.png')


def paper_sheets():
    """wear.png and crease.png with their parts numbered."""
    wear = texture(PARCHMENT + 'wear.png')
    crease = texture(PARCHMENT + 'crease.png')
    scale = 5
    figure = Figure(MARGIN * 2 + 128 * scale, MARGIN * 2 + 64 * scale + GAP + 16 * scale)
    at = figure.paste(wear, MARGIN, MARGIN, scale)
    figure.grid(at, 128, 64, 32, (40, 28, 22, 110))
    figure.box(at, 0, 0, 128, 32, 1, 3)
    figure.box(at, 0, 32, 128, 64, 2, 3)
    figure.badge(*centre(at, 0, 0, 32, 32), 1)
    figure.badge(*centre(at, 0, 32, 32, 64), 2)
    at = figure.paste(crease, MARGIN + (128 - 64) * scale // 2, MARGIN + 64 * scale + GAP, scale)
    figure.box(at, 0, 0, 32, 16, 3, 3)
    figure.box(at, 32, 0, 64, 16, 4, 3)
    figure.badge(*beside(at, 0, 0, 32, 16, 'left', 26), 3)
    figure.badge(*beside(at, 32, 0, 64, 16, 'right', 26), 4)
    figure.save('paper_sheets.png')


def paper_layers(tiles):
    """Unexplored paper around a few explored chunks: a motif, a wear stain, creases and bleed."""
    bleed = texture(PARCHMENT + 'bleed.png')
    wear = texture(PARCHMENT + 'wear.png')
    crease = texture(PARCHMENT + 'crease.png')
    motif = texture('gui/journal/backdrop/overworld/waves_1.png')
    rows = ['..........',
            '..........',
            '.....PPF..',
            '....PPPFF.',
            '.....PPF..',
            '..........',
            '..........',
            '..........']
    patch = Fragment(tiles, rows, {'P': 'plains', 'F': 'forest'})
    explored = set(patch.names)
    stamp(patch.top, wear[0:32, 32:64], 0, 5 * CHUNK)
    crease_column, crease_row = 6, 6
    for z in range(patch.height):
        if (crease_column, z) not in explored:
            stamp(patch.top, crease[:, (z % 2) * CHUNK:(z % 2 + 1) * CHUNK], crease_column * CHUNK, z * CHUNK)
    for x in range(patch.width):
        if (x, crease_row) not in explored:
            stamp(patch.top, crease[:, (2 + x % 2) * CHUNK:(3 + x % 2) * CHUNK], x * CHUNK, crease_row * CHUNK)
    stamp(patch.top, motif, CHUNK + 5, CHUNK + 4)
    draw_bleed(patch, bleed)
    scale = 5
    figure = Figure(MARGIN * 2 + patch.width * CHUNK * scale, MARGIN * 2 + patch.height * CHUNK * scale)
    at = figure.paste(patch.top, MARGIN, MARGIN, scale)
    figure.badge(*beside(at, CHUNK + 5, CHUNK + 4, CHUNK + 21, CHUNK + 11, 'below', 30), 1)
    figure.box(at, *chunk_box(0, 5, 2, 2), 2, 3)
    figure.badge(*beside(at, *chunk_box(0, 5, 2, 2), 'right', 26), 2)
    figure.badge(*centre(at, *chunk_box(crease_column, 0)), 3)
    figure.badge(*centre(at, *chunk_box(9, crease_row)), 3)
    figure.badge(*centre(at, *chunk_box(9, 3)), 4)
    figure.save('paper_layers.png')


def main():
    os.makedirs(OUT, exist_ok=True)
    tiles = Tiles()
    sheet_layout(tiles)
    sheet_swap(tiles)
    variants(tiles)
    fill_picture(tiles)
    meet_land(tiles)
    meet_water(tiles)
    biome_votes(tiles)
    biome_hills(tiles)
    biome_structures(tiles)
    paper_bleed(tiles)
    paper_sheets()
    paper_layers(tiles)


if __name__ == '__main__':
    main()
