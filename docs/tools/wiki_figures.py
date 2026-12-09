"""Renders the annotated wiki figures into docs/wiki/images from the screenshots in docs/page/images.

Every figure is a crop of shot_<name>.png, and of shot_<name>_ru.png with the same box for the Russian pages,
with numbered badges and outlined regions; the page text explains each number.
Screenshots are taken at GUI scale 3, so `grid` 3 first averages each GUI pixel back to one pixel; every
resize is by a whole factor and upscaling is nearest neighbour. Badge digits use the mod's quill_pixel font.
Run: python3 docs/tools/wiki_figures.py [figure name ...]
"""
import json
import math
import sys
from dataclasses import dataclass, field
from pathlib import Path

from PIL import Image, ImageDraw

DOCS = Path(__file__).resolve().parent.parent
SHOTS = DOCS / 'page' / 'images'
OUT = DOCS / 'wiki' / 'images'
ASSETS = DOCS.parent / 'common/src/main/resources/assets/wanderers_journal'

ACCENT = (0xD8, 0x1B, 0x60, 255)
HALO = (255, 255, 255, 255)
PAPER = (0xF4, 0xE9, 0xD0, 255)
INK = (0x5B, 0x3A, 0x2C, 255)
INK_FADED = (0xB0, 0x98, 0x80, 255)
TEXT_SCALE = 2


class PixelFont:
    """Bitmap glyphs of a Minecraft font provider; advance is the glyph width plus one, as in the game."""

    def __init__(self, name):
        self.glyphs = {}
        self.space = 3
        for provider in json.loads((ASSETS / 'font' / f'{name}.json').read_text(encoding='utf-8'))['providers']:
            if provider['type'] == 'space':
                self.space = provider['advances'][' ']
            if provider['type'] != 'bitmap':
                continue
            sheet = Image.open(ASSETS / 'textures' / provider['file'].split(':', 1)[1]).convert('RGBA')
            rows = provider['chars']
            cell_w = sheet.width // len(rows[0])
            cell_h = sheet.height // len(rows)
            for row, chars in enumerate(rows):
                for column, char in enumerate(chars):
                    if char == '\0':
                        continue
                    glyph = sheet.crop((column * cell_w, row * cell_h, (column + 1) * cell_w, (row + 1) * cell_h)).getchannel('A')
                    box = glyph.getbbox()
                    self.glyphs[char] = (glyph, box[2] if box else 0)

    def width(self, text):
        return sum(self.space if char == ' ' else self.glyphs[char][1] + 1 for char in text) - 1

    def draw(self, image, x, y, text, colour, scale):
        """Draws text with its cell top at y; returns nothing, the caller measures with width()."""
        for char in text:
            if char == ' ':
                x += self.space * scale
                continue
            glyph, width = self.glyphs[char]
            mask = glyph.resize((glyph.width * scale, glyph.height * scale), Image.NEAREST)
            image.paste(Image.new('RGBA', mask.size, colour), (x, y), mask)
            x += (width + 1) * scale


FONT = PixelFont('quill_pixel')
# Rows of the digit glyphs inside their 12-row cell.
DIGIT_TOP = 3
DIGIT_HEIGHT = 7


@dataclass
class Mark:
    number: int
    badge: tuple
    """Badge centre in source pixels; may lie outside the crop, in the padding."""
    rect: tuple = None
    """Outlined region in source pixels, or None for a badge alone."""


@dataclass
class Figure:
    name: str
    shot: str
    box: tuple
    marks: list = field(default_factory=list)
    scale: int = 1
    grid: int = 1
    phase: tuple = (1, 1)
    """Screen pixel where a GUI pixel starts, per axis, when grid > 1."""
    pad: tuple = (0, 0, 0, 0)
    """Transparent margin left, top, right, bottom in output pixels."""
    localized: bool = True
    """False when the screenshot shows no text, so one image serves both languages."""


def source(shot, lang):
    return Image.open(SHOTS / f'shot_{shot}{"_ru" if lang == "ru" else ""}.png').convert('RGBA')


