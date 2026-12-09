#!/usr/bin/env python3
"""Offline journal map preview.

Renders saved map tiles of a dev world with the same autotile rules as the client
(Autotile, TextureSet, TileObjects), so tile sheets can be checked without starting the game.

    python3 docs/tools/map_preview.py <chunkX> <chunkZ> <radius> <out.png> [scale] [world]

Reads definitions from common/src/generated (run datagen first) and sheets from common/src/main.
"""
import glob
import gzip
import json
import os
import struct
import sys

import numpy as np
from PIL import Image

ROOT = os.path.dirname(os.path.dirname(os.path.dirname(os.path.abspath(__file__))))
GENERATED = ROOT + '/common/src/generated/resources/assets/wanderers_journal/wanderers_journal/tiles'
ASSETS = ROOT + '/common/src/main/resources/assets/'
PAPER = np.array([240, 225, 200, 255], np.float32) / 255
WASH = 200
SAME_COLOUR = 24
FAINT_INK = 100


def read_palette(folder):
    data = gzip.open(folder + '/palette.dat').read()
    count = struct.unpack('>i', data[1:5])[0]
    ids = ['wanderers_journal:unknown']
    position = 5
    for _ in range(count):
        length = struct.unpack('>H', data[position:position + 2])[0]
        name = data[position + 2:position + 2 + length].decode()
        position += 2 + length
        if name not in ids:
            ids.append(name)
    return ids


def read_tiles(folder):
    tiles = {}
    for path in glob.glob(folder + '/r.*.dat'):
        _, rx, rz, _ = os.path.basename(path).split('.')
        values = struct.unpack('>1024h', gzip.open(path).read()[1:2049])
        for index, value in enumerate(values):
            if value:
                tiles[(int(rx) * 32 + (index & 31), int(rz) * 32 + (index >> 5))] = value
    return tiles


class Sheets:
    def __init__(self):
        self.images = {}
        self.exteriors = {}

    def image(self, texture):
        if texture not in self.images:
            namespace, path = texture.split(':')
            self.images[texture] = np.asarray(Image.open(ASSETS + namespace + '/' + path).convert('RGBA')).astype(np.float32) / 255
        return self.images[texture]

    def fill(self, texture):
        namespace, path = texture.split(':')
        file = ASSETS + namespace + '/' + path[:-len('.png')] + '_fill.png'
        return self.image(texture[:-len('.png')] + '_fill.png') if os.path.exists(file) else None

    def exterior(self, texture):
        if texture in self.exteriors:
            return self.exteriors[texture]
        sheet = (self.image(texture) * 255).astype(int)
        quarter = sheet.shape[1] // 4
        exterior = np.zeros(sheet.shape[:2], bool)
        for row in range(6):
            for column in range(4):
                if 1 <= column <= 2 and 3 <= row <= 4:
                    continue
                piece = sheet[row * quarter:(row + 1) * quarter, column * quarter:(column + 1) * quarter]
                full = sheet[(4 - row % 2) * quarter:(5 - row % 2) * quarter, (2 - column % 2) * quarter:(3 - column % 2) * quarter]
                alpha = piece[..., 3]
                free = (np.abs(piece - full).sum(-1) > SAME_COLOUR) & (alpha < WASH) & ~((alpha > full[..., 3]) & (alpha < FAINT_INK))
                side = 0 if column % 2 == 0 else quarter - 1
                end = 0 if row % 2 == 0 else quarter - 1
                concave = row < 2 and column >= 2
                side_open = not concave and (row < 2 or column in (0, 3))
                end_open = not concave and (row < 2 or row in (2, 5))
                seeds = [(side, end)] if concave else []
                seeds += [(side, i) for i in range(quarter)] if side_open else []
                seeds += [(i, end) for i in range(quarter)] if end_open else []
                mask = np.zeros((quarter, quarter), bool)
                stack = []
                for x, y in seeds:
                    if free[y, x] and not mask[y, x]:
                        mask[y, x] = True
                        stack.append((x, y))
                while stack:
                    x, y = stack.pop()
                    for nx, ny in ((x - 1, y), (x + 1, y), (x, y - 1), (x, y + 1)):
                        if 0 <= nx < quarter and 0 <= ny < quarter and free[ny, nx] and not mask[ny, nx]:
                            mask[ny, nx] = True
                            stack.append((nx, ny))
                exterior[row * quarter:(row + 1) * quarter, column * quarter:(column + 1) * quarter] = mask
        self.exteriors[texture] = exterior
        return exterior


