# SkinLog

An offline-first skincare tracker for Android 12+ (tested target: Galaxy A21s, 720p).
Kotlin, Jetpack Compose, MVVM, Room.

## Features
Home dashboard, skin profiles, morning/evening routines, products, ingredient database,
overlap detection, journal with breakout and irritation scores, progress photos with comparison,
usage history, reaction analysis, rule-based recommendations, search, charts, optional Supabase
community, privacy settings, light and dark themes.

SkinLog is not a medical device. Its analysis shows associations in your own records, not causes.

## Get the APK
Every push runs `.github/workflows/android.yml`. Open **Actions**, pick the latest green run and
download the **SkinLog-debug-apk** artifact, unzip it and install `app-debug.apk`.

## Build locally
JDK 17 and Android SDK 35:

    ./gradlew testDebugUnitTest assembleDebug

## Optional: Supabase community
1. Create a Supabase project.
2. Run `supabase/migrations/0001_community.sql` in the SQL editor.
3. Enable Email sign-in under Authentication.
4. Provide the project URL and **anon/publishable** key (never the service_role key):
   - GitHub: Settings > Secrets and variables > Actions, add `SUPABASE_URL` and `SUPABASE_ANON_KEY`.
   - Local: add the same two names to `local.properties`.
5. Rebuild, then enable Community in the app's Settings.

Without these, the app builds and runs, and the Community screen says it is not configured.
If you open the community to the public, plan for moderation (reports are stored in `post_reports`).

## Online product search
Off by default. When enabled in Settings, your search text is sent to
[Open Beauty Facts](https://world.openbeautyfacts.org) (data under ODbL). No key is needed.

## Structure

    app/src/main/java/com/skinlog/app/
      domain/   pure Kotlin rules: ingredients, overlap, reactions, recommendations
      data/     Room, repository, photos, settings, network
      ui/       theme, components, ViewModels, screens, navigation

## Privacy
Data stays in app-private storage and Android backup is disabled. Photos are re-encoded on import,
which removes location metadata. Uninstalling deletes everything, so export first.
The export is JSON for your records; there is no import yet.

The database is not additionally encrypted beyond Android's device encryption.

## Debug builds and updates
Each CI runner creates its own debug signing key, so a newer CI APK cannot be installed over an
older one. Uninstalling removes your data. Before relying on the app long term, set up your own
signing key (keep it out of the repository).

## License
MIT
