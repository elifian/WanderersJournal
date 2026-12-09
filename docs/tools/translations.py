"""Translation workbooks, coverage report and coverage chart for Wanderer's Journal.

Usage, from the project root:
  python3 docs/tools/translations.py status [--markdown]
  python3 docs/tools/translations.py template <locale>
  python3 docs/tools/translations.py apply <locale>
  python3 docs/tools/translations.py chart

en_us is the source of truth. A lang key counts as translated when the locale has it with a non-empty value that differs
from English; values with no letters outside placeholders (`%s × %s`, `°`) and the keys in SAME_AS_ENGLISH count even when
they match English.

Map notes are not keyed: the game picks the locale's own notes file whole and uses en_us only when the locale has none.
Each section (top-level notes, a dimension, a biome group by its match list, a near context) is covered by as many of its
distinct lines as differ from the English lines of that section, up to the English line count.

Glyph coverage: interface text is drawn with the pixel or script typeface, map notes with the quill font. Each font has
bitmap sheets for some scripts and refers to minecraft:default for the rest, so a character outside its sheets falls back
to the vanilla glyph. A locale without text is measured by its native name.

Workbooks live in docs/translations: <locale>.json holds every en_us lang key in en order, <locale>.notes.json mirrors
the en notes file with every line as an [english, translation] pair.
"""
import json
import re
import shutil
import subprocess
import sys
import unicodedata
from pathlib import Path

from PIL import Image, ImageDraw, ImageFont

ROOT = Path(__file__).resolve().parents[2]
ASSETS = ROOT / 'common/src/main/resources/assets/wanderers_journal'
LANG = ASSETS / 'lang'
NOTES = ASSETS / 'wanderers_journal/notes'
WORKBOOKS = ROOT / 'docs/translations'
ART = ROOT / 'docs/page/art'
CHART_OUTPUTS = (ROOT / 'docs/page/images', ROOT / 'docs/wiki/images')
SOURCE = 'en_us'
FONTS = ASSETS / 'font'
# Font -> whether it draws interface (lang) text; the quill font draws the map notes.
FONT_DRAWS_LANG = {'quill_pixel': True, 'quill_script': True, 'quill': False}

# Values that are the same word in most languages.
SAME_AS_ENGLISH = {
    'stroke.wanderers_journal.toolbar.hex_hint',
    'journal.wanderers_journal.coordinates',
}
# Locales shown on the chart even without any file.
WANTED = ('zh_cn', 'zh_tw', 'ja_jp', 'ko_kr')
NATIVE_NAMES = {
    'cs_cz': 'Čeština', 'de_de': 'Deutsch', 'en_us': 'English', 'es_es': 'Español', 'fr_fr': 'Français',
    'it_it': 'Italiano', 'ja_jp': '日本語', 'ko_kr': '한국어', 'nl_nl': 'Nederlands', 'pl_pl': 'Polski',
    'pt_br': 'Português (BR)', 'ru_ru': 'Русский', 'tr_tr': 'Türkçe', 'uk_ua': 'Українська',
    'zh_cn': '简体中文', 'zh_tw': '繁體中文',
}
# fontconfig language for locales whose names Marck Script cannot draw.
CJK_LANGUAGES = {'zh_cn': 'zh-cn', 'zh_tw': 'zh-tw', 'ja_jp': 'ja', 'ko_kr': 'ko'}
PLACEHOLDER = re.compile(r'%(?:(\d+)\$)?[-#+ 0,(]*\d*(?:\.\d+)?([a-zA-Z%])')


class Problem(Exception):
    pass


def load_json(path):
    try:
        return json.loads(path.read_text(encoding='utf-8'))
    except json.JSONDecodeError as error:
        raise Problem(f'{path.relative_to(ROOT)}: invalid JSON: {error}')


def save_json(path, value):
    path.parent.mkdir(parents=True, exist_ok=True)
    path.write_text(json.dumps(value, ensure_ascii=False, indent=2) + '\n', encoding='utf-8')


