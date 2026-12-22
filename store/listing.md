# VelRep: Google Play store listing

Everything Play Console asks for, in the order it asks. Texts are ready to paste; the limits Play
enforces are noted next to each one.

## Main store listing (Grow users > Store presence > Main store listing)

**App name** (max 30 characters)

    VelRep: Gym Log & Lift Tracker

**Short description** (max 80 characters)

    Log sets, reps and weights in seconds and watch every lift go up. No account.

**Full description** (max 4000 characters)

    VelRep is a simple, fast workout log for the gym. Pick an exercise, enter the weight and the reps, tap Add set. That's it.

    YOUR WORKOUT, THE WAY YOU WRITE IT
    Each exercise is shown the way lifters note it down: the weight once, then one box per set with its reps. 85 kg × 8 7 6 6. One look and you know what you did.

    LAST TIME IS RIGHT THERE
    When you open an exercise, VelRep shows what you did the previous time and your personal best. The form starts with your last weight and reps, so most sets take a single tap. Your heaviest set ever gets a PR mark, and every set shows its estimated one-rep max.

    168 EXERCISES BUILT IN
    Barbell, dumbbell, cable, machine and bodyweight exercises for every muscle group. Search, filter by muscle, or type a name that isn't there and add it on the spot. The exercises you do most are always one tap away.

    SEE YOUR PROGRESS
    • Totals for the last 30 days, 3, 6 or 12 months, or all time: workouts, sets, reps and volume
    • Sets per muscle group, so you see what you train and what you skip
    • A progress chart for every exercise: max weight, estimated 1RM, session volume, max reps or total reps
    • How much each lift moved over the period, and your bests

    REPORTS AND EXPORT
    Save a progress report as a PDF or a text file, share it as text, or export your whole log as a CSV file for a spreadsheet or a backup.

    YOUR DATA STAYS ON YOUR PHONE
    No account, no sign-in, no internet access, no ads, no tracking. VelRep requests no permissions. Your log is stored only on your device and leaves it only when you export or share it yourself.

    ALSO
    • A week strip to move between days, with a dot on every day you trained
    • History of every workout day
    • kg or lb
    • Adjustable step for the + and − weight buttons
    • Light and dark theme, following your phone
    • Bodyweight exercises: leave the weight empty

**Release notes for version 1.0** (max 500 characters)

    First release of VelRep: log sets, reps and weights, 168 built-in exercises, progress charts and reports, PDF, text and CSV export. No account, no ads, data stays on your phone.

**Graphics**

| Field | File |
|---|---|
| App icon | `icon-512.png` (512 × 512, 32-bit PNG) |
| Feature graphic | `feature-graphic.png` (1024 × 500, PNG) |
| Phone screenshots | `phone-screenshots/1-log.png` … `7-dark.png` (1080 × 1920, PNG), in this order |

Tablet screenshots and a video are optional; leave them empty.

## Store settings (Grow users > Store presence > Store settings)

- **App or game:** App
- **Category:** Health & Fitness
- **Tags:** Workout tracker, Gym, Weightlifting (pick from Play's list; the closest available ones)
- **Contact email:** required by Play and shown publicly. Use a separate address made only for the
  app (for example a new Gmail), not your personal or company one.
- **Website:** https://github.com/Dilvish5/VelRep/issues (optional; users can ask questions there instead of by email)

## App content (Policy > App content)

**Privacy policy URL**

- With GitHub Pages turned on (Settings > Pages > Source: Deploy from a branch, `main`, folder `/docs`):
  `https://dilvish5.github.io/VelRep/privacy.html`
- Without it, this page also works: `https://github.com/Dilvish5/VelRep/blob/main/PRIVACY.md`

**App access:** All functionality is available without special access (no login).

**Ads:** No, the app does not contain ads.

**Content rating questionnaire**

- Category: All Other App Types
- Every question (violence, sexuality, language, controlled substances, gambling, user interaction,
  sharing location, digital purchases): **No**
- Expected result: Everyone / PEGI 3 / USK 0

**Target audience and content:** 18 and over (or 13+; avoid any age group under 13, which brings the
Families policy into play). The app is not designed to appeal to children.

**News app:** No.

**Data safety**

- Does your app collect or share any of the required user data types? **No**
  (Data stays on the device, the app has no network access, and exports happen only when the user
  chooses a destination. Data saved by Android's own device backup is handled by the system, not
  collected by the app.)
- Is all of the user data collected by your app encrypted in transit? Not applicable when nothing is
  collected; Play skips the remaining questions after "No".
- Do you provide a way for users to request that their data be deleted? Not applicable; users delete
  their data in the app or by clearing its storage.

**Health apps declaration:** select **Activity and fitness** (the app logs workouts). Tick nothing that
involves medical, clinical, health records, or Health Connect data.

**Government apps:** No. **Financial features:** None.

## Release

1. Testing > Closed testing: create a track, upload the signed `app-release.aab`, add the release notes.
2. Personal developer accounts created after 13 November 2023 need at least 12 testers opted in for 14
   days before applying for production access.
3. Every new upload needs a higher `versionCode` in `app/build.gradle.kts`.
