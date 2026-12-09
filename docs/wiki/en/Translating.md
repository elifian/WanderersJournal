# Translating

The mod is written in English. Russian is fully translated; the other languages so far have only the map notes.

## What there is to translate

- **Interface**: the journal tabs, buttons, tooltips, the settings screen, commands and chat messages. One file, about 850 lines.
- **Bestiary**: creature page captions, danger levels, the search help. Same file as the interface.
- **Rumours and finds**: rumour names and who told them, find names and descriptions. Same file too.
- **Map notes**: the short handwritten scribbles on the unexplored paper of the map ("giant mushrooms", "salt wind"). A separate file, about 440 lines.

Anything left untranslated shows in English, so a half-finished translation still works.

## Coverage

![Translation coverage](../images/chart_translations.png)

| Language | Locale | Interface | Map notes | Total | Font |
|---|---|---|---|---|---|
| English | `en_us` | 100% | 100% | 100% | 99% |
| Русский | `ru_ru` | 100% | 100% | 100% | 99% |
| Українська | `uk_ua` | 0% | 100% | 34% | 100% |
| Čeština | `cs_cz` | 0% | 99% | 34% | 100% |
| Deutsch | `de_de` | 0% | 99% | 34% | 100% |
| Español | `es_es` | 0% | 99% | 34% | 100% |
| Polski | `pl_pl` | 0% | 99% | 34% | 100% |
| Türkçe | `tr_tr` | 0% | 99% | 34% | 100% |
| Italiano | `it_it` | 0% | 98% | 33% | 100% |
| Português (BR) | `pt_br` | 0% | 98% | 33% | 100% |
| Français | `fr_fr` | 0% | 98% | 33% | 100% |
| Nederlands | `nl_nl` | 0% | 96% | 33% | 100% |
| 日本語 | `ja_jp` | 0% | 0% | 0% | 0% |
| 한국어 | `ko_kr` | 0% | 0% | 0% | 0% |
| 简体中文 | `zh_cn` | 0% | 0% | 0% | 0% |
| 繁體中文 | `zh_tw` | 0% | 0% | 0% | 0% |

A line counts as translated when it is filled and differs from English. Lines that are only numbers and symbols, like `%s × %s`, count as they are.

## Step by step

### With the translation kit

The kit needs nothing installed and no source folder: it downloads the current English texts itself and opens an editor in the browser.

