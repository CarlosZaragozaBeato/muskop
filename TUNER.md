# Offline guitar tuner

Muskop includes a first native tuner available from Home and from the header of
an active free/routine practice. It opens as a full-screen dialog so the current
practice composition and timer are not recreated.

## Current behavior

- Six selectable tunings: Standard, Drop D, Half step down, D standard, Open G
  and Open D. The selected preset is saved in the exportable session under
  `settings.tunerTuningId` and remains active when the tuner is reopened.
- A compatible six-string TAB resource shows **Tune to this resource** in its
  header. The tuner starts with the resource's declared low-to-high tuning,
  infers conventional guitar octaves when omitted and does not overwrite the
  saved global preset.
- Monophonic microphone analysis from 70 to 1200 Hz.
- Detected chromatic note, octave, frequency and deviation in cents.
- Clear Tune up, Tune down and In tune guidance (±5 cents).
- Standard-string highlight when the detected note matches an open string.
- Weak/unstable signal state and microphone initialization errors.
- Permission requested only when opening the tuner, with retry and app-settings
  recovery after denial.
- Audio is processed in memory, never recorded, persisted or added to practice.

The microphone is optional hardware in the manifest, so devices without one can
still install Muskop and receive a useful unavailable state.

## Engine and lifecycle

`TunerAudioEngine` owns `AudioRecord` on a dedicated audio-priority thread. It
tries 44.1 kHz then 48 kHz and feeds a reusable YIN-style detector with 4096
mono PCM samples and 50% overlapping windows. Five recent accepted frequencies
are median-smoothed before the UI conversion to note/cents. The detector accepts
the quieter periodic tail of a guitar string while still rejecting silence and
low-confidence input.

If a valid reading is briefly lost, `PitchSignalTracker` preserves it for at
most 1.2 seconds and the UI explicitly labels it `Signal fading…`. This avoids
the previous immediate disappearance without presenting the retained value as
a live detection. After the deadline the tuner returns to `Signal unclear`.

Opening the tuner starts the engine only after permission is granted. Closing
the dialog stops and releases `AudioRecord`, interrupts the worker and removes
pending UI callbacks. The dialog keeps an active practice underneath it; it does
not create another timer or practice entry. Stop the metronome while tuning to
avoid its clicks entering the microphone.

## Validation and limits

Unit tests synthesize E2, A2 and E4, accept a quiet periodic sustain, reject
silence/very weak input, verify note/cents and standard-string mapping, and
check that a missing reading is retained briefly then expires. These tests do
not establish real-device accuracy. Device validation must cover all six
strings, attack and sustain, at least two microphones, ambient noise, permission
denial, app background/foreground and repeated open/close cycles.

The owner validated the sustain correction on a real device on 2026-11-25 and
confirmed that the signal now remains usable to complete a tuning. This is a
functional acceptance check, not the full multi-device matrix above.

Arbitrary user-created global presets, resource tunings other than six strings,
calibration away from A4=440 Hz and polyphonic detection are not implemented.
An absent or unsupported saved preset safely falls back to Standard without
rewriting the original session until the user chooses another preset. A resource
with missing, mixed-octave or invalid tuning data does not show the contextual
tuner action.
