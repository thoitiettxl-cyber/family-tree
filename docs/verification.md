# Verification evidence and final audit

Host: Ubuntu VM `devin-box` (x86_64), emulator `emulator-5582` — Android 16 (API 36), 1080x2400 @ 420dpi, `qemu-system-x86_64-headless -gpu swiftshader_indirect`.
Final build command: `ANDROID_HOME=/home/ubuntu/android-sdk ./gradlew :app:assembleDebug :app:testDebugUnitTest :app:assembleRelease --console=plain` → **BUILD SUCCESSFUL** (43s; includes `lintVitalRelease` and R8 minification).

Artifacts:
- `release/family-tree-v1.0.0-debug.apk` (64 MB, debug-signed; installed and exercised on emulator).
- `release/family-tree-v1.0.0.apk` (3.2 MB, R8 minified + resource-shrunk, signed with APK Signature Scheme v2 by `CN=Orca Build` release key; smoke-installed and launched on the emulator). Without a `keystore.properties` file the same build produces an unsigned `app-release-unsigned.apk`.
- `release/play-store-icon-512.png` (512x512 Play Store icon).
- Screenshots in `docs/screenshots/` (light + dark, tabs, detail, edit dialog, simple nav, PDF pages).

## Final design/release audit findings and fixes

| Area | Finding | Action |
|---|---|---|
| Visual identity | UI used generic terracotta Material 3 defaults, disconnected from the botanical glass icon; flat cards, generic Roboto hierarchy, weak header composition | New **Heirloom Botanical Glass** system: icon palette (`#17635A`/`#0A2A33`/`#7FE0CA`/`#F6B85B`/`#FFF4DF`), editorial serif/sans type scale, translucent paper-glass cards with hairline teal borders, painterly `AppBackground` with amber/mint/pine orbs + faint lens/tree watermark (both light and dark) |
| Tree screen | Parent-child edges emerged from individual node bottoms and looped across nodes; initial fit showed a node clipped at screen edges; focus view was not framed consistently | Rebuilt edge rendering: union bars with amber knots, one botanical fork from the union midpoint (or single-parent bottom center), density-correct pixel coordinates; auto-fit of the full focus view (floor 0.55, max 1.0) while keeping 16sp node text at 100%; new lens/tree empty state |
| Tree state | `treeFitToken` was `remember` while `lastFitToken` was saveable, so a pan followed by process death re-fit and discarded the pan | `treeFitToken` is now `rememberSaveable`; retested pan → home → kill → relaunch → identical node bounds |
| Edit dialog | Death date fields were shown even when `Living` was on, silently discarding entered values | Death date fields render only when `Living` is off; verified live toggle shows/hides the fields; dialog grouped into Identity / Life dates / Story / Relationship with themed fields and chips |
| PDF export | Export layout used raw `focusId` for layout and focus styling, ignoring the effective perspective when `focusId` was null; union bars were drawn in edge-order so reversed unions could be hidden behind cards | Export uses the same effective focus as the screen (`focusId ?: perspectiveId`); focused node is deep pine with amber rim; union bars are normalized left-to-right; cream paper + pine header + amber rules + footer |
| Detail/People/Events/Settings | Flat M3 cards, identical event treatments, low-contrast amber on cream, duplicated default icon styling | New hero detail sheet (amber/mint avatar, info tiles, grouped family cards), ledger-style People rows with accent rail, calendar-tile Event cards differentiating birthday (amber) and memorial (mint) with next-event amber highlight, icon-badged Settings sections and privacy card |
| Glass navigation | Pale glass over beige lacked depth; cream labels had low contrast on bright frosted areas | Deep botanical glass tint with sheen; amber selected pill with ink label; light-mode unselected labels are ink, dark-mode cream; selected labels use no shadow; `Simple navigation bar` keeps the same deep-pine/amber identity as an opaque fallback |
| Release config | `proguard-rules.pro` empty; data extraction rules not explicit; dead strings/color remained; release signing needed | Added R8 keeps for `ReminderWorker` and persisted enum names (`Sex`, `LinkKind`, `UnionKind`); added `xml/data_extraction_rules.xml` excluding all domains from cloud backup and device transfer; removed unused strings/color. `app/build.gradle.kts` loads optional signing from a gitignored `keystore.properties` (no credentials committed); signed release verified with `apksigner` (v2, `CN=Orca Build`, SHA-256 `07812b78…52221a4`) and installed/launched on emulator. Test runner now uses the offline Robolectric cache only when present on the build host, so public builds fall back to the standard dependency path |
| Residual lows | JSON stores absolute app-private `photoPath` (photos are not bundled; cross-device import leaves missing photo paths); Room schema export disabled for v1 | Documented; not changed in this release |

## JVM / Robolectric tests — 56/56 pass

| Test class | Tests | Covers |
|---|---|---|
| `RelationshipEngineTest` | 11 | (2,2) 1st cousin, (3,3) 2nd cousin, (2,3) once removed, (3,1) great-aunt/uncle, half-sibling, full sibling, parent/child/grandchild, LCA tie-break, in-laws, spouse, unrelated null |
| `RelationStringsTest` (Robolectric) | 9 | labels: 1st/2nd cousin, once removed, great-uncle/aunt/neutral, half-sibling, great-grandfather, great-great-grandchild, 21st/22nd/23rd ordinals, You/Your granddaughter, Related by marriage |
| `ValidationTest` | 13 | self-parent/cycle/duplicate/3rd biological parent blocked; warnings; RelativePlanner parent/child/spouse/sibling placeholder parent |
| `EventCalculatorTest` | 5 | 29/2 → 28/2 in non-leap year, year rollover, year-only date yields no event, living vs deceased events |
| `FamilyJsonTest` | 8 | export→import equal normalized graph, deterministic output, schemaVersion handling, invalid JSON/refs/union date |
| `PhotoStoreTest` (Robolectric) | 1 | photo URI copied to app `filesDir/photos`, deleted on cleanup |
| `TreeLayoutTest` | 9 | focus depth limits, spouses same row, parent above child, bounds/margins, edges |