def save_notes_workbook(path, value):
    """Like save_json, with each [english, translation] pair kept on one line."""
    string = r'"(?:[^"\\]|\\.)*"'
    text = re.sub(rf'\[\n\s+({string}),\n\s+({string})\n\s+\]', r'[\1, \2]', json.dumps(value, ensure_ascii=False, indent=2))
    path.write_text(text + '\n', encoding='utf-8')


def placeholders(text):
    """Sorted (argument index, conversion) pairs; `%s` takes the next index, `%2$s` names one, `%%` and `%n` take none."""
    tokens = []
    implicit = 0
    for match in PLACEHOLDER.finditer(text):
        index, conversion = match.groups()
        if conversion in '%n':
            continue
        if index is None:
            implicit += 1
            index = implicit
        tokens.append((int(index), conversion.lower()))
    return sorted(tokens)


def format_only(text):
    return not re.search(r'[^\W\d_]', PLACEHOLDER.sub('', text))


def lang_translated(key, english, value):
    if not value:
        return english == ''
    return value != english or key in SAME_AS_ENGLISH or format_only(english)


def lang_problems(english, lang, where):
    problems = [f'{where}: stale key {key} (not in {SOURCE})' for key in lang if key not in english]
    for key, value in lang.items():
        if key not in english:
            continue
        if not isinstance(value, str):
            problems.append(f'{where}: {key} is not a string')
        elif value and placeholders(value) != placeholders(english[key]):
            problems.append(f'{where}: {key} placeholders {value!r} do not match English {english[key]!r}')
    return problems


def note_sections(book):
    """Section id -> lines, in file order."""
    sections = {('notes',): book.get('notes', [])}
    for dimension, lines in book.get('dimensions', {}).items():
        sections[('dimensions', dimension)] = lines
    for biome in book.get('biomes', []):
        sections.setdefault(('biomes', tuple(biome['match'])), []).extend(biome['notes'])
    for context, lines in book.get('near', {}).items():
        sections[('near', context)] = lines
    return sections


def notes_coverage(english_sections, book):
    sections = note_sections(book) if book else {}
    covered = 0
    for section, english_lines in english_sections.items():
        english_set = set(english_lines)
        own = {line for line in sections.get(section, []) if line and line not in english_set}
        covered += min(len(own), len(english_set))
    return covered


def locales():
    found = {path.stem for path in LANG.glob('*.json')} | {path.stem for path in NOTES.glob('*.json')}
    return sorted(found | set(WANTED))


def font_chars():
    """Font name -> characters its own sheets and space provider draw."""
    chars = {}
    for name in FONT_DRAWS_LANG:
        own = set()
        for provider in load_json(FONTS / f'{name}.json')['providers']:
            own.update(''.join(provider.get('chars', [])), provider.get('advances', {}))
        own.discard('\0')
        chars[name] = own
    return chars


def note_strings(value):
    if isinstance(value, str):
        yield value
    elif isinstance(value, list):
        for item in value:
            yield from note_strings(item)
    elif isinstance(value, dict):
        for key, item in value.items():
            if key != 'match':
                yield from note_strings(item)


def drawn_chars(strings):
    return {char for text in strings for char in text if not unicodedata.category(char).startswith('C')}


def glyph_coverage(locale, lang, book, fonts):
    """Font name -> (characters used, characters falling back), and whether the text was only the native name."""
    lang_chars = drawn_chars(lang.values())
    notes_chars = drawn_chars(note_strings(book)) if book else set()
    sampled = not lang_chars and not notes_chars
    if sampled:
        lang_chars = notes_chars = drawn_chars([NATIVE_NAMES.get(locale, '')])
    used = {name: lang_chars if draws_lang else notes_chars for name, draws_lang in FONT_DRAWS_LANG.items()}
    return {name: (chars, chars - fonts[name]) for name, chars in used.items() if chars}, sampled