class TileSet:
    def __init__(self, name, definition):
        self.name = name
        self.definition = definition
        textures = []
        for entry in definition.get('textures', []):
            textures += [entry['texture']] * entry.get('weight', 1)
        self.structure = any('/structures/' in texture for texture in textures)
        self.textures = textures
        self.both, self.horizontal, self.vertical, self.flows = set(), set(), set(), set()
        self.waters = []

    def shores_onto(self, other):
        return bool(self.waters) and other not in self.flows

    def stitches_horizontally(self, other):
        if other is self or other in self.horizontal:
            return True
        return self.shores_onto(other) and not any(water.stitches_horizontally(other) for water in self.waters)

    def stitches_vertically(self, other):
        if other is self or other in self.vertical:
            return True
        return self.shores_onto(other) and not any(water.stitches_vertically(other) for water in self.waters)

    def stitches_to(self, other):
        if other is self or other in self.both:
            return True
        return self.shores_onto(other) and not any(water.stitches_to(other) for water in self.waters)

    def draws_over(self, other):
        return other in self.flows

    def mix(self, sheets):
        self.edge_textures = self.textures
        if self.structure or len(self.textures) < 2:
            return
        rolled = self.textures[0]
        self.edge_textures = [texture for texture in self.textures if texture == rolled or lines_match(sheets, rolled, texture, quarter_edges)]
        self.textures = [texture for texture in self.textures if texture == rolled or lines_match(sheets, rolled, texture, chunk_seams)]


def chunk_seams(shape, quarter):
    seam = np.zeros(shape, bool)
    seam[:, [2 * quarter - 1, 2 * quarter, 4 * quarter - 1]] = True
    seam[[0, 2 * quarter - 1, 4 * quarter - 1, 4 * quarter], :] = True
    return seam


def quarter_edges(shape, quarter):
    rows = np.arange(shape[0]) % quarter
    columns = np.arange(shape[1]) % quarter
    return ((rows == 0) | (rows == quarter - 1))[:, None] | ((columns == 0) | (columns == quarter - 1))[None, :]


