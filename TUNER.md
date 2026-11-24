# Offline guitar tuner

Muskop includes a first native tuner available from Home and from the header of
an active free/routine practice. It opens as a full-screen dialog so the current
practice composition and timer are not recreated.

## MVP behavior

- Standard guitar tuning: E2, A2, D3, G3, B3, E4.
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
tries 44.1 kHz then 48 kHz, reads 4096 mono PCM samples and feeds a reusable
YIN-style detector. Five recent accepted frequencies are median-smoothed before
the UI conversion to note/cents. Silence, low amplitude and low-confidence
periods do not produce a note.

Opening the tuner starts the engine only after permission is granted. Closing
the dialog stops and releases `AudioRecord`, interrupts the worker and removes
pending UI callbacks. The dialog keeps an active practice underneath it; it does
not create another timer or practice entry. Stop the metronome while tuning to
avoid its clicks entering the microphone.

## Validation and limits

Unit tests synthesize E2, A2 and E4, reject silence/weak input and verify note,
cents and standard-string mapping. These tests do not establish real-device
accuracy. Device validation must cover all six strings, at least two microphones,
ambient noise, permission denial, app background/foreground and repeated open/
close cycles.

Alternative/saved tunings, tuning derived from an opened resource, calibration
away from A4=440 Hz and polyphonic detection are not part of this MVP.