def script_of(chars):
    """First word of the Unicode names, like CJK, HANGUL or GREEK."""
    return ', '.join(sorted({unicodedata.name(char, 'UNKNOWN').split()[0] for char in chars}))


def coverage():
    english = load_json(LANG / f'{SOURCE}.json')
    english_sections = note_sections(load_json(NOTES / f'{SOURCE}.json'))
    notes_total = sum(len(set(lines)) for lines in english_sections.values())
    fonts = font_chars()
    rows = []
    problems = []
    for locale in locales():
        lang_path = LANG / f'{locale}.json'
        notes_path = NOTES / f'{locale}.json'
        lang = {}
        book = None
        try:
            if lang_path.exists():
                lang = load_json(lang_path)
                problems += lang_problems(english, lang, lang_path.relative_to(ROOT))
            if notes_path.exists():
                book = load_json(notes_path)
        except Problem as problem:
            problems.append(str(problem))
        if locale == SOURCE:
            lang_done, notes_done = len(english), notes_total
        else:
            lang_done = sum(lang_translated(key, value, lang.get(key)) for key, value in english.items()) if lang else 0
            notes_done = notes_coverage(english_sections, book)
        glyphs, sampled = glyph_coverage(locale, lang, book, fonts)
        used = sum(len(chars) for chars, _ in glyphs.values())
        missing = sum(len(fallback) for _, fallback in glyphs.values())
        rows.append({
            'locale': locale,
            'lang': lang_done / len(english),
            'notes': notes_done / notes_total,
            'total': (lang_done + notes_done) / (len(english) + notes_total),
            'letters': (used - missing) / used if used else 1,
            'counts': (lang_done, len(english), notes_done, notes_total),
            'glyphs': glyphs,
            'sampled': sampled,
        })
    rows.sort(key=lambda row: (-row['total'], row['locale']))
    return rows, problems


def percent(value):
    return f'{value * 100:.0f}%'


def status(markdown):
    rows, problems = coverage()
    if markdown:
        print('| Language | Locale | Interface | Map notes | Total | Font |')
        print('|---|---|---|---|---|---|')
        for row in rows:
            print(f"| {NATIVE_NAMES.get(row['locale'], row['locale'])} | `{row['locale']}` | {percent(row['lang'])} | {percent(row['notes'])} | {percent(row['total'])} | {percent(row['letters'])} |")
        return
    print(f"{'locale':<8} {'interface':>16} {'map notes':>14} {'total':>6} {'letters':>8}")
    for row in rows:
        lang_done, lang_total, notes_done, notes_total = row['counts']
        print(f"{row['locale']:<8} {percent(row['lang']):>5} {lang_done:>4}/{lang_total:<4} {percent(row['notes']):>5} {notes_done:>3}/{notes_total:<3} {percent(row['total']):>6} {percent(row['letters']):>8}")
    print('\nCharacters drawn with the vanilla font instead of the mod font:')
    for row in rows:
        if row['sampled']:
            fallback = set().union(*(chars for _, chars in row['glyphs'].values()))
            if fallback:
                print(f"  {row['locale']}: no text yet; {script_of(fallback)} script, falls back to the vanilla font entirely")
            continue
        for font, (chars, fallback) in row['glyphs'].items():
            if fallback:
                print(f"  {row['locale']} {font}: {len(chars) - len(fallback)}/{len(chars)} own, falls back: {''.join(sorted(fallback))}")
    if problems:
        print('\nProblems:')
        for problem in problems:
            print('  ' + problem)