## Emulator verification (final build)

- **Glass bar edges (no black rim)**: sampled 2..8px inside top/bottom/left/right bar edges on final light screens — 2058 samples each; near-black pixels (`max channel < 60`): **0** on all four screens. Min channel: Tree 97, People 72, Events 59, Settings 123 (deep botanical tint/blur, no black rim).
- **Last list item not covered**: glass bar top `y = 2116`; scrolled to end: People last row bottom `2069` (47px clear), Events last card bottom `2069` (47px clear), Settings privacy footer bottom `2005` (111px clear; Export PDF bottom `1815`).
- **Simple navigation bar**: tapping `switch_simple_nav` immediately changed `(glass=True, simple=False)` → `(glass=False, simple=True)` and back; screenshot `docs/screenshots/final-05-simple-nav.png`.
- **Rotation**: People tab selected, rotated to landscape → `tab_people` still selected after recreation; rotated back → still selected.
- **Process death**: pan followed by HOME → kill → relaunch restored identical tree node bounds and `tab_tree` selection (`panned == after`). Separate run with a detail sheet open reopened the sheet after kill/relaunch (`detail_before=True`, `detail_after=True`). Detail sheet + pan state survive because focus/scale/offset/fit tokens are saveable.
- **Viewer/Editor + edit dialog**: editor unlocked for the seeded data; opened Edit dialog from detail; with Living on, death-date fields are absent; toggling Living off reveals `field_death_year`; Cancel closes dialog. All test tags used by prior flows are preserved.
- **PDF export**: exported to `/sdcard/Download/family-tree.pdf` (63,194 bytes), PyMuPDF: 2 pages A4 landscape (842x595). Page 1: focused George in deep pine with amber rim, Eleanor, Robert, Margaret, Arthur with years/relations; page 2: David/Susan. Rendered previews: `docs/screenshots/pdf-page-1.png`, `pdf-page-2.png`. Row-aligned pagination, no cross-page edges.
- **Release APK smoke**: after `adb uninstall` of the debug build, installed `release/family-tree-v1.0.0.apk` (signed, R8-minified); launched cleanly in Viewer mode (empty state + `tree_open_settings`, `tab_tree` selected). `apksigner verify --print-certs`: V2 signer `CN=Orca Build`, SHA-256 `07812b78f3b0101fef20d8e05a3a33ed34d83200a1fcd83a866988acc52221a4`.
- **Privacy**: `aapt2 dump permissions` on both debug and signed release APKs: `POST_NOTIFICATIONS`, `WAKE_LOCK`, `ACCESS_NETWORK_STATE`, `RECEIVE_BOOT_COMPLETED`, `FOREGROUND_SERVICE`, plus WorkManager's internal `DYNAMIC_RECEIVER_NOT_EXPORTED_PERMISSION`. **No `android.permission.INTERNET`**.
- **Earlier acceptance flows** (add relative, delete+undo, JSON round-trip, reminders permission/scheduling) were verified on the prior build; this redesign preserves all repository logic and test tags. JSON/date/validation/relationship tests above all pass unchanged.

## Jank measurement (final build)

`adb shell dumpsys gfxinfo com.familytree.app` around 12 fast tree pans. Emulator uses software GPU (`swiftshader_indirect`), so absolute frame times are dominated by the emulator renderer ("Slow issue draw commands" ≈ 97% of frames in both modes).

| Scenario | Frames | Janky frames | 50th pct | 90th pct |
|---|---|---|---|---|
| Tree pan, glass setting (auto-suppressed to simple bar during active gesture) | 77 | 75 (97.40%) | 105ms | 150ms |
| Tree pan, simple nav setting | 75 | 73 (97.33%) | 89ms | 125ms |

Janky-frame ratio is unchanged (~97.4% vs 97.3%; emulator noise). The nav bar still switches to the solid fallback while a pan/zoom pointer is down (`onTreeInteractionChanged` → `glassSuppressed`) and restores glass on release; `Simple navigation bar` bypasses glass entirely.

## Icon verification (unchanged)

- Hand-written VectorDrawables: `ic_launcher_background.xml` (teal gradient + amber/mint glows), `ic_launcher_foreground.xml` (frosted lens + tree + rim + highlight), `ic_launcher_monochrome.xml` (single-color ring + tree), wired via `mipmap-anydpi-v26/ic_launcher*.xml`.
- Safe-zone render check at 512px (108dp viewport): foreground max drawn radius **32.23dp** (limit 33dp), **0** pixels outside; monochrome max **32.745dp**, **0** pixels outside.
- Play Store 512x512 PNG: `release/play-store-icon-512.png` (CairoSVG raster of the original SVG).
- Differences vs original 512 SVG:
  1. Split into adaptive layers (background = gradient + 2 glows; foreground = lens fill, tree, lens rim, highlight) + monochrome silhouette.
  2. Foreground scaled into the 66dp safe circle: lens diameter 64dp on 108dp canvas vs 68.75% of 512 square; tree proportions unchanged.
  3. Background glow circles repositioned proportionally on 108dp.
  4. SVG `objectBoundingBox` gradients converted to viewport coordinates.
  5. Launcher mask crops square corners; monochrome omits lens fill/highlight and keeps ring + tree.
  6. Play Store PNG is a faithful raster of the original SVG.