1. Download the kit for the system from the [latest release](https://github.com/elifian/WanderersJournal/releases/latest) and unzip it anywhere:

   | System | x64 | arm64 |
   |---|---|---|
   | Windows | `wanderers_journal-translation-kit-windows-x64.zip` | `wanderers_journal-translation-kit-windows-arm64.zip` |
   | macOS | `wanderers_journal-translation-kit-macos-x64.zip` | `wanderers_journal-translation-kit-macos-arm64.zip` |
   | Linux | `wanderers_journal-translation-kit-linux-x64.zip` | `wanderers_journal-translation-kit-linux-arm64.zip` |

   Most Windows and Linux PCs are x64; a Mac with Apple Silicon (M1 and newer) is arm64, an Intel Mac is x64.

2. Start `fallen-translate` in the unzipped folder (on Windows and macOS a double-click is enough). A console window opens, then the editor in the browser; keep the window open while translating.
3. Pick the language by its Minecraft code (`de_de`, `ja_jp`, `zh_cn` and so on) and translate. The editor checks placeholders, previews lines in the mod fonts and marks lines whose English changed since they were translated.
4. Press Save, then Build resource pack. The work and `Wanderers Journal zh_cn.zip` are in the folder `wanderers_journal_translation` next to the program.
5. Drop the zip into the `resourcepacks` folder of Minecraft, turn it on and check the journal. Every later start downloads the English again and adds the lines that appeared since.
6. When the work is done, send `zh_cn.json` and `zh_cn.notes.json` from that folder to the mod author or open a pull request with them.

Without internet the kit works from the texts it downloaded last time.
On macOS Gatekeeper stops the first start: System Settings > Privacy & Security > Open Anyway lets it through.

![The first start asks for the language code; the languages already in the mod are one click away](../images/translate/picker_en.png)

![The Interface tab: English in the mod font, Russian to compare and the German translation with its preview](../images/translate/interface_en.png)

![The Map notes tab with the notes previewed in the journal's handwriting font](../images/translate/notes_en.png)

![The Problems filter: a missing %s placeholder, a line left in English and characters the mod font cannot draw](../images/translate/problems_en.png)

### From the source

The work needs the mod's source folder and Python 3 with Pillow. The commands run from the project root. A language goes by its Minecraft code: `de_de`, `ja_jp`, `zh_cn` and so on. The examples use `zh_cn`, whose workbooks are already prepared.

1. Make the workbooks:

   ```
   python3 docs/tools/translations.py template zh_cn
   ```

   This writes two files to `docs/translations/`. Running it again is safe: it keeps everything already filled in and adds lines that appeared in English since.

2. Fill `zh_cn.json`. It lists every English key in order with an empty value; open `common/src/main/resources/assets/wanderers_journal/lang/en_us.json` next to it to see the English text:

   ```json
   "journal.wanderers_journal.coordinates": "",
   ```

   A line the translator is not sure about can stay empty; it stays English in the game.

3. Fill `zh_cn.notes.json`. Every note is a pair, English first and the translation second:

   ```json
   ["giant mushrooms", ""],
   ```

   Do not touch the `match` lists and the names under `dimensions` and `near`, they are ids, not text.

4. Put the translation into the mod:

   ```
   python3 docs/tools/translations.py apply zh_cn
   ```

   It checks the workbooks first and writes nothing if something is wrong, listing every problem. When all is well it writes the language files the game reads.

5. Check it in the game. Build and run the mod, pick the language, open the journal. After editing and applying again, F3+T reloads resources without restarting.

6. `python3 docs/tools/translations.py status` shows the progress and any problems left.

When the work is done, both workbooks (`zh_cn.json` and `zh_cn.notes.json`) go to the mod author.

## Placeholders

Some lines contain `%s`, `%d` or `%1$s`. The game puts a value there: a name, a number, a distance. Every placeholder stays in the translated line, as many as English has. They can move around: if the language needs the second value first, the line uses `%2$s` and `%1$s` instead of two `%s`. `%%` is a plain percent sign. `apply` refuses lines whose placeholders do not match English.

## Map notes

The notes are tiny phrases scribbled on the paper by a traveller, two or three words each. They do not need to match English one by one: a note says what a traveller speaking that language would scribble in that place. Short is better, a long note does not fit the paper. Each biome has a dozen notes and the game picks among them, so every group is worth filling.

The game takes a language's notes file whole and only uses English when there is no file at all. So a group left empty has no notes of its own, and the map uses the general notes there.

## Fonts

The mod draws text with its own hand-drawn bitmap fonts:

| Font | Draws | Scripts |
|---|---|---|
| `quill_pixel` | the interface, by default (typeface `wanderers_journal:pixel`) | Latin, accented Latin of most European languages, Cyrillic |
| `quill_script` | the interface, typeface `wanderers_journal:script` | Latin, accented Latin, Cyrillic |
| `quill` | the map notes | Latin, accented Latin, Cyrillic |

Any other character (Chinese, Japanese, Korean, Greek, Arabic...) is drawn with the regular Minecraft glyph instead. It reads fine, it just looks plainer and a bit different in size next to the hand-drawn letters. `status` lists such characters per font, and the striped "font" bar on the chart shows the share of letters the mod fonts draw themselves.

For Chinese, Japanese and Korean the fallback is expected and fine, the translation can ship as it is. If the mix of the pixel typeface and game glyphs looks bad, the `interface.font` setting switches the interface typeface to `wanderers_journal:vanilla`.

To give a script its own letters, a sheet can be added in the mod source (the fonts are built by `docs/tools/quill_font.py` from `docs/tools/quill_font.json`, `quill_pixel_font.json` and `quill_script_font.json`, one entry per script), or a resource pack can bring its own typeface, see [Journal Look](Journal-Look.md).
