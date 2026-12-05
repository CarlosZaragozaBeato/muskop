# Offline TAB guitar preview

Muskop can synthesize a TAB resource as a study reference without network,
downloaded samples or changes to the session. The player appears in the shared
resource viewer, so it is available from Library and while a resource is open in
free or routine practice.

## MVP behavior

- Play, pause, replay and stop.
- In Listen, select a complete section, a single measure, or playback from a measure to the end of its section.
- Section BPM overrides document `baseBpm`; missing tempo uses 80 BPM.
- Whole, half, quarter, eighth and sixteenth durations determine note length.
- Empty events remain silent and keep their place in the timeline.
- Notes in one event sound together.
- Tuning is read low-to-high and string 1 remains the highest string. Common
  tuning names without octave infer the guitar register E2–E4; explicit octaves
  and accidentals are also accepted.
- Playback pauses when the app goes to the background or loses audio focus.
- Rendering and WAV writing happen outside the main thread. Playback uses
  `MediaPlayer` with a private temporary PCM file that is deleted on stop,
  replacement or disposal.
- A preview is limited to the first two minutes to bound memory; a measure can
  always be selected for a shorter check.

The sound uses deterministic Karplus–Strong plucked-string synthesis at 24 kHz.
It is a pitch/rhythm reference, not a sampled or human guitar performance. It
adds no audio assets to the APK.

## Data and practice boundaries

Preview never mutates the TAB, starts a timer or writes `practiceLog`. If the
user already has a running practice, that existing timer remains independent.
Stop the metronome before previewing when only the synthesized resource should
be heard.

The MVP does not play chord-only sections and does not approximate expressive
techniques. The current TAB contract says that a note has `bend`, `vibrato`,
`hammer`, `pull`, `slide`, `palmMute` or `harmonic`, but it does not provide bend
amount, technique duration or articulation curves. Those marks remain visible
in the score and the preview plays the written destination pitch.

Unknown durations fall back to one quarter-note beat for compatibility with
older incomplete content. Invalid strings, frets, tuning names and events are
ignored in audio without changing or deleting their source JSON.

## Validation

Pure tests cover standard tuning without octaves, simultaneous notes, rests,
durations, section tempo, measure selection, cancellation, scheduled synthesis
bounded PCM mixing and the WAV container. Device validation must cover speaker/headphones,
play/pause/stop/replay, audio interruption, backgrounding, long sections,
Library and active practice. Confirm that playback does not create a practice
entry and that the UI remains responsive while preparing two minutes of audio.
The previous static and streaming `AudioTrack` outputs both failed to prepare on
the owner's device; this implementation deliberately uses a different Android
playback path and must be revalidated there.
