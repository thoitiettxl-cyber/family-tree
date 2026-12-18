<p align="center">
  <img src="docs/icon/play-store-icon-512.png" width="160" height="160" alt="Family Tree app icon">
</p>

<h1 align="center">Family Tree</h1>

<p align="center">
  An offline-first Android family tree app built with Kotlin, Jetpack Compose, Room, and a liquid-glass navigation bar.<br>
  No account, no backend, and no <code>INTERNET</code> permission.
</p>

<p align="center">
  <a href="https://github.com/thoitiettxl-cyber/family-tree/releases/latest"><strong>Download the latest APK</strong></a>
</p>

## Screenshots

| Tree | People |
| --- | --- |
| <img src="docs/screenshots/final-01-tree-george.png" width="320" alt="Family tree focus view"> | <img src="docs/screenshots/final-02-people.png" width="320" alt="People list"> |
| **Events** | **Settings** |
| <img src="docs/screenshots/final-03-events.png" width="320" alt="Birthdays and memorials"> | <img src="docs/screenshots/final-04-settings.png" width="320" alt="Settings"> |
| **Person detail** | **Edit person** |
| <img src="docs/screenshots/final-06-detail.png" width="320" alt="Person detail sheet"> | <img src="docs/screenshots/final-07-edit-dialog.png" width="320" alt="Edit person dialog"> |

| Dark mode — Tree | Dark mode — Events | Dark mode — Settings |
| --- | --- | --- |
| <img src="docs/screenshots/final-08-tree-dark.png" width="220" alt="Tree in dark mode"> | <img src="docs/screenshots/final-09-events-dark.png" width="220" alt="Events in dark mode"> | <img src="docs/screenshots/final-10-settings-dark.png" width="220" alt="Settings in dark mode"> |

| Simple navigation bar | PDF export — page 1 | PDF export — page 2 |
| --- | --- | --- |
| <img src="docs/screenshots/final-05-simple-nav.png" width="220" alt="Simple navigation bar fallback"> | <img src="docs/screenshots/pdf-page-1.png" width="280" alt="Printed family tree PDF page 1"> | <img src="docs/screenshots/pdf-page-2.png" width="280" alt="Printed family tree PDF page 2"> |

## Features

- **Offline-first by design**: Room is the source of truth; all data and photos stay in app-private storage. The manifest has no `INTERNET` permission.
- **Viewer / Editor modes**: starts in Viewer with editing controls hidden. Unlock editing in **Settings → Unlock editing** (with confirmation). This is useful for sharing a device with relatives.
- **Guided relationship entry**: add parents, spouses, children, and siblings from a person's detail sheet. Adding a sibling without parents creates an `Unknown` placeholder parent.
- **Relationship engine**: identifies parents, grandparents, great-grandparents, children, grandchildren, siblings (full/half), nieces/nephews, aunts/uncles, cousins with degree + removed count, and in-laws/spouses through unions. Labels follow the selected perspective and gender/neutral terms.
- **Focus tree**: a tidy tree built per family unit, with configurable ancestor/descendant depth (1–5 generations). Open any person to refocus; choose any person as the perspective; pan, pinch-zoom, and reset the view. The initial view auto-fits the focus tree so edge nodes are never clipped.
- **Safe editing**: validation blocks cycles, self-parent links, duplicate links, and more than two biological parents. Mismatched dates (birth after death, parent under 12, parent born after child) are surfaced as non-blocking warnings. Deleting a person shows a confirmation and an **Undo** snackbar.
- **People & events**: a searchable-by-eye ledger of all people with relation labels, and upcoming birthdays/memorials with countdowns (Feb 29 falls back to Feb 28 in non-leap years; year-only dates do not create events).
- **Daily reminders**: WorkManager schedules an inexact daily check at 09:00. `POST_NOTIFICATIONS` is requested only when reminders are first enabled.
- **Backup & print**: export/import the whole graph as versioned JSON (`schemaVersion = 1`, replace-all confirmation) through the system file picker; export the focus tree as a printable A4 landscape PDF.
- **Accessible navigation**: floating liquid-glass bar on Android 13+, with a solid **Simple navigation bar** fallback in Settings. Selected tab, per-tab scroll/zoom state, focus, and pan survive rotation and process death.
- **i18n-ready labels**: the relationship engine returns structured results; the UI maps them to string resources (English default, locale-aware dates and plurals).

## How to use

