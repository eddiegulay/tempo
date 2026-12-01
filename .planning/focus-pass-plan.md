# Focus pass — make the productive surfaces earn their place

*2026-12-01.* The launcher got sticky in the wrong direction: the time goes to scrolling, not to the
two places in Tempo that are about doing things (予定 and 鍛錬). This pass makes those two places
answer a question the moment they open, finishes the routine builder, adds Maps to Search, and puts
the floating surfaces on one radius scale.

## Requirements

| # | Ask | What "done" means |
|---|-----|-------------------|
| R1 | Maps in Search | A place-shaped query offers **地図で探す / Search Maps**, handed to the maps app. Its own Search-areas toggle. Blocked maps apps are respected. |
| R2 | Calendar: a top card with a purpose | Above the agenda list, one highlight card for **now**: the timed event in progress (with time left and a progress line), else the next timed event (starts in …), else today's all-day event. The list below is unchanged. |
| R3 | Training: a rewarding top card | Above よく使う on 鍛錬's home: streak, this week's sessions and minutes, and lifetime totals. Built from reads that already exist. Never zeros for a failed or loading read. Not shown before the first session. |
| R4 | Custom routines fully supported | Every engine the builder offers can be saved. The AMRAP time cap can be dialled. |
| R5 | Border radii | One radius per kind of thing, including the floating surfaces Material was rounding on its own. |

## Assessment (what the code says today)

- **R1.** Search hand-offs are `HandOffKind` → `resolveHandOffIntent`, gated by `SearchAreas` (persisted in
  `ThemeRepository`, missing key = on). Maps fits that shape exactly. It is a **hand-off, not a fetch**:
  the manifest promises iTunes is Tempo's only network call, and place results inside the launcher would
  be one more feed to scroll. Intent: `geo:0,0?q=…`, falling back to the Google Maps https search URL.
- **R2.** `CalendarScreen` renders `days → DayHeader + EventCard`. Home's corner picks "first event not yet
  ended", which lets an all-day holiday own the slot all day. The hero needs its own rule: a pure
  `agendaHighlight(events, now)` with a JVM test, and its own `LazyColumn` key (`hero:`).
- **R3.** `GymRepository` already exposes `streak()`, `summary()` (via `GymViewModel.lifetimeSummary`) and
  `weeklySeries()`. `RecordsIndexScreen` draws them on 記録. Reuse those reads and `streakCopy`; do not
  add a query.
- **R4.** Two builder engines **cannot be saved**, which is the "not fully supported" part:
  - **段階 (`FIXED_SETS`)**: `insertVersion` always writes `progression_program_id = NULL`, but
    `CHECK ((engine='FIXED_SETS') = (progression_program_id IS NOT NULL))` (Schema.kt:114). `migrateDraft`
    also nulls rounds and cap, which trips `CHECK (rounds IS NOT NULL OR time_cap_sec IS NOT NULL)`. This
    was already reported in `PHASE-4-GAPS.md` §1.3. A user routine has no program, so 段階 cannot be built
    from scratch. Fix: offer 段階 only when the draft already *is* 段階 (editing or copying a built-in),
    and carry the built-in's program id through the save.
  - **毎分増 (`EMOM_ASCENDING`)**: `migrateDraft` sets rounds and cap to null. That is the same CHECK, and
    nothing about it was reported before. Fix: give it a materialisation bound the way デス・バイ does
    (`floor(60 / slowest sec-per-rep)`, at least 1).
  - **制限時間**: stuck at 20 minutes by `DECISIONS.md` §Q19, which says a documented range unlocks it.
    The range is set here: **5–60 minutes, in 1-minute steps**, recorded as §Q25.
  - `canSave` must refuse anything the store would refuse, so 保存 never ends in 保存できませんでした.
  - **Out of scope until asked:** user-defined exercises. This needs a schema migration on a store
    that holds real training history. It is listed under open questions below.
- **R5.** `TempoShapes` names Card 18, Row 14, Glyph 16, Word pill. Outside it:
  - 13 `AlertDialog`s fall back to Material's **28dp**.
  - 3 `DropdownMenu`s fall back to Material's **4dp**, on Material's default surface colour.
  - The player sheet is a literal 22dp.
  
  Fix: add a fifth shape, `TempoShapes.Sheet` (22dp), for everything that floats over the page.
  Dialogs and the sheet use it. Menus use `Card` on `bgSolid`. Leave the intentional literals alone:
  the 印 seal (8dp), app glyph tiles (7dp) and flip-clock tiles (14dp, the row radius).

## Order

1. R1 Maps (small, isolated).
2. R2 Calendar hero.
3. R3 Training stats card.
4. R4 Builder fixes, with a test that saves every `ENGINE_CHOICES` engine through `migrateDraft`.
5. R5 Radii.

Run the unit suite after each step (`./gradlew :app:testDebugUnitTest --offline`). No device is
attached to this machine, so the UI changes are verified by compile and tests only, and need a look
on the phone.

## Open questions for Eddie

- Custom routines: was the failure the one fixed here (段階 or 毎分増 would not save, or the cap was
  stuck at 20 minutes), or do you want to **add your own exercises** to the catalogue? The second is a
  bigger piece of work: a schema migration plus an exercise editor.
- Maps: is a hand-off enough, or do you want a few place rows inside Search? Those would mean a second
  network service, and one more thing to scroll.
