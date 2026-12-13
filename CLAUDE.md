# CLAUDE.md

This file provides guidance to Claude Code (claude.ai/code) when working with code in this repository.

Two parts: an Android app (`app/`, Kotlin, single Gradle module) that plays Spotify tracks for quiz games, and Python tooling (`createCards/` + root scripts) that builds song data and printable Hitster-style QR cards.

## Credentials — never commit them
- Python scripts read `SPOTIPY_CLIENT_ID` / `SPOTIPY_CLIENT_SECRET` (and `SPOTIPY_REDIRECT_URI`) from environment variables. Never hardcode a client secret or token; a leaked secret had to be rotated.
- spotipy token caches (`.cache`, `.cache-*`), `.env` and `__pycache__/` are gitignored — keep it that way.
- The Spotify client ID in the Kotlin code is public (not a secret). It is duplicated as a constant in `MainActivity`, `HitsterActivity`, `CategoriesActivity` and `DuelActivity` — change all four together.

## Android app
- Build: `gradlew.bat assembleDebug` / `installDebug`. Needs JDK 17 (Android Studio's bundled JBR).
- The Spotify App Remote SDK is a local file with an absolute path: `D:/android-sdk/app-remote-lib/spotify-app-remote-release-0.8.0.aar` (`app/build.gradle.kts`). The build fails on any machine without it.
- Playback goes through App Remote, so the Spotify app must be installed and logged in on the device; it cannot be verified from the command line.
- Auth: `MainActivity` uses the Spotify auth library with response type `TOKEN`, scope `streaming`, redirect `musikquiz://callback` (the one registered in the Spotify dashboard). Auth 1.2.6 returns the result via its own `LoginActivity` (`onActivityResult`) — no redirect activity or manifest placeholders needed. The access token is passed to other activities as Intent extra `"ACCESS_TOKEN"` and is not persisted; it is null if the user skipped login, so check before Web API calls. Web API calls (OkHttp) are in `HitsterActivity` (`GET /v1/tracks/{id}` for release year) and `DuelActivity` (`GET /v1/playlists/{id}/tracks`, paginated via `next`).
- UI is XML layouts + `findViewById`. Compose is enabled in Gradle and `ui/theme/` exists but is unused — don't add Compose code without asking.
- Each activity opens its own `SpotifyAppRemote.connect` and must disconnect it when done (there is no shared connection/service).
- Exceptions thrown inside OkHttp callbacks crash the app — wrap JSON parsing in try/catch.
- Hitster QR scanning (ZXing, incl. flashlight toggle) lives in `ScannerActivity`.
- Tests under `app/src/test` and `app/src/androidTest` are template stubs only.

## Categories mode
- Categories are defined in `app/src/main/assets/categories.json`: `{name, fileName, keyColumn, valueColumn}`. Each `fileName` is an xlsx in `app/src/main/assets/`, read on-device with Apache POI (sheet 0, header row skipped).
- xlsx columns: 0 Artist, 1 Song Name, 2 Album Release Year (or Country for the countries set), 3 Spotify URL. Use `keyColumn: 3`; `valueColumn` is the answer column (0 = artist, 2 = country).
- Exactly 6 categories must be enabled at once (`REQUIRED_CATEGORY_COUNT` in `CategoriesActivity`).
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