def snapped(figure):
    """The crop box moved out to whole GUI pixels."""
    if figure.grid == 1:
        return figure.box
    g = figure.grid
    x0, y0, x1, y1 = figure.box
    x0 -= (x0 - figure.phase[0]) % g
    y0 -= (y0 - figure.phase[1]) % g
    return x0, y0, x0 + (x1 - x0) // g * g, y0 + (y1 - y0) // g * g


def render_crop(figure, lang):
    image = source(figure.shot, lang).crop(snapped(figure))
    if figure.grid > 1:
        image = image.resize((image.width // figure.grid, image.height // figure.grid), Image.BOX)
    image = image.resize((image.width * figure.scale, image.height * figure.scale), Image.NEAREST)
    left, top, right, bottom = figure.pad
    canvas = Image.new('RGBA', (image.width + left + right, image.height + top + bottom), (0, 0, 0, 0))
    canvas.paste(image, (left, top))
    return canvas


def project(figure, x, y):
    factor = figure.scale / figure.grid
    box = snapped(figure)
    return round((x - box[0]) * factor) + figure.pad[0], round((y - box[1]) * factor) + figure.pad[1]


def outline(draw, rect):
    x0, y0, x1, y1 = rect
    draw.rectangle((x0 - 2, y0 - 2, x1 + 2, y1 + 2), outline=ACCENT, width=2)


def badge(image, centre, number):
    """Flat accent square with the number in white."""
    draw = ImageDraw.Draw(image)
    text = str(number)
    text_w = FONT.width(text) * TEXT_SCALE
    half_h = 12
    half_w = max(half_h, text_w // 2 + 6)
    cx, cy = centre
    draw.rectangle((cx - half_w, cy - half_h, cx + half_w, cy + half_h), fill=ACCENT)
    top = cy - (DIGIT_TOP + DIGIT_HEIGHT // 2) * TEXT_SCALE - 1
    FONT.draw(image, cx - text_w // 2, top, text, HALO, TEXT_SCALE)


def render_figure(figure, lang):
    image = render_crop(figure, lang)
    draw = ImageDraw.Draw(image)
    for mark in figure.marks:
        if mark.rect:
            x0, y0 = project(figure, *mark.rect[:2])
            x1, y1 = project(figure, *mark.rect[2:])
            outline(draw, (x0, y0, x1 - 1, y1 - 1))
    for mark in figure.marks:
        badge(image, project(figure, *mark.badge), mark.number)
    return image


def M(number, badge_at, rect=None):
    return Mark(number, badge_at, rect)


FIGURES = [
    Figure('journal/overview', 'map', (1, 1, 1258, 829), grid=3, scale=2, marks=[
        M(1, (95, 100), (18, 40, 88, 100)),
        M(2, (150, 95), (100, 40, 145, 88)),
        M(3, (1005, 108), (982, 38, 1032, 88)),
        M(4, (1062, 108), (1037, 38, 1087, 88)),
        M(5, (1118, 110), (1093, 38, 1147, 88)),
        M(6, (1146, 250), (1162, 82, 1234, 268)),
        M(7, (985, 640), (1000, 625, 1225, 820)),
    ]),
    Figure('map/search', 'map_2', (1, 1, 1258, 829), grid=3, scale=2, marks=[
        M(1, (505, 66), (100, 40, 470, 92)),
        M(2, (845, 395), (868, 355, 1112, 632)),
    ]),
    Figure('map/minimap', 'minimap', (455, 5, 815, 390), scale=2, marks=[
        M(1, (668, 140), (618, 146, 656, 178)),
        M(2, (492, 238), (472, 190, 512, 222)),
        M(3, (602, 140), (474, 140, 594, 174)),
        M(4, (552, 352), (569, 325, 698, 382)),
    ]),
    Figure('markers/editor', 'markers', (600, 248, 1020, 552), grid=3, scale=6, marks=[
        M(1, (612, 268), (616, 262, 1004, 312)),
        M(2, (612, 332), (620, 320, 1004, 380)),
        M(3, (624, 392), (626, 392, 662, 430)),
        M(4, (676, 384), (672, 388, 952, 432)),
        M(5, (1000, 384), (960, 388, 1002, 432)),
        M(6, (612, 448), (616, 444, 812, 478)),
        M(7, (620, 490), None),
        M(8, (676, 490), None),
        M(9, (722, 490), None),
        M(10, (866, 490), None),
        M(11, (914, 490), None),
        M(12, (962, 490), None),
    ]),
    Figure('markers/section', 'markers_3', (100, 30, 1020, 725), marks=[
        M(1, (112, 46), (114, 42, 506, 92)),
        M(2, (533, 100), (514, 43, 553, 83)),
        M(3, (582, 100), (562, 43, 601, 83)),
        M(4, (112, 342), (114, 340, 601, 412)),
        M(5, (603, 360), (563, 356, 587, 392)),
        M(6, (629, 214), (645, 218, 1016, 398)),
        M(7, (643, 516), (656, 512, 842, 544)),
        M(8, (812, 630), (826, 578, 862, 614)),
        M(9, (890, 640), (870, 574, 912, 614)),
        M(10, (968, 630), (918, 574, 960, 614)),
    ]),
    Figure('drawing/pen_panel', 'drawing', (97, 628, 730, 745), grid=3, scale=4, pad=(40, 40, 40, 40), marks=[
        M(1, (88, 651), (112, 642, 589, 661)),
        M(2, (88, 673), (112, 664, 589, 683)),
        M(3, (180, 756), (112, 692, 253, 729)),
        M(4, (277, 756), None),
        M(5, (319, 756), None),
        M(6, (360, 756), None),
        M(7, (406, 756), None),
        M(8, (447, 756), None),
        M(9, (487, 756), None),
        M(10, (648, 610), (604, 642, 693, 731)),
        M(11, (736, 686), (697, 642, 718, 731)),
    ]),
    Figure('scraps/selection', 'scraps_2', (470, 15, 1045, 500), marks=[
        M(1, (966, 46), (980, 20, 1033, 76)),
        M(2, (506, 336), (519, 341, 600, 426)),
        M(3, (694, 458), (516, 429, 680, 487)),
    ]),
    Figure('bestiary/page', 'bestiary', (88, 28, 1165, 739), grid=3, scale=2, marks=[
        M(1, (212, 56), (226, 43, 490, 313)),
        M(2, (272, 350)),
        M(3, (194, 388), (211, 373, 490, 403)),
        M(4, (598, 452)),
        M(5, (598, 548), (106, 506, 572, 592)),
        M(6, (354, 626), (106, 602, 334, 648)),
        M(7, (734, 64), (748, 50, 1025, 313)),
    ]),
    Figure('bestiary/habitat', 'bestiary_2', (1, 1, 1258, 829), grid=3, scale=2, marks=[
        M(1, (585, 64), (106, 36, 570, 94)),
        M(2, (330, 230)),
    ]),
    Figure('rumours/circle', 'rumours', (660, 480, 990, 680), scale=2, marks=[
        M(1, (737, 622)),
        M(2, (812, 612)),
        M(3, (905, 592)),
    ]),
    Figure('album/page', 'photos', (95, 30, 615, 725), marks=[
        M(1, (222, 52), (232, 42, 492, 322)),
        M(2, (100, 334), (108, 324, 548, 502)),
        M(3, (548, 664), (561, 643, 602, 687)),
    ]),
    Figure('multiplayer/teammate', 'together', (380, 190, 700, 430), scale=2, marks=[
        M(1, (440, 212), (446, 220, 518, 285)),
        M(2, (660, 386), (603, 386, 642, 418)),
    ]),
    Figure('config/screen', 'settings_2', (0, 1, 1400, 1015), grid=2, phase=(0, 1), marks=[
        M(1, (466, 42), (50, 12, 436, 72)),
        M(2, (1240, 206), (48, 178, 1348, 238)),
        M(3, (1280, 287), (50, 260, 1326, 314)),
        M(4, (468, 348), (48, 326, 440, 370)),
        M(5, (900, 348), (936, 326, 1112, 370)),
        M(6, (1140, 540), (1176, 518, 1264, 560)),
        M(7, (900, 738), (936, 710, 1264, 764)),
        M(8, (1240, 348), (1276, 324, 1320, 368)),
    ]),
    Figure('look/marker_types', 'markers', (618, 324, 1006, 382), grid=3, scale=6, pad=(0, 40, 0, 0), localized=False, marks=[
        M(1, (675, 316)),
        M(2, (728, 316)),
        M(3, (783, 316)),
        M(4, (834, 316)),
        M(5, (889, 316)),
        M(6, (945, 316)),
    ]),
    Figure('look/line_styles', 'drawing_2', (0, 2, 960, 590), grid=3, phase=(0, 2), scale=2, localized=False, marks=[
        M(1, (535, 225)),
        M(2, (215, 225)),
        M(3, (575, 520)),
        M(4, (905, 330)),
    ]),
]


def dashed_circle(draw, centre, radius, colour, dash, gap, width=1):
    """Dashes measured along the circumference in pixels, starting at the top."""
    cx, cy = centre
    circumference = 2 * math.pi * radius
    steps = max(1, int(circumference * 2))
    for step in range(steps):
        along = step / 2
        if along % (dash + gap) >= dash:
            continue
        angle = along / radius - math.pi / 2
        x = round(cx + math.cos(angle) * radius)
        y = round(cy + math.sin(angle) * radius)
        draw.rectangle((x, y, x + width - 1, y + width - 1), fill=colour)


def render_rumour_ring():
    """Where a rumour circle lands: searched band around the player, the true place, and the circle around it.

    Drawn at 1x on parchment and scaled 2x like the screenshots; numbers match the list on Rumours-Data.
    """
    size = (330, 200)
    image = Image.new('RGBA', size, PAPER)
    draw = ImageDraw.Draw(image)
    draw.rectangle((0, 0, size[0] - 1, size[1] - 1), outline=INK)
    player = (110, 100)
    min_r, max_r = 34, 88
    for y in range(size[1]):
        for x in range(size[0]):
            d = math.hypot(x - player[0], y - player[1])
            if min_r < d < max_r and (x + y) % 4 == 0:
                image.putpixel((x, y), INK_FADED)
    dashed_circle(draw, player, min_r, INK, 3, 3)
    dashed_circle(draw, player, max_r, INK, 3, 3)
    px, py = player
    draw.polygon([(px, py - 4), (px + 3, py + 3), (px, py + 1), (px - 3, py + 3)], fill=INK)
    place = (176, 70)
    radius = 40
    angle = math.radians(25)
    offset = 0.6 * 0.7 * radius
    centre = (round(place[0] + math.cos(angle) * offset), round(place[1] + math.sin(angle) * offset))
    dashed_circle(draw, place, round(0.7 * radius), INK_FADED, 1, 2)
    dashed_circle(draw, centre, radius, ACCENT, 4, 3, width=2)
    qx, qy = place
    draw.line((qx - 3, qy - 3, qx + 3, qy + 3), fill=INK, width=2)
    draw.line((qx - 3, qy + 3, qx + 3, qy - 3), fill=INK, width=2)
    draw.rectangle((centre[0] - 1, centre[1] - 1, centre[0] + 1, centre[1] + 1), fill=ACCENT)
    image = image.resize((size[0] * 2, size[1] * 2), Image.NEAREST)
    for number, (x, y) in enumerate([(px - 12, py + 14), (px - min_r + 6, py - 22), (px - max_r + 18, py - 60), (qx - 4, qy - 16), (centre[0] + 30, centre[1] + 34)], start=1):
        badge(image, (x * 2, y * 2), number)
    return image


def save(image, name):
    path = OUT / f'{name}.png'
    path.parent.mkdir(parents=True, exist_ok=True)
    image.save(path, optimize=True)
    print(path.relative_to(DOCS.parent), image.size)


def main(selected):
    for figure in FIGURES:
        if selected and figure.name not in selected:
            continue
        for lang in ('en', 'ru') if figure.localized else ('en',):
            save(render_figure(figure, lang), figure.name + ('_ru' if lang == 'ru' else ''))
    if not selected or 'rumours/search' in selected:
        save(render_rumour_ring(), 'rumours/search')


if __name__ == '__main__':
    main(set(sys.argv[1:]))
