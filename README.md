# VelRep

Android app (`cy.ionescu.velrep`) for logging strength workouts: exercise, date, sets, weight and reps,
with progress reports that can be exported as text or PDF.

Plain Java on the Android framework, with no third-party libraries. Data is stored in a private SQLite
database on the phone; the app requests no permissions and makes no network connections.

## What it does

**Log** (first tab)
- A week strip picks the day: tap a day, use the arrows to move a week, or tap the date to jump anywhere.
  A dot marks days that have a workout.
- Each exercise of the day is written the way lifters note it down: the weight once, then one box per
  set with its reps, e.g. `85 kg × [8][7][6][6]`.
- *Add exercise* opens the catalogue: search, filter by muscle group, or type a new name and add it on the spot.
- *Add again* chips give one-tap access to the exercises you do most (recent habits first).
- On the exercise screen: weight and reps with − / + buttons, *Add set*; tap a set to change or delete it.
  The previous session and your personal best are shown as a reference, the heaviest set ever carries a
  *PR* mark, and the form starts with your last values. Leave the weight empty for bodyweight exercises.
- Long-press an exercise to remove it from the day.

**History** (second tab)
- Every workout day, newest first. Tap to open it, long-press to delete it.

**Reports** (third tab)
- Period: 30 days / 3 / 6 / 12 months / all time.
- Totals (workouts, sets, reps, volume) and sets per muscle group.
- Per-exercise progress: where it stands now, how far it moved over the period, and a chart of max weight,
  estimated 1RM (Epley), session volume, max reps or total reps. Touch the chart to read a session's value;
  the sessions are listed below it.
- *Export report*: all exercises or only the selected one, as **PDF**, as a **text file**, or shared as text.

**Menu (⋮)**
- *Exercises*: rename, regroup, add or delete catalogue entries (168 exercises are built in).
- *Weight unit*: kg or lb. This changes the label only; logged numbers are not converted.
- *Weight step*: step of the − / + buttons.
- *Export all data (CSV)*: one line per set, for a spreadsheet or a backup.
- *Privacy*: what the app does with your data (nothing leaves the phone unless you export it).

## Design

Chalk-white page and gunmetal ink (inverted in the dark theme), ruled entries instead of cards. Plate yellow
is kept for what you act on (the main button, today, a personal record); blue is kept for measured data
(the chart and the bars). Numbers and screen titles are set in Anton, everything else in the system font.
Colours live in `res/values/colors.xml` and `res/values-night/colors.xml`, type styles in `res/values/styles.xml`.

Anton is bundled as `res/font/anton.ttf` under the SIL Open Font License 1.1; the licence text is in
`licenses/Anton-OFL.txt`.

## Build

Requirements: JDK 17 or newer and the Android SDK (platform 36). Versions used: Android Gradle plugin 9.0.1,
Gradle 9.1.0 (downloaded by the wrapper), compileSdk/targetSdk 36, minSdk 26 (Android 8.0).

**Android Studio** (Otter 3 Feature Drop 2025.2.3 or newer): *File > Open*, choose this folder, wait for the
sync, then *Run*. For a file you can copy to a phone: *Build > Generate App Bundles or APKs > Generate APKs*.

**Command line**

    ./gradlew assembleDebug        # Windows: gradlew.bat assembleDebug

The APK is written to `app/build/outputs/apk/debug/app-debug.apk`. Install it with
`adb install app/build/outputs/apk/debug/app-debug.apk`, or copy it to the phone and open it.
If Gradle cannot find the SDK, create `local.properties` with `sdk.dir=/path/to/Android/Sdk`.

**Without installing anything**: push this folder to a GitHub repository. The workflow in
`.github/workflows/build.yml` builds the debug APK; download it from the run's *Artifacts* on the Actions tab.

## Google Play

Google Play takes a signed Android App Bundle (`.aab`). The project targets API 36 (required for new apps
since 31 August 2026), asks for no permissions and has an adaptive icon.

### Unsigned bundle from GitHub, signed by you (recommended)

Every push runs `.github/workflows/build.yml`, which builds the release bundle **without** any key and
uploads it as the artifact `VelRep-unsigned-aab`. You sign it on your own computer, so the key never
leaves it.

1. Create your upload key once (keytool comes with the JDK and asks you to choose a password):

       keytool -genkeypair -v -keystore upload-keystore.jks -alias upload -keyalg RSA -keysize 2048 -validity 10000

   Keep this file and its password safe and backed up: every future update must be signed with it.
2. Download `VelRep-unsigned-aab` from the run on the Actions tab and unzip it (`app-release.aab`).
3. Sign it (jarsigner also comes with the JDK; it asks for the passwords):

       jarsigner -verbose -sigalg SHA256withRSA -digestalg SHA-256 -keystore upload-keystore.jks app-release.aab upload

4. Check the signature, then upload `app-release.aab` in Play Console:

       jarsigner -verify app-release.aab

Each upload to Google Play needs a higher `versionCode`: raise it in `app/build.gradle.kts`, push, and
use the bundle from that run.

### Other ways to get a signed bundle

- **Locally**: copy `keystore.properties.example` to `keystore.properties`, fill in the four values and run
  `./gradlew bundleRelease` (or `./gradlew bundleRelease -PversionCode=2 -PversionName=1.1`).
- **Android Studio**: *Build > Generate Signed App Bundle or APK > Android App Bundle*.
- **GitHub Actions with your key as secrets**: add the four `UPLOAD_*` secrets listed at the top of
  `.github/workflows/release.yml`, then run the *Release bundle (Google Play)* workflow.

Store listing texts, graphics and the answers for Play Console's forms are in `store/` (start with
`store/listing.md`). The privacy policy is `PRIVACY.md`, also published from `docs/` when GitHub Pages is on.

In Play Console, create the app, upload the `.aab` to a testing track, and complete *App content*: privacy
policy URL, Data safety form (this app collects and shares no data), Health apps declaration, content
rating, target audience and ads (none). The store listing needs a 512 x 512 icon, a 1024 x 500 feature
graphic, at least two screenshots, and a short and a full description.

A personal developer account created after 13 November 2023 must first run a closed test with at least
12 testers for 14 days before it can publish to production; organization accounts are not covered by that rule.

## Source layout

    app/src/main/java/cy/ionescu/velrep/
      MainActivity, LogPage, HistoryPage, ReportsPage    main screen and its three tabs
      LogExerciseActivity                                entering the sets of one exercise
      ExercisePickerActivity                             exercise catalogue
      Db, SeedExercises                                  SQLite storage and the built-in exercises
      Session, Metric, Period, Fmt                       calculations and formatting
      Present, SetRows                                   how sets are worded and laid out on screen
      ReportData, ReportText, ReportPdf, PdfExporter     report content, text and PDF output
      ChartRenderer, ChartView, Gfx, CanvasGfx           the progress chart (shared by screen and PDF)

To change the built-in exercise list, edit `SeedExercises.java` (it is applied when the database is first
created, so uninstall the app or clear its data to see the change).
