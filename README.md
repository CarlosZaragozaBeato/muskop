# Muskop

**Your guitar practice — your data in your files.**

Muskop is a local-first Android app for guitar practice, especially fingerstyle.
The active implementation is **Kotlin + Jetpack Compose / Material 3** in
`muskop_android/`. It works offline without an account or backend. The older
React/Capacitor app in `muskop_front/` is a historical reference.

## Resume development

Start with the [engineering handoff](docs/HANDOFF.md) for the active branch, clean checkout, device checks and ownership. The [documentation map](docs/README.md) groups references by task.

## What works today

- Create, reopen, import and export a local `*.muskop.json` session.
- Library blocks, compact search/filter row, tablature reading and chord diagrams.
- Active/Paused/Completed resource views and High/Normal/Low priority. Library
  and free/routine resource pickers default to active resources, ordered by priority.
- One organizational block per newly saved or imported resource. Existing
  sessions with several tags remain readable and Library uses the first one.
- Move a resource to an existing or new block from its contextual menu without
  opening the tablature editor; an empty value removes the assignment.
- Settings resource management with counts, search, type/status filters, quick
  status changes and safe deletion to session trash with routine-link warnings.
- Import multiple TAB/THEORY resources from selected JSON files, a pasted array
  or a `muskopResources: 1` package, with review and a single append operation.
- Import `muskopExercisePack: 1` through the same atomic Library review while
  preserving skill, level and description as exercise metadata.
- Import generated tablature v2 by pasting JSON or choosing a file; preserve
  musical information and unknown fields. Read by block or as a full resource.
- Manual tablature editor for six-string 4/4 material, including PIMA,
  durations, explicit rests and common note techniques.
- PIMA beside each supplied note, a hide/show legend, high-contrast frets and
  spaced attacks across full reading, full screen and measure practice.
- Graphical rhythm cues above tablature attacks with compact fractions, explicit
  rests, connected hammer-on/pull-off/slide and dedicated bend, vibrato, palm
  mute and harmonic marks.
- Offline TAB guitar preview with plucked-string synthesis, section/measure
  selection, BPM-aware chords, rests, play/pause/stop controls and optional
  visual follow mode for the active measure.
- Routine editor, preparation screen, timed blocks, free practice, pause/resume
  and an independent metronome. Practice controls use a compact icon row and
  routine preparation does not start the timer.
- Import one `muskopRoutine: 1` JSON file or pasted draft, resolve existing
  resources by id or unique title, and review it in the normal editor before saving.
- Progress with practice time, recent activity, streak, goals and skill breakdown.
- Historical musical profile data is preserved on export. Learning status and mastery are reviewed per resource.
- A saved-practice summary for free, completed and partial routine practice:
  exact time, day totals, practiced resources and optional mastery assessment.
- Resource options open with learning status, organization and recorded practice.
- Optional manual mastery percentage (0–100%) in the same assessment dialog,
  independent of learning status, difficulty and recorded time.
- Recorded time and last practice per resource in guided/free practice, including
  resource selection while playing from memory and resumable attribution.
- Open Free practice directly from a resource with that resource selected. The
  timer remains stopped until Start or Continue is pressed.
- Keep the current timer and practice controls available while a tablature is
  open full screen in free or routine practice. Score zoom ranges from 50% to 200%.
- Offline guitar tuner from Home and active practice, with six
  saved presets, chromatic note, frequency, cents, tuning direction and
  microphone-permission recovery.
- Light and dark themes; English interface, user content kept in its own language.

A resource that **trains** `transition:a-minor_to_c-major` can prepare another
that **uses** it. The single organizational block tag is separate from those musical concepts.

## Your session is your data

The app saves one active session in private Android storage. Export from Settings
for backup or transfer. Importing a whole session **replaces the active document**;
it does not merge it with the current one. Export current work before importing
an older or externally amended copy.

The current session format is `muskopSession: 2`; v1 is migrated and future
session versions are rejected. Existing fields, ids, history and unknown JSON
are preserved. New resources/routines use UUID strings. The app does not require
an external database or cloud synchronization.

## Generate content with an external agent

Give the agent **[CONTENT_AGENT_CONTEXT.md](CONTENT_AGENT_CONTEXT.md)** and your
latest exported session, plus your goal and available practice time. That file
is self-contained: session interpretation, musical formats, shared concept ids,
personalization, examples and delivery modes are included.

| Delivery | Current Android entry point |
| --- | --- |
| Individual tablature v2 | Library → Add resource → Import generated tablature → Save |
| Multiple TAB/THEORY resources | Library → Import resources → choose files or review pasted JSON → Import |
| One routine | Routines → Import routine → review in the editor → Save routine |
| Several routines | A `muskopRoutines: 1` package → Routines → Import routine → review → Import routines |
| Resources and routines in a complete updated session | Settings → Import; preserves prior data only if the agent kept it in the returned document |
| Theory note | Native editor, Import resources, or inside a complete session |

Individual routines use `muskopRoutine: 1`, routine packages use
`muskopRoutines: 1`, and resource and exercise packages
version 1 support TAB/THEORY through Import resources. Resource time is
recorded explicitly from this version; older logs stay
unattributed. Manual learning status is independent of difficulty and practice time.

## Build and test

Use JDK 21, Android SDK API 36 and the project's Gradle wrapper:

```bash
cd muskop_android
JAVA_HOME=/usr/lib/jvm/java-21-openjdk ./gradlew :session-core:test
JAVA_HOME=/usr/lib/jvm/java-21-openjdk ./gradlew :app:assembleDebug
```

Set `sdk.dir` in an untracked `local.properties` if needed. The debug APK is
`muskop_android/app/build/outputs/apk/debug/app-debug.apk`; app id `com.muskop.app`.
Gradle 8.14.3 / AGP 8.13.0 / Kotlin 2.2.21 generate JVM 17 bytecode. Avoid the
system Gradle and newer JDKs unless performing an explicit toolchain migration.

## Source layout

```text
muskop_android/
  app/             Android UI, practice, Library, progress and session storage
  session-core/    Pure Kotlin JSON contract, immutable operations and tests
muskop_front/      Legacy React/Capacitor reference
files_images/      Brand assets
```

The Android theme uses cool neutral surfaces and amber accents. See the [design direction](docs/android/DESIGN_DIRECTION.md).
