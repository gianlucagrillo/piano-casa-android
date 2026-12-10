# AGENTS.md

Rules for any AI coding agent working on the **Rhythm Android app** (this repository).

## What this is

This repository is only a thin native shell. The real app is the web page in
[piano-casa](https://github.com/gianlucagrillo/piano-casa). Read its `AGENTS.md` and
`DESIGN_SYSTEM.md` first. Most changes belong there, not here.

This app adds:

- a full-screen WebView that loads `https://gianlucagrillo.github.io/piano-casa/?app=android`;
- the `AndroidHaptics` JavaScript bridge (`ramp`, `hit(1|2|3)`, `tick`, `cancel`, and `appVersion()`,
  the installed build, used by the page to offer updates);
- links outside the page (the APK, GitHub) open in the browser, which downloads the update;
- block notifications (`BlockScheduler.kt`);
- the `pianocasa://connect#TOKEN` deep link, which passes the sync token from Chrome to the app.

## Files

| File | Role |
|---|---|
| `app/src/main/java/.../MainActivity.kt` | WebView, full screen, haptics bridge, deep link, reload on resume |
| `app/src/main/java/.../BlockScheduler.kt` | Exact alarms and notifications |
| `app/src/main/res/values/themes.xml` | Window colour `#04201A` (must match the web app) |
| `app/build.gradle.kts` | App id, SDK levels, signing |
| `.github/workflows/build.yml` | Builds and publishes the APK |

## Rules

1. **Do not change the application id** `it.gianlucagrillo.pianocasa` or the signing key alias.
   Phones could no longer update the installed app.
2. Block notification times must match `blockStartHour()` in the web app:
   - 10:00 on Saturday ("weekend");
   - 18:00 every day ("evening").

   If one side changes, change the other. Sleep-plan reminders run at fixed times instead
   (4 Dec 2026): 07:30 wake-up and weigh-in ("morning"; the morning block itself appears at
   07:00), 21:00 melatonin and mental dump ("melatonin"; 20:30 until 10 Dec 2026), 22:15 wind-down ("winddown"; the
   `notte` block appears at 22:00).
3. Keep exact alarms (`setExactAndAllowWhileIdle`). Reschedule after boot, app update, time
   change and on every resume, because inexact alarms arrive late or never.
4. Notification texts are in English and short.
5. Never commit the keystore or passwords. They come from the `KEYSTORE_B64` and
   `KEYSTORE_PASSWORD` repository secrets.
6. This repository is public, so no personal data or tokens go in it.

## Build and release

- Every push to `main` runs GitHub Actions:
  - it builds a signed release APK;
  - `versionCode` is the run number and `versionName` is `1.<run number>`;
  - it replaces the `latest` release with `piano-casa.apk`.
- Install link: https://github.com/gianlucagrillo/piano-casa-android/releases/latest/download/piano-casa.apk
- There is no local build setup. Check the Actions run after pushing.

## Git

- Commit as `Gianluca Grillo <gianlucagrillo@users.noreply.github.com>` and add the trailer
  `Co-authored-by: Copilot <223556219+Copilot@users.noreply.github.com>`.
- Push with the `gianlucagrillo` account (`gh auth switch -u gianlucagrillo`), then switch back.
- Code comments are in Italian, as in the existing code.