def lines_match(sheets, first, second, lines):
    if sheets.fill(first) is not None or sheets.fill(second) is not None:
        return False
    a = (sheets.image(first) * 255).round().astype(int)
    b = (sheets.image(second) * 255).round().astype(int)
    if a.shape != b.shape:
        return False
    visible = (a[..., 3] != 0) | (b[..., 3] != 0)
    return not (lines(a.shape[:2], a.shape[1] // 4) & visible & (np.abs(a - b).sum(-1) > SAME_COLOUR)).any()


def variation(chunk_x, chunk_z):
    """Autotile.variation: Mth.getSeed(x, z, x * z) with Java int and long overflow."""
    def to_int(value):
        value &= 0xFFFFFFFF
        return value - (1 << 32) if value >> 31 else value

    def to_long(value):
        value &= (1 << 64) - 1
        return value - (1 << 64) if value >> 63 else value

    seed = to_long(to_int(chunk_x * 3129871) ^ to_long(to_int(chunk_x * chunk_z) * 116129781) ^ chunk_z)
    seed = to_long(seed * seed * 42317861 + seed * 11)
    return (seed >> 16) & 0x7FFFFFFF


def load_sets(sheets):
    sets = {}
    for path in glob.glob(GENERATED + '/*.json'):
        name = 'wanderers_journal:' + os.path.basename(path)[:-5]
        sets[name] = TileSet(name, json.load(open(path)))
    groups = {}
    for tile in sets.values():
        for group in tile.definition.get('groups', []):
            groups.setdefault(group, []).append(tile)

    def resolve(ref, tile):
        """TileTextures.resolve: '#group' names every member but the referring tile."""
        if ref.startswith('#'):
            return [member for member in groups.get(ref[1:], []) if member is not tile]
        return [sets[ref]] if ref in sets else []

    for tile in sets.values():
        for name, mode in tile.definition.get('stitch', {}).items():
            for other in resolve(name, tile):
                if mode in ('both', 'horizontal'):
                    tile.horizontal.add(other)
                if mode in ('both', 'vertical'):
                    tile.vertical.add(other)
                if mode == 'both':
                    tile.both.add(other)
        if 'shore' in tile.definition:
            tile.waters = resolve(tile.definition['shore']['water'], tile)
        tile.flows = {other for name in tile.definition.get('flows_into', []) for other in resolve(name, tile)}
    for tile in sets.values():
        tile.mix(sheets)
    return sets


COLUMNS = {'SINGLE': lambda u: u, 'CONCAVE': lambda u: 2 + u, 'CONVEX': lambda u: u * 3, 'VERTICAL': lambda u: u * 3, 'HORIZONTAL': lambda u: 2 - u, 'FULL': lambda u: 2 - u}
ROWS = {'CONCAVE': lambda v: v, 'SINGLE': lambda v: v, 'CONVEX': lambda v: 2 + v * 3, 'HORIZONTAL': lambda v: 2 + v * 3, 'VERTICAL': lambda v: 4 - v, 'FULL': lambda v: 4 - v}


def shape(tile, side_h, side_v, diagonal, far_h, far_v):
    result = 'CONVEX'
    if tile.stitches_horizontally(side_h):
        result = 'HORIZONTAL'
    if tile.stitches_vertically(side_v):
        result = 'CONCAVE' if result == 'HORIZONTAL' else 'VERTICAL'
        if result == 'CONCAVE' and tile.stitches_to(diagonal):
            result = 'FULL'
    if result == 'CONVEX' and not tile.stitches_vertically(far_v) and not tile.stitches_horizontally(far_h):
        result = 'SINGLE'
    return result


def quarter_of(image, column, row, size=8):
    return image[row * size:(row + 1) * size, column * size:(column + 1) * size]


def render(tiles, ids, sets, sheets, chunk_x0, chunk_z0, chunk_x1, chunk_z1, scale):
    none = TileSet('none', {})
    width = (chunk_x1 - chunk_x0) * 16
    height = (chunk_z1 - chunk_z0) * 16
    top = np.zeros((height, width, 4), np.float32)

    def at(x, z):
        value = tiles.get((x, z), 0)
        return sets.get(ids[value], none) if value else none

    for chunk_z in range(chunk_z0, chunk_z1):
        for chunk_x in range(chunk_x0, chunk_x1):
            tile = at(chunk_x, chunk_z)
            if not tile.textures:
                continue
            north, south, west, east = at(chunk_x, chunk_z - 1), at(chunk_x, chunk_z + 1), at(chunk_x - 1, chunk_z), at(chunk_x + 1, chunk_z)
            corners = at(chunk_x - 1, chunk_z - 1), at(chunk_x + 1, chunk_z - 1), at(chunk_x - 1, chunk_z + 1), at(chunk_x + 1, chunk_z + 1)
            parts = ((0, 0, west, north, corners[0], east, south), (1, 0, east, north, corners[1], west, south), (0, 1, west, south, corners[2], east, north), (1, 1, east, south, corners[3], west, north))
            inside = all(shape(tile, *part[2:]) == 'FULL' for part in parts)
            chosen = variation(chunk_x + 1, chunk_z + 1)
            textures = tile.textures if inside else tile.edge_textures
            texture = textures[chosen % len(textures)]
            for part_u, part_v, side_h, side_v, diagonal, far_h, far_v in parts:
                x = (chunk_x - chunk_x0) * 16 + part_u * 8
                y = (chunk_z - chunk_z0) * 16 + part_v * 8
                kind = shape(tile, side_h, side_v, diagonal, far_h, far_v)
                column, row = COLUMNS[kind](part_u), ROWS[kind](part_v)
                full_column, full_row = COLUMNS['FULL'](part_u), ROWS['FULL'](part_v)
                if kind == 'FULL':
                    fill = sheets.fill(texture)
                    if fill is None:
                        top[y:y + 8, x:x + 8] = quarter_of(sheets.image(texture), column, row)
                    else:
                        top[y:y + 8, x:x + 8] = quarter_of(fill, (chunk_x * 2 + part_u) % (fill.shape[1] // 8), (chunk_z * 2 + part_v) % (fill.shape[0] // 8))
                    continue
                side = diagonal if kind == 'CONCAVE' else side_h
                end = diagonal if kind == 'CONCAVE' else side_v
                piece = quarter_of(sheets.image(texture), column, row).copy()
                mask = quarter_of(sheets.exterior(texture), column, row)
                for py in range(8):
                    for px in range(8):
                        if not mask[py, px]:
                            continue
                        to_side = px if column % 2 == 0 else 7 - px
                        to_end = py if row % 2 == 0 else 7 - py
                        side_open = kind != 'CONCAVE' and (row < 2 or column in (0, 3))
                        end_open = kind != 'CONCAVE' and (row < 2 or row in (2, 5))
                        ground = side if kind == 'CONCAVE' or side_open and (not end_open or to_side <= to_end) else end
                        if tile.draws_over(ground):
                            piece[py, px] = quarter_of(sheets.image(ground.textures[chosen % len(ground.textures)]), full_column, full_row)[py, px]
                top[y:y + 8, x:x + 8] = piece
    canvas = np.ones((height, width, 4), np.float32) * PAPER
    alpha = top[..., 3:4]
    canvas[..., :3] = top[..., :3] * alpha + canvas[..., :3] * (1 - alpha)
    image = Image.fromarray((canvas * 255).astype(np.uint8))
    return image.resize((width * scale, height * scale), Image.NEAREST)


def main():
    chunk_x, chunk_z, radius = int(sys.argv[1]), int(sys.argv[2]), int(sys.argv[3])
    out = sys.argv[4]
    scale = int(sys.argv[5]) if len(sys.argv) > 5 else 3
    world = sys.argv[6] if len(sys.argv) > 6 else 'New World (1)'
    folder = ROOT + '/run/neoforge-1.21.1/saves/' + world + '/data/wanderers_journal/minecraft/overworld'
    ids = read_palette(folder)
    sheets = Sheets()
    image = render(read_tiles(folder), ids, load_sets(sheets), sheets, chunk_x - radius, chunk_z - radius, chunk_x + radius, chunk_z + radius, scale)
    image.save(out)


if __name__ == '__main__':
    main()