1. **Install** the APK from the [latest release](https://github.com/thoitiettxl-cyber/family-tree/releases/latest), or build from source (below). Android 13 (API 33) or newer is required.
2. On first launch the app is in **Viewer** mode. Go to **Settings → Unlock editing** and confirm to start building your tree.
3. In **Tree**: tap **Perspective** to choose the person whose point of view labels your relatives. Use **Up** / **Down** to show 1–5 generations above and below. Tap any node to focus it and open its detail sheet; drag to pan and pinch to zoom; tap the refresh button to reset the view fit.
4. In a person's **detail sheet**: tap **Add parent / spouse / child / sibling** to enter a relative through the guided form. Use **View in tree** to focus them, **Set as perspective** to center labels on them, and **Edit** or **Delete** when editing is unlocked.
5. In **People**: browse everyone in the tree with their relation to your perspective. In **Events**: see upcoming birthdays and memorials, including the next event highlighted in amber.
6. In **Settings**: switch **Simple navigation bar** on for a solid fallback (useful on low-end devices or for higher contrast), enable **Daily reminders**, and export/import JSON or export a PDF tree.
7. To restore a backup: **Settings → Import JSON** → choose a file → confirm **Replace**. This replaces all current people and relationships.

## Build & test

Requires Android SDK (set `ANDROID_HOME` or create `local.properties` with `sdk.dir=...`), JDK 17, and Android Studio/Gradle wrapper.

```bash
./gradlew :app:assembleDebug        # debug APK
./gradlew :app:testDebugUnitTest    # JVM + Robolectric tests (56 tests)
./gradlew :app:assembleRelease      # minified release APK
```

`minSdk = 33`, `compileSdk = 37`, `targetSdk = 36`. Core dependencies are declared in `gradle/libs.versions.toml` (Compose BOM, Room + KSP, DataStore, WorkManager, `miuix-blur`).

### Release signing

Release builds are minified with R8 and shrink resources. Signing is optional and configured outside version control via a gitignored `keystore.properties` at the repository root:

```properties
storeFile=/path/to/release.keystore
storePassword=your-store-password
keyAlias=your-key-alias
keyPassword=your-key-password
```

With that file present, `./gradlew :app:assembleRelease` writes a signed `app/build/outputs/apk/release/app-release.apk`. Without it, the build produces an unsigned release APK. `app/proguard-rules.pro` keeps the WorkManager worker and persisted enum names.

## Design system: Heirloom Botanical Glass

- Palette taken from the adaptive app icon: abyssal pine/teal (`#17635A` → `#0A2A33`), bioluminescent mint (`#7FE0CA`/`#5ED6BE`), warm amber (`#F6B85B`), and cream (`#FFF4DF`) on an ivory/sage paper canvas. Dark mode uses the same botanical family on `#081D21`/`#0D272A`.
- Editorial serif titles (`headlineLarge`/`titleMedium`) paired with sans body copy; translucent paper-glass cards with hairline teal borders; amber used for focus, selection, and the next-event accent.
- `AppBackground` draws a painterly gradient with amber/mint/pine light orbs and a faint lens + family-tree watermark, giving the floating liquid-glass navigation bar real translucent content to refract.
- Tree screen: focus view auto-fits the available canvas, connects parents through a union-midpoint fork, and styles the focused node in deep pine with an amber rim. Node typography stays 16sp at 100% zoom and touch targets stay ≥48dp.
- Navigation bar: deep botanical glass tint with an amber selected pill; selected labels are ink, light-mode unselected labels are ink for contrast, dark-mode unselected labels are cream. `Simple navigation bar` keeps the same deep-pine/amber identity as an opaque fallback.
- PDF export follows the same cream paper, deep-pine header, amber rules, and ivory/deep-pine node cards.

## App icon

- Adaptive icon layers are hand-written VectorDrawables in `app/src/main/res/drawable/`: `ic_launcher_background.xml` (teal gradient + amber/mint glows), `ic_launcher_foreground.xml` (frosted lens + tree + rim + highlight), `ic_launcher_monochrome.xml` (themed single-color ring + tree).
- All foreground geometry stays inside the 66dp safe circle (max drawn radius 32.23dp foreground, 32.745dp monochrome; 0 pixels outside). Previews are in `docs/icon/`.
- The 512×512 Play Store icon is `docs/icon/play-store-icon-512.png` (rendered with CairoSVG from the source SVG).

## Privacy

- The app declares no `INTERNET` permission and has no analytics, accounts, ads, or cloud sync. The only runtime permission is `POST_NOTIFICATIONS` for reminders; WorkManager contributes its standard scheduling permissions (`WAKE_LOCK`, `ACCESS_NETWORK_STATE`, `RECEIVE_BOOT_COMPLETED`, `FOREGROUND_SERVICE`).
- `android:allowBackup="false"` and `res/xml/data_extraction_rules.xml` exclude app data from cloud backup and device-to-device transfer. Use **Export JSON** for explicit backups.
- Photos picked through the system photo picker are copied into app-private `filesDir/photos/`.

## Docs

- [`docs/verification.md`](docs/verification.md) — final design/release audit, tests, emulator checks, jank numbers, PDF and icon verification.
- [`docs/screenshots/`](docs/screenshots/) — light/dark emulator screenshots, edit/detail sheets, simple navigation, and PDF previews.
- [`docs/icon/`](docs/icon/) — adaptive icon previews and Play Store icon.