def template(locale):
    english = load_json(LANG / f'{SOURCE}.json')
    lang_path = LANG / f'{locale}.json'
    workbook_path = WORKBOOKS / f'{locale}.json'
    current = load_json(lang_path) if lang_path.exists() else {}
    previous = load_json(workbook_path) if workbook_path.exists() else {}
    workbook = {key: previous.get(key) or current.get(key) or '' for key in english}
    dropped = [key for key in previous if key not in english and previous[key]]
    save_json(workbook_path, workbook)
    filled = sum(1 for value in workbook.values() if value)
    print(f'{workbook_path.relative_to(ROOT)}: {filled}/{len(workbook)} keys filled')
    for key in dropped:
        print(f'  dropped stale key {key}: {previous[key]!r}')

    english_book = load_json(NOTES / f'{SOURCE}.json')
    notes_path = NOTES / f'{locale}.json'
    notes_workbook_path = WORKBOOKS / f'{locale}.notes.json'
    current_sections = note_sections(load_json(notes_path)) if notes_path.exists() else {}
    previous_sections = note_sections(load_json(notes_workbook_path)) if notes_workbook_path.exists() else {}

    def pairs(section, english_lines):
        if section in previous_sections:
            known = previous_sections[section]
            translated = {english_line: line for english_line, line in known if english_line}
            extra = [['', line] for english_line, line in known if not english_line and line]
            return [[line, translated.get(line, '')] for line in english_lines] + extra
        own = current_sections.get(section, [])
        result = [[line, own[index] if index < len(own) else ''] for index, line in enumerate(english_lines)]
        return result + [['', line] for line in own[len(english_lines):]]

    notes_workbook = {}
    for key, value in english_book.items():
        if key == 'notes':
            notes_workbook[key] = pairs(('notes',), value)
        elif key == 'biomes':
            notes_workbook[key] = [{'match': biome['match'], 'notes': pairs(('biomes', tuple(biome['match'])), biome['notes'])} for biome in value]
        else:
            notes_workbook[key] = {name: pairs((key, name), lines) for name, lines in value.items()}
    save_notes_workbook(notes_workbook_path, notes_workbook)
    lines = [pair for section in note_sections(notes_workbook).values() for pair in section]
    print(f'{notes_workbook_path.relative_to(ROOT)}: {sum(1 for _, line in lines if line)}/{sum(1 for english_line, _ in lines if english_line)} lines filled')


def check_pairs(where, pairs):
    if not isinstance(pairs, list):
        raise Problem(f'{where}: expected a list of [english, translation] pairs')
    for pair in pairs:
        if not (isinstance(pair, list) and len(pair) == 2 and all(isinstance(part, str) for part in pair)):
            raise Problem(f'{where}: {pair!r} is not an [english, translation] pair of strings')


def apply(locale):
    if locale == SOURCE:
        raise Problem(f'{SOURCE} is the source, edit it directly')
    english = load_json(LANG / f'{SOURCE}.json')
    workbook_path = WORKBOOKS / f'{locale}.json'
    notes_workbook_path = WORKBOOKS / f'{locale}.notes.json'
    if not workbook_path.exists():
        raise Problem(f'{workbook_path.relative_to(ROOT)} does not exist, run: template {locale}')
    workbook = load_json(workbook_path)
    problems = lang_problems(english, workbook, workbook_path.relative_to(ROOT))
    notes_workbook = load_json(notes_workbook_path) if notes_workbook_path.exists() else None
    if notes_workbook is not None:
        english_sections = note_sections(load_json(NOTES / f'{SOURCE}.json'))
        try:
            for section, pairs in note_sections(notes_workbook).items():
                where = f"{notes_workbook_path.relative_to(ROOT)} {'/'.join(map(str, section))}"
                if section not in english_sections:
                    problems.append(f'{where}: section not in {SOURCE} notes')
                check_pairs(where, pairs)
        except (Problem, KeyError, TypeError, AttributeError) as error:
            problems.append(str(error) if isinstance(error, Problem) else f'{notes_workbook_path.relative_to(ROOT)}: broken structure ({error!r})')
    if problems:
        raise Problem('\n'.join(['Nothing written:'] + problems))

    lang = {key: workbook[key] for key in english if workbook.get(key)}
    if lang:
        save_json(LANG / f'{locale}.json', lang)
        print(f'{(LANG / f"{locale}.json").relative_to(ROOT)}: {len(lang)} keys')
    if notes_workbook is None:
        return

    def lines(pairs):
        return [line for _, line in pairs if line]

    book = {}
    for key, value in notes_workbook.items():
        if key == 'notes':
            if lines(value):
                book[key] = lines(value)
        elif key == 'biomes':
            biomes = [{'match': biome['match'], 'notes': lines(biome['notes'])} for biome in value if lines(biome['notes'])]
            if biomes:
                book[key] = biomes
        else:
            entries = {name: lines(pairs) for name, pairs in value.items() if lines(pairs)}
            if entries:
                book[key] = entries
    if book:
        save_json(NOTES / f'{locale}.json', book)
        print(f'{(NOTES / f"{locale}.json").relative_to(ROOT)}: {sum(len(section) for section in note_sections(book).values())} lines')


