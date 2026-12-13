# CLAUDE.md

This file provides guidance to Claude Code (claude.ai/code) when working with code in this repository.

Two parts: an Android app (`app/`, Kotlin, single Gradle module) that plays Spotify tracks for quiz games, and Python tooling (`createCards/` + root scripts) that builds song data and printable Hitster-style QR cards.

## Credentials — never commit them
- Python scripts read `SPOTIPY_CLIENT_ID` / `SPOTIPY_CLIENT_SECRET` (and `SPOTIPY_REDIRECT_URI`) from environment variables. Never hardcode a client secret or token; a leaked secret had to be rotated.
- spotipy token caches (`.cache`, `.cache-*`), `.env` and `__pycache__/` are gitignored — keep it that way.
- The Spotify client ID in the Kotlin code is public (not a secret). It lives once, in `SpotifyConfig` (`data/SpotifyPlayer.kt`).

## Android app
- Build: `gradlew.bat assembleDebug` / `installDebug`. Needs JDK 17+ (Android Studio's bundled JBR). Gradle 9 + AGP 9 with **built-in Kotlin**: don't apply `org.jetbrains.kotlin.android` in `app/` (the root only pins its version); Compose uses the `org.jetbrains.kotlin.plugin.compose` plugin.
- AGP must not be newer than Android Studio supports (Android Studio Rabbit 2026.2.1 → max AGP 9.4.0); check with the user before bumping AGP. After changing Gradle/AGP versions, Android Studio needs **File → Sync Project with Gradle Files**, or IDE builds keep using the previously synced Gradle.
- Don't write project files with Windows PowerShell `Set-Content -Encoding utf8` — it adds a BOM, which breaks `libs.versions.toml`.
- `compileSdk` uses AGP 9's DSL `release(37) { minorApiLevel = 2 }` because the Compose BOM needs API 37.1+. `targetSdk` is 36, so Android forces edge-to-edge: `MainActivity` calls `enableEdgeToEdge()` and each screen's `Scaffold` handles the insets.
- The Spotify App Remote SDK is not on Maven: the AAR is bundled in `app/libs/` (Apache-2.0; license and NOTICE next to it, see `app/libs/README.md`).
- Playback goes through App Remote, so the Spotify app must be installed and logged in on the device; it cannot be verified from the command line.
- Auth: `MainActivity` uses the Spotify auth library with response type `TOKEN`, scope `streaming`, redirect `musikquiz://callback` (the one registered in the Spotify dashboard). Login is launched with `AuthorizationClient.createLoginActivityIntent` + `registerForActivityResult`; auth 1.2.6 returns the result via its own `LoginActivity` — no redirect activity or manifest placeholders needed. The access token lives in the activity-scoped `MainMenuViewModel` (its `SavedStateHandle`, so it survives process death; never written to disk) and is passed to the Hitster/Duel ViewModels' constructors; it is null if the user skipped login, so check before Web API calls. Web API calls (OkHttp) are in `HitsterRepository` (`GET /v1/tracks/{id}` for name, artists and release year) and `DuelRepository` (`GET /v1/playlists/{id}/tracks`, paginated via `next`, plus the playlist name).
- Single activity (`MainActivity`) with Navigation Compose (`ui/MusikQuizApp.kt`, string routes). UI is **Jetpack Compose + Material 3**, no XML layouts: main menu (`ui/menu/`), Categories (`ui/categories/` + `data/CategoryRepository`), Duel (`ui/duel/` + `data/DuelRepository`), Hitster (`ui/hitster/` + `data/HitsterRepository`). Spotify link parsing is shared in `data/SpotifyLinks.kt`. Pattern per screen: a ViewModel (created per destination in `MusikQuizApp`) holds state (`StateFlow`) and sends one-off effects (play track, snackbar) through a `Channel`; a `*Route` composable wires them to a stateless `*Screen` with `@Preview`s; `MusikQuizApp` connects the Route to the shared `SpotifyPlayer`. New UI goes in Compose using `MusikQuizTheme` and strings in `strings.xml` (Swedish).
- Design (`ui/theme/`): always dark; one solid accent — the brand lavender (`primary`) — with no color gradients/fades (the user disliked them); gold (`Gold`) only for winners. `StageBackground` (dark `Stage` + one faint lavender glow from the top) is drawn once around the NavHost, so screens use transparent `Scaffold`s (with `contentColor = onBackground`, or text turns black) and top bars; main actions sit in a `BottomDock`. Fonts are variable TTFs in `res/font`: Bricolage Grotesque (display/headline/title) and Figtree (body/label), OFL licenses in `assets/licenses/`. Status/navigation bars are forced to light icons (`SystemBarStyle.dark`). The Categories tile colors are the board-game set (blue, pink, yellow, brown, green, orange) in that order — keep the hues.
- Icons are Material Symbols (Rounded) vector drawables `res/drawable/ic_ms_*.xml`, downloaded from github.com/google/material-design-icons (`symbols/android/<name>/materialsymbolsrounded/<name>_24px.xml`, with the `android:tint` line removed). Don't add `material-icons-extended` (frozen at 1.7.8 and very large).
- Game state survives leaving the screen or the app (incl. process death) via SharedPreferences: the Hitster card (`HitsterPrefs`/`current_card`), the Duel setup + game (`DuelPlayedSongsPrefs`/`current_game`, plus `playedSongs`) and the Categories answer bar (`CategoriesPrefs`/`now_playing`). Keep these keys stable.
- One Spotify App Remote connection for the whole app: `SpotifyPlayer` (`data/`), owned by `MainActivity` (disconnects in `onStop`, reconnects in `onStart`). Screens call `ensureConnected()` and read its `state` (`PlayerSnapshot`); don't call `SpotifyAppRemote.connect` anywhere else.
- Exceptions thrown inside OkHttp callbacks crash the app — wrap JSON parsing in try/catch.
- Hitster QR scanning is the Compose `QrScanner` (`ui/scanner/`): CameraX `LifecycleCameraController` + ML Kit barcode scanning (bundled model), flashlight toggle, and its own camera-permission request. It runs as an overlay on the Hitster screen.
- Unit tests (`app/src/test`, JUnit 4) cover the pure logic: link parsing, Duel ranking. `app/src/androidTest` is a template stub.

## Categories mode
- Categories are defined in `app/src/main/assets/categories.json`: `{name, fileName, keyColumn, valueColumn}`. Each `fileName` is an xlsx in `app/src/main/assets/`, read on-device with Apache POI (sheet 0, header row skipped).
- xlsx columns: 0 Artist, 1 Song Name, 2 Album Release Year (or Country for the countries set), 3 Spotify URL. Use `keyColumn: 3`; `valueColumn` is the answer column (0 = artist, 2 = country).
- Exactly 6 categories must be enabled at once (`REQUIRED_CATEGORY_COUNT` in `CategoriesViewModel`). Enabled categories and played songs are stored in SharedPreferences `CategoriesPrefs` / `PlayedSongsPrefs` (keys unchanged from the XML version — keep them so progress on the device survives).
- Adding a category: see the `/new-category` skill.

## Python tooling
- No requirements file; the createCards modules pip-install their own deps on import. Deps used: spotipy, pandas, openpyxl, qrcode, Pillow, reportlab, PyPDF2, matplotlib.
- Card pipeline: run from inside `createCards/` (all paths are relative): `cd createCards && python main.py`. Edit `playlist_url`, `category`, `version` in `main.py`. Steps 2–5 (QR codes, front, back, merged PDF) are commented out — uncomment as needed. Output goes to `createCards/<category>_<version>/`.
- `get_spotify_track_data.py` exits at import time if the env vars are missing.
- `world_playlist.py` (`spotify-create` etc.) uses SpotifyOAuth with redirect `http://localhost:8888/callback`; Spotify may reject `localhost` and require `http://127.0.0.1:8888/callback` (must match the dashboard).
- `hitster_year_corrector.py` / `music_database_corrector.py`: hardcoded song lists → CSV (`corrected_*.csv`, `correction_summary.csv`) written to the current directory. The flag column holds values like `"YES - Original from 1970"`, so match with `startswith("YES")`.

## Linting
- Kotlin: `gradlew.bat ktlintCheck` (`ktlintFormat` auto-fixes). Rules configured in `.editorconfig` (android_studio style).
- Python: `python -m ruff check .` (config in `ruff.toml`).
- Existing code predates the linters and has many violations (mostly wrapping/imports). Only fix lint in code you touch — don't mass-reformat unrelated files without asking.

## Repo notes
- `Music Quiz App/` (nested folder) contains only stale IDE files — not the project. Ignore it.
- Spotify app is in the Personal Tier: max 5 users, each added under User Management in the Spotify dashboard. Developer Terms/Policy update effective 2027-01-07.
