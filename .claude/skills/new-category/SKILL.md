---
name: new-category
description: Add a new quiz category (or a new version of one) to the MusikQuiz app from a Spotify playlist — fetch track data with the createCards pipeline, copy the xlsx into the app's assets, and register it in categories.json. Optionally generate printable Hitster cards. Use when the user wants a new category, playlist, or card set.
disable-model-invocation: true
---

Add a category from a Spotify playlist. Arguments: $ARGUMENTS (expected: playlist URL, category name, version — ask for any that are missing, plus the display name shown in the app and whether printable cards are wanted).

## 1. Check prerequisites
- `SPOTIPY_CLIENT_ID` and `SPOTIPY_CLIENT_SECRET` must be set. On Windows, values set with `setx` only reach new terminals; in an existing shell, load them from the user environment (`[Environment]::GetEnvironmentVariable('SPOTIPY_CLIENT_SECRET','User')`). Never print or hardcode the secret.
- Check `createCards/<category>_<version>/` doesn't already exist, and the name/version isn't already used in `app/src/main/assets/` — if it does, ask before overwriting.

## 2. Fetch track data
- In `createCards/main.py`, set `playlist_url`, `category` (lowercase, underscores, e.g. `hip_hop`) and `version` (e.g. `v0`).
- Leave only step 1 active unless the user wants cards (then also uncomment steps 2–5).
- Run from inside `createCards/`: `cd createCards && python main.py`.
- Output: `createCards/<category>_<version>/hitster_data_<category>_<version>.xlsx` with columns Artist, Song Name, Album Release Year, URL.
- Report the track count and spot-check: no empty rows, URLs start with `https://open.spotify.com/track/`, years look plausible (compilation/remaster dates are common — mention suspicious ones, e.g. many tracks with the same recent year).
- Afterwards, revert `main.py` changes only if the user wants it left as it was.

## 3. Add to the app
- Copy the xlsx into `app/src/main/assets/` (same file name).
- Append an entry to `app/src/main/assets/categories.json`:
  `{ "name": "<display name>", "fileName": "hitster_data_<category>_<version>.xlsx", "keyColumn": 3, "valueColumn": 0 }`
  `keyColumn` is always 3 (Spotify URL). `valueColumn` is the answer shown: 0 = artist (default); 2 if column 2 holds the answer (e.g. country in the countries set). Ask if unclear.
- If replacing an older version of the same category, update that entry's `fileName` instead of adding a duplicate, and ask whether to delete the old xlsx from assets.
- Validate the JSON parses.

## 4. Verify
- Build: `gradlew.bat assembleDebug`.
- Tell the user to install on their phone, open Categories → Manage categories, enable the new one (exactly 6 must be enabled), and play a song to check the answer shows correctly.

## 5. Wrap up
- Summarize files added/changed. Do not commit or push without asking. Card PDFs (if generated) are in `createCards/<category>_<version>/Merged_hitster_<category>_PDFs_<version>/`.