# Chart. Layout is in 1x pixels; the paper plate is doubled to 1x like page_banners.py typesets it, text is drawn at 1x
# and snapped to the ink colour, and the whole picture is doubled with nearest neighbour.
INK = (0x5b, 0x3a, 0x2c)
EDGE = (0x91, 0x54, 0x3e)
TRACK = (0xe2, 0xcd, 0xad)
NOTES_FILL = (0xb0, 0x7a, 0x5c)
TOP = 66
ROW = 32
BOTTOM = 40
NAME_X = 34
BAR_X = 176
BAR_WIDTH = 320
PERCENT_X = 566
SCRIPT_FONT = Path.home() / '.local/share/fonts/MarckScript-Regular.ttf'
LABELS = {
    'en': ('Translations', 'interface', 'map notes', 'font'),
    'ru': ('Переводы', 'интерфейс', 'заметки на карте', 'шрифт'),
}


def paper(height):
    """title_paper.png at 2x, its middle band repeated to the requested height; the side edges repeat one row so they stay straight."""
    plate = Image.open(ART / 'title_paper.png').convert('RGBA')
    plate = plate.resize((plate.width * 2, plate.height * 2), Image.NEAREST)
    top, bottom, edge = 40, 60, 16
    band = plate.crop((0, top, plate.width, plate.height - bottom))
    sheet = Image.new('RGBA', (plate.width, height))
    sheet.paste(plate.crop((0, 0, plate.width, top)), (0, 0))
    flip = False
    for y in range(top, height - bottom, band.height):
        sheet.paste(band.transpose(Image.FLIP_TOP_BOTTOM) if flip else band, (0, y))
        flip = not flip
    left = plate.crop((0, top, edge, top + 2))
    right = plate.crop((plate.width - edge, top, plate.width, top + 2))
    for y in range(top, height - bottom, 2):
        sheet.paste(left, (0, y))
        sheet.paste(right, (plate.width - edge, y))
    cap = plate.crop((0, plate.height - bottom, plate.width, plate.height))
    sheet.paste(cap, (0, height - bottom))
    # The plate widens by 2 px per side towards its bottom; pull the bottom corners in so they meet the straight sides.
    inset = 4
    sheet.paste((0, 0, 0, 0), (0, height - bottom, inset, height))
    sheet.paste((0, 0, 0, 0), (plate.width - inset, height - bottom, plate.width, height))
    sheet.paste(cap.crop((0, 0, edge, bottom)), (inset, height - bottom))
    sheet.paste(cap.crop((plate.width - edge, 0, plate.width, bottom)), (plate.width - edge - inset, height - bottom))
    return sheet


def cjk_font(locale):
    """A CJK serif face from fontconfig, or None when none is installed."""
    try:
        listing = subprocess.run(['fc-list', f':lang={CJK_LANGUAGES[locale]}', 'file', 'index', 'family'], capture_output=True, text=True).stdout
    except FileNotFoundError:
        return None
    entries = []
    for line in listing.splitlines():
        match = re.match(r'(.+?): (.*?):index=(\d+)', line)
        if match:
            entries.append(match.groups())
    if not entries:
        return None
    entries.sort(key=lambda entry: ('Serif' not in entry[1], 'Regular' not in entry[0], 'Mono' in entry[1], entry[0]))
    path, _, index = entries[0]
    return path, int(index)


