# Changelog for Gottsch Books for NeoForge 26.1.2

All notable changes to this project will be documented in this file.

The format is based on [Keep a Changelog](https://keepachangelog.com/en/1.0.0/),
and this project adheres to [Semantic Versioning](https://semver.org/spec/v2.0.0.html).

## [1.3.0] (Minecraft 26.1.2) - Unreleased

Port of 1.3.0 from NeoForge 1.21.1 to NeoForge 26.1.2 (Java 25). Books, their files and every feature are the same.

### Changed
- Maven coordinate is `gottsch:gottschbooks-neoforge-26.1.2:1.3.0`. The mod accepts Minecraft 26.1.2 only.
- The API takes `Identifier` where it took `ResourceLocation`, following Minecraft's rename.
- Minecraft no longer sends recipes to clients, so the mod asks NeoForge to, for recipe blocks and the item lookup. A
  mod's recipe needs a recipe display (`Recipe.display()`) to be drawn.

### For book authors
- Minecraft changed how some item components are written: `stored_enchantments={"minecraft:mending":1}` (no `levels`)
  and `dyed_color=11546150` (no `rgb`). `/gottschbooks check` lists any that no longer parse.
- A mod's own book item needs an item definition, `assets/<ns>/items/<item>.json`.

### Fixed
- A world last played on 1.21.1 keeps which books each player was given, was told about and has read. 1.21.1 saved
  these records as a bare list, which 26.1 could not read: books given on first join were given once more, read books
  showed as new, and each record logged an error. They are now read from the old form when the player joins, and
  saved in the new form from then on.

## [1.3.0] (Minecraft 1.21.1) - 2026-10-30

### Added

#### Item lookup
- Hovering over an item in any inventory adds a tooltip line naming the manual that explains it, and the **Look Up
  Item in a Manual** key (B by default) opens the manual at that entry, on the page that shows the item. Closing the
  book returns to the inventory. Works while the player carries the manual; locked entries never answer. The line
  shows the key as bound, never wraps, and is left out while SHIFT is held, to keep long tooltips short.
- An entry explains an item when it spotlights it, has a recipe that makes it, has it as its `icon`, or lists it in
  the new `items:` front matter (item ids and `#tags`), in that order of preference.
- `lookup:` in book.md: `always` answers lookups without the manual in the inventory, `never` turns them off.
- `lookup_from:` (an entry's, or book.md's for every entry): `items` answers only for the entry's `items:`, so an
  icon or spotlight can be just for show; `none` answers for nothing; `all` (the default) for everything shown.
- **One kind of an item:** an item written with components (`items: minecraft:filled_map[custom_data={D2DungeonMap:{}}]`)
  answers only for stacks that have them: `custom_data` as a subset of the stack's, other components exactly. Such
  an entry comes before any entry for the plain item, so a manual can explain one kind of map apart from maps.
- The tooltip line goes away for an item once its entry has been opened (`lookupHintUntilRead`, on by default); the
  key still works.

#### Reading
- **Search:** **Search** above a manual (or Ctrl+F) lists the entries that mention every word typed, with a line of
  each around the word. A result opens on the page with the word; Back returns to the results. Titles, text, tables,
  captions and spotlighted items' names are searched; locked entries never show.
- **"New" marks:** entries the player hasn't opened have a red dot on the contents (and their categories, and search
  results), and the contents counts them with a **Mark all read** link.
- **Bookmarks:** **Bookmark** above the book (or Ctrl+D) marks a page of a lore book or manual entry; each bookmark is
  a ribbon out of the book's edge, which a click opens and a right-click removes (up to 10 a book). A bookmark finds
  its page however the window lays the text out.
- What a player has opened and bookmarked is kept on their computer, in `gottschbooks/reading.json`, for every world.
- **Chapters:** a lore book can be written as a file per chapter, `<locale>/01-arrival.md`, `02-the-storm.md`, ...
  (a number, a hyphen, a name), read in the order of their numbers after `text.md`, which is now optional. Each
  chapter starts on a new page, its first heading is its title, and with two or more the title page lists them; a
  click turns to one, **Contents** above the book returns to the list, and `[text](entry:02-the-storm#anchor)` links
  jump between chapters, with Back. Each chapter file falls back to `en_us` on its own, so a translation missing a
  chapter reads it in English, in its place. A book of `text.md` alone reads as before; bookmarks and the
  exporter (one page, with a linked chapter list) work across chapters, and `/gottschbooks check` and `BookLint`
  report chapter files with bad names or shared numbers, chapters with no heading, and translated chapters `en_us`
  has no file for. `GottschBooksClient.open(book, entry)` opens a lore book at a chapter.
- **Unlock toasts:** earning an advancement that unlocks manual entries shows a toast, *New in <manual>*, with the
  book's icon and the entry's title (or how many entries, when several in one book unlock at once). Pressing the
  item lookup key (B by default) while it shows, with no screen open, opens the manual there. Only for manuals the
  player carries (or `lookup: always`), and never for advancements already earned when joining a world.

#### Getting books to players
- `"announce_on_first_join": true` in a book's server entry: instead of giving the book, each player is told about it
  once, in chat, with a **[Get it]** link. A `book.<ns>.<path>.announce` lang line words it. `announceBooks = false` in
  `serverconfig/gottschbooks-server.toml` turns announcements off for a world; giving is never affected.
- `/gottschbooks get <book>`: any player takes a book whose entry gives or announces it on first join, unless they
  already carry it. `/gottschbooks open` is still for operators only.
- **Lecterns:** any Gottsch Books book (`gottschbooks:book` or a mod's own `BookItem`) goes on a vanilla lectern, and
  right-clicking the lectern opens it in the reader for that player, instead of vanilla's lectern screen. Reading it
  there counts for `gottschbooks:book_read`. Sneaking with both hands empty takes the book off; breaking the lectern
  drops it. A comparator reads a steady signal while the book is on the lectern, since the server doesn't know the
  page.

#### Configs
- A client config, `config/gottschbooks-client.toml`: `lookupHint = false` hides the item lookup line for players who
  know their mods (the key keeps working), and `/gottschbooks lookup hint on|off` sets it from chat;
  `lookupHintUntilRead` (above).
- `unlockToasts = false` in `config/gottschbooks-client.toml` turns the unlock toasts off.
- A server config, `serverconfig/gottschbooks-server.toml`, with `announceBooks` (above).

#### Checking books
- `/gottschbooks check` writes every problem to `logs/gottschbooks-check.txt`, grouped by file, and chat links to it:
  **[Open report]** opens it, **[Copy]** copies it whole. Chat now shows the first 10 problems.
- It also reports `items:` values that aren't items or tags, unknown `lookup:` and `lookup_from:` values,
  `lookup_from: items` without `items:`, and a vanilla icon that answers lookups in a mod's manual when the entry
  shows that item nowhere else.
- **Checking books in your build:** `BookLint` checks the books under one or more resource roots without the game
  (links, anchors, categories, front matter values, unknown blocks, tables, `_index.md` / `text.md`, item
  references that don't parse) and exits with 1 when it finds anything, so a `JavaExec` task can fail a build or
  CI. WRITING.md has the Gradle task. Whether items, recipes and fonts exist is still checked in game.

#### Languages
- Korean (`ko_kr`), Japanese (`ja_jp`) and Simplified Chinese (`zh_cn`) translations of Gottsch Books' own strings.

#### Exporting books
- An exporter turns a manual or lore book into static web pages, so the same text can be published as a wiki (a
  GitHub wiki or GitHub Pages) or as mod-page content without writing it twice. A manual gets an index page (title,
  landing text, each category with its entries) and a page per entry; a lore book gets one page.
- Run it with `./gradlew exportBook -Pbook=<book folder> -Plocale=en_us -Pout=<folder> -Pformat=html|markdown`, or
  from your own build with `mod.gottsch.neo.gottschbooks.export.BookExport` and the same four arguments. It reads the
  book's files directly and needs no game running.
- Two formats: standalone HTML pages (`index.html`, `<entry>.html`), keeping headings with their `{#anchor}` ids,
  notes, lists, ornaments, tables with their alignment, and colours, bold and italic as inline styles; or
  GitHub-wiki-flavoured Markdown (`Home.md`, `<entry>.md`) with bold and italic, whose anchor links use the ids GitHub
  gives headings. In both, `entry:` links become relative links between the pages and `{font:...}` runs are plain
  text.
- Spotlights, recipes, images, mobs, illustrations and table icons become labelled placeholders showing their id,
  with their text kept. Locked entries are exported, marked as locked with the advancement that unlocks them.

#### For mod developers
- `GottschBooksClient.open(book, entry, stack)`: opens an entry on the page that shows a stack (a spotlight of that
  very kind first).
- `BookDef.announceOnFirstJoin()` and `BookDef.free()`; the four-argument constructor still works.

#### Docs and examples
- WRITING.md has sections on search, new entries, bookmarks, item lookup and skins (giving a book its own cover,
  page and ornament).
- WRITING.md has a section on exporting a book as web pages: running the exporter, the two formats, and what
  carries over or becomes a placeholder.
- The example journal has a sea-blue skin; the field guide is announced rather than given, and shows `lookup_from`
  and an item lookup for one kind of potion.
- The example journal is written in three chapters, with a link between them, and has a Korean (`ko_kr`)
  translation.
- WRITING.md has a section on chapters (naming, order, links, translating), and its files, languages, links,
  checking and exporting sections cover them; AI-INSTRUCTIONS.md says when and how to split a lore book into
  chapters.

### Fixed
- An `entity` block no longer cuts off the top of a mob whose model is taller than its hitbox (antlers, branches, a
  hat): the mob is sized by its model and stands on the block's floor, and arms and wings are no longer cut at the
  sides. An optional scale after the id (```` ```entity mymod:golem 0.7 ````, above 0 up to 1) draws it smaller;
  `/gottschbooks check` and `BookLint` report a bad scale.

## [1.2.0] - 2026-10-28

### Added
- Recipe blocks draw each kind of recipe the way its block does: smelting, blasting, smoking and campfire cooking
  show the input over its furnace with the cooking time; stonecutting shows the stonecutter; smithing shows
  template, base and addition. Any other recipe, a mod's machine included, shows its ingredients in a row with its
  station. Before, every recipe was drawn as a crafting grid.
- `/gottschbooks check [book]`: lists what is wrong in every loaded book (or one) in chat and the log: missing
  items, recipes, images, mobs and fonts, components that don't parse, broken `entry:` links and anchors, unknown
  categories and fenced blocks, and missing `_index.md`, `text.md` or skin textures. Runs on the client, for anyone.
- Tables: GitHub-style pipe tables, with per-column alignment. A cell may start with item icons (`![](item:ns:id)`,
  components allowed), drawn at 16 px with tooltips. Columns share the page by how much text they hold, rows never
  split across pages, and a table that continues on the next page repeats its header. A blank header row draws no
  header. `\|` is a literal pipe.
- Page styles: one *single* page as wide as the book, for wide tables, or the usual two side by side (*spread*).
  `{page:single}` and `{page:spread}` on a line of their own break the page and switch the style until the next one;
  `pages: single` in book.md or an entry's front matter sets the style the text starts in. Pages pair up afresh after
  each switch.
- `{page}` breaks the page, in the same braces as colours and fonts. `<!-- page -->` still works.
- `/gottschbooks check` also reports table rows with the wrong number of cells, icons after a cell's text, empty
  tables, and `pages` values and `{page:...}` styles other than `single` and `spread`.
- Example books: *Furnaces and Workstations* and *Ores at a Glance* (two pages of prose, then a single wide page of
  tables with icons, then two pages again) in the field guide, a tide table in the journal, and `example:mistakes`, a manual that is wrong on purpose for the check to
  find.
- AI-INSTRUCTIONS.md: instructions for an AI to write a whole book from a mod's or pack's own docs, in any chat
  AI (free plans included) or as a Claude Code skill: the files, the exact syntax, rules against invented ids,
  working in reply-sized parts, and a report of what to check. `tools/split-book.py` (and `split-book.ps1` for
  Windows without Python) write the files from the saved replies. README: *Writing books with an AI*.
- The AI kit, `gottschbooks-ai-kit-<version>.zip`: the instructions, both scripts and a plain-text how-to, built by
  `./gradlew aiKit` (and with the jar) to upload next to each release.

### Changed
- A line of text with glyphs taller than a line, such as a font of large pictures, grows to fit them instead of
  overlapping the lines around it. Text with no such glyphs lays out exactly as before. Headings keep their height.
  The field guide's *Potions and Curios* shows two double-size pictures.
- Bold text (`**bold**`, `#` to `######` headings, category names on the contents) is thickened by half a glyph pixel
  instead of vanilla's whole one, which filled in the gaps of letters such as *m* and *w*. Letters sit where they
  did, so pages wrap as before.
- A recipe with nothing to draw (its ingredients worked out in code, such as dyeing armour) shows as missing instead
  of an empty grid.

## [1.1.0] - 2026-10-26

### Added
- Items with components: an illustration, spotlight or `icon` may end with `/give`-style components, e.g.
  `![Healing](item:minecraft:potion[potion_contents={potion:"minecraft:healing"}])`. Parsed with the game's own item
  parser against the world's registries, so potions, enchanted books, dyed items, player heads and mod item variants
  draw as themselves (#1).
- Fonts: `{font:mypack:icons}text{}` draws a run of text in a resource pack font, such as a font of pictures for
  icons in a line of text (#1). `{}` ends a font as it ends a colour.
- Example books: a *Potions and Curios* entry in the field guide (with an `example:icons` picture font), and a
  fifth night in the journal with a spotlight and an image.

### Changed
- An illustration whose item doesn't exist now shows `[item ...?]` on the page, as fenced blocks do, instead of
  being left out.
- WRITING.md: fenced blocks (spotlights, recipes, images, mobs) are documented for lore books too. They always
  worked there.

## 2026-10-17

### Added
- Project skeleton.
- `gottschbooks:book` datapack registry (`data/<ns>/gottschbooks/book/<book>.json`, `{}` or `{"disabled": true}`),
  and book tags (`data/<ns>/tags/gottschbooks/book/<tag>.json`).
- `gottschbooks:book` data component: which book a stack is.
- `gottschbooks:read_books` player attachment: the books a player has read, kept through death.
- `gottschbooks:book_read` advancement trigger, with optional `book`, `books` (`#tag`, every book in it) and
  `all_in` (every book in a namespace) conditions.
- Illustration providers: `Illustrations.register(scheme, provider)` for `![caption](scheme:ns:id)`; `item` built in.
- `Books`: the common API (stack id, read tracking).
- Lore-book reader (moved from Magic Treasures): the book flows onto as many pages as the window needs, one or two
  pages at a time, with a title page, ornaments between sections, illustrations and editor's notes. Opened with
  `GottschBooksClient.open(book, icon)` or by right-clicking a `BookItem`.
- Book files: `assets/<ns>/books/<book>/<locale>/text.md`, falling back to `en_us`; optional
  `assets/<ns>/books/<book>/book.md` with `skin: <ns>:<folder>` for the book's own `cover.png`, `page.png` and
  `ornament.png`. Resource packs can replace any of them.
- Markdown subset: front matter (`title`, `author`), paragraphs, hard breaks, `*italic*`, `**bold**`,
  `{gold}colour{}` / `{#d4a017}colour{}`, `#` headings, `---` ornaments, `>` notes, `![caption](scheme:ns:id)`
  illustrations and `<!-- page -->` page breaks. Anything else is shown as plain text.
- Manuals (`mode: manual` in `book.md`): a contents page (landing text, then each category's entries with their
  icons), entries opened with a click, `[text](entry:id#anchor)` links between entries, Back and Contents above the
  book (Backspace goes back too), and web links `[text](https://...)` that ask before opening. Files:
  `<locale>/_index.md` (title, landing text), `<locale>/categories/<id>.md` (title, icon, sort, description) and
  `<locale>/<entry>.md` (title, category, icon, sort, and `advancement:` to hide an entry until the player has it).
- Entry blocks: ` ```spotlight <item> ` (a large item with its text), ` ```recipe <ns:id> ` (a crafting grid, cycling
  through ingredients that accept several items), ` ```image <texture> [width height] `, ` ```entity <ns:id> ` (a
  turning mob); `- item` / `1. item` lists; `## Heading {#anchor}` for link targets.
- `/gottschbooks open <players> <book> [entry]` (operators) and `GottschBooksClient.open(book, entry)`.
- `BookItem(properties, book)`: an item that is always the same book, such as a mod's manual.
- A warning in the log for a `{#rrggbb}` colour that is hard to read on the page.
- `gottschbooks:book`, a generic book item that opens whatever book its stack names, so packs can hand out books
  with no code: `/give @p gottschbooks:book[gottschbooks:book="mymod:guide"]`, or `set_components` in a loot table.
- Book entries (`data/<ns>/gottschbooks/book/<book>.json`) take `"give_on_first_join": true` (each player gets the
  book once), `"item"` (which `BookItem` to give) and `"track_reading": false` (for manuals, so they don't count
  toward "read every book" advancements).
- Any `BookItem` is named by the lang key `book.<namespace>.<path>` when a language file has it.
- `WRITING.md`: the guide to writing books.
- List items have a little space between them.
- `#` and `##` headings are drawn larger (about 1.5x and 1.25x, kept to whole screen pixels) with a faint rule under them, so they stand out from bold text.
