#!/usr/bin/env python3
"""Rebuilds the numbered figures of the Aseprite extension wiki page into docs/wiki/images/aseprite.

    python3 docs/tools/wiki_aseprite_figures.py

The previews are the extension's own output: aseprite runs wj_autotile_preview.lua in batch mode on shipped
sheets, and the figures place them next to their sheets. Needs `aseprite` on PATH.
"""
import os
import subprocess
import sys
import tempfile

import numpy as np
from PIL import Image

sys.dont_write_bytecode = True
sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
from wiki_tile_figures import CHUNK, GAP, MARGIN, ROOT, TEXTURES, Figure, beside, centre, chunk_box, texture  # noqa: E402

OUT = ROOT + '/docs/wiki/images/aseprite'
SCRIPT = ROOT + '/docs/tools/aseprite/wj_autotile_preview.lua'
SEAM_CONFLICT = (255, 0, 0)
EDGE_CONFLICT = (255, 160, 0)


def preview(sheet, folder, map_name, neighbour=None):
    """Runs the extension in batch mode; returns its picture as a 0-255 RGBA array."""
    out = os.path.join(folder, map_name + '.png')
    command = ['aseprite', '-b', TEXTURES + sheet, '--script-param', 'out=' + out, '--script-param', 'map=' + map_name]
    if neighbour:
        command += ['--script-param', 'neighbour=' + TEXTURES + neighbour]
    subprocess.run(command + ['--script', SCRIPT], check=True, capture_output=True)
    return np.asarray(Image.open(out).convert('RGBA')).astype(np.int32)


def save(figure, name):
    figure.image.save(OUT + '/' + name, optimize=True)


def arrow_between(figure, left, right, y):
    figure.arrow((left + 10, y), (right - 10, y))


def shapes(folder):
    """The snow sheet and the Shapes test map drawn from it."""
    sheet, picture = texture('tiles/overworld/snow/snow.png'), preview('tiles/overworld/snow/snow.png', folder, 'Shapes')
    sheet_scale, map_scale = 9, 2
    height = picture.shape[0] * map_scale
    figure = Figure(MARGIN * 2 + 32 * sheet_scale + GAP * 2 + picture.shape[1] * map_scale, MARGIN * 2 + max(48 * sheet_scale, height))
    at = figure.paste(sheet, MARGIN, MARGIN, sheet_scale)
    figure.grid(at, 32, 48, 8)
    figure.badge(*centre(at, 0, 16, 32, 48), 1)
    left = MARGIN + 32 * sheet_scale + GAP * 2
    arrow_between(figure, left - GAP * 2, left, MARGIN + height // 2)
    at = figure.paste(picture, left, MARGIN, map_scale)
    figure.box(at, *chunk_box(1, 1), 2, 3)
    figure.badge(*beside(at, *chunk_box(1, 1), 'right', 30), 2)
    figure.box(at, *chunk_box(21, 2, 3, 3), 3, 3)
    figure.badge(*beside(at, *chunk_box(21, 2, 3, 3), 'below', 26), 3)
    figure.box(at, *chunk_box(11, 5, 5, 5), 4, 3)
    figure.badge(*beside(at, *chunk_box(11, 5, 5, 5), 'above', 22), 4)
    figure.box(at, *chunk_box(17, 0), 5, 3)
    figure.badge(*centre(at, *chunk_box(17, 0)), 5)
    save(figure, 'shapes.png')


def neighbour(folder):
    """The Neighbour test map: grass as the active sheet, water picked as the neighbour."""
    picture = preview('tiles/overworld/plains/grass.png', folder, 'Neighbour', 'tiles/overworld/water/water.png')
    scale = 2
    figure = Figure(MARGIN * 2 + picture.shape[1] * scale, MARGIN * 2 + picture.shape[0] * scale)
    at = figure.paste(picture, MARGIN, MARGIN, scale)
    figure.box(at, *chunk_box(1, 1, 8, 3), 1, 3)
    figure.badge(*centre(at, *chunk_box(1, 1, 4, 3)), 1)
    figure.box(at, *chunk_box(9, 1, 8, 1), 2, 3)
    figure.badge(*beside(at, *chunk_box(9, 1, 8, 1), 'right', 26), 2)
    figure.box(at, *chunk_box(1, 7, 8, 3), 3, 3)
    figure.badge(*beside(at, *chunk_box(1, 7, 8, 3), 'right', 26), 3)
    save(figure, 'neighbour.png')


def column_run(marks, column, colour):
    """Rows of the longest marked stretch in one column of the lower 32x32, as an exclusive range."""
    marked = np.all(marks[16:, column, :3] == colour, axis=-1) & (marks[16:, column, 3] == 255)
    best, start = (0, 0), None
    for row, hit in enumerate(list(marked) + [False]):
        if hit and start is None:
            start = row
        elif not hit and start is not None:
            best = max(best, (start, row), key=lambda run: run[1] - run[0])
            start = None
    return best[0] + 16, best[1] + 16


def seams(folder):
    """The End island sheet, and the Seams view marking where its variant end_island2 differs."""
    path = 'tiles/end/island/end_island.png'
    sheet, marks = texture(path), preview(path, folder, 'Seams')
    scale = 10
    figure = Figure(MARGIN * 2 + 32 * scale * 2 + GAP * 4, MARGIN * 2 + 48 * scale)
    at = figure.paste(sheet, MARGIN, MARGIN, scale)
    figure.grid(at, 32, 48, 8)
    left = MARGIN + 32 * scale + GAP * 3
    arrow_between(figure, left - GAP * 3, left, MARGIN + 16 * scale)
    at = figure.paste(marks, left, MARGIN, scale)
    figure.grid(at, 32, 48, 8)
    for number, colour, column, where in ((1, SEAM_CONFLICT, 31, 'right'), (2, EDGE_CONFLICT, 0, 'left')):
        top, bottom = column_run(marks, column, colour)
        figure.box(at, column, top, column + 1, bottom, number, 3)
        figure.badge(*beside(at, column, top, column + 1, bottom, where, 26), number)
    save(figure, 'seams.png')


def main():
    os.makedirs(OUT, exist_ok=True)
    with tempfile.TemporaryDirectory() as folder:
        shapes(folder)
        neighbour(folder)
        seams(folder)


if __name__ == '__main__':
    main()