def ink_text(sheet, position, text, font, anchor='ls'):
    mask = Image.new('L', sheet.size)
    ImageDraw.Draw(mask).text(position, text, font=font, fill=255, anchor=anchor)
    sheet.paste(Image.new('RGBA', sheet.size, (*INK, 255)), (0, 0), mask.point(lambda value: 255 if value >= 96 else 0))


def bar(draw, x, y, width, height, value, fill):
    """fill None draws the letters indicator: ink stripes two pixels wide instead of a solid fill."""
    draw.rectangle((x, y, x + width - 1, y + height - 1), fill=TRACK)
    filled = round(width * value)
    if fill is None:
        for stripe in range(x, x + filled, 4):
            draw.rectangle((stripe, y, min(stripe + 1, x + filled - 1), y + height - 1), fill=INK)
    elif filled:
        draw.rectangle((x, y, x + filled - 1, y + height - 1), fill=fill)
    draw.rectangle((x - 1, y - 1, x + width, y + height), outline=EDGE)


def name_font(locale, size):
    if locale in CJK_LANGUAGES:
        found = cjk_font(locale)
        if found is None:
            return None
        return ImageFont.truetype(found[0], size - 4, index=found[1])
    return ImageFont.truetype(str(SCRIPT_FONT), size)


def chart_image(rows, labels):
    title, interface, notes, letters = labels
    sheet = paper(TOP + ROW * len(rows) + BOTTOM)
    draw = ImageDraw.Draw(sheet)
    ink_text(sheet, (NAME_X, 40), title, ImageFont.truetype(str(SCRIPT_FONT), 30))
    legend = ImageFont.truetype(str(SCRIPT_FONT), 16)
    x = PERCENT_X
    for label, fill in ((letters, None), (notes, NOTES_FILL), (interface, INK)):
        x -= round(draw.textlength(label, font=legend))
        ink_text(sheet, (x, 38), label, legend)
        bar(draw, x - 18, 32, 12, 5, 1, fill)
        x -= 34
    for index, row in enumerate(rows):
        y = TOP + ROW * index
        font = name_font(row['locale'], 21)
        name = NATIVE_NAMES.get(row['locale'], row['locale'])
        if font is None:
            font, name = ImageFont.truetype(str(SCRIPT_FONT), 21), row['locale']
        ink_text(sheet, (NAME_X, y + 20), name, font)
        bar(draw, BAR_X, y + 4, BAR_WIDTH, 5, row['lang'], INK)
        bar(draw, BAR_X, y + 12, BAR_WIDTH, 5, row['notes'], NOTES_FILL)
        bar(draw, BAR_X, y + 20, BAR_WIDTH, 5, row['letters'], None)
        ink_text(sheet, (PERCENT_X, y + 20), percent(row['total']), ImageFont.truetype(str(SCRIPT_FONT), 21), anchor='rs')
    return sheet.resize((sheet.width * 2, sheet.height * 2), Image.NEAREST)


def chart():
    rows, _ = coverage()
    for language, labels in LABELS.items():
        name = 'chart_translations' + ('' if language == 'en' else '_' + language) + '.png'
        first = CHART_OUTPUTS[0] / name
        chart_image(rows, labels).save(first)
        for folder in CHART_OUTPUTS[1:]:
            shutil.copyfile(first, folder / name)
        print(first.relative_to(ROOT))


def main(arguments):
    commands = {
        'status': lambda rest: status('--markdown' in rest),
        'template': lambda rest: template(rest[0]),
        'apply': lambda rest: apply(rest[0]),
        'chart': lambda rest: chart(),
    }
    if not arguments or arguments[0] not in commands or (arguments[0] in ('template', 'apply') and len(arguments) < 2):
        sys.exit(__doc__)
    try:
        commands[arguments[0]](arguments[1:])
    except Problem as problem:
        sys.exit(str(problem))


if __name__ == '__main__':
    main(sys.argv[1:])
