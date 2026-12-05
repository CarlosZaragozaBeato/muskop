# Musical profile contract

**Referencia histórica de Music profile.** El documento describe el contrato conservado en sesiones y la interfaz de etapas anteriores. La navegación actual y las instrucciones de generación están en [CONTENT_AGENT_CONTEXT.md](../../CONTENT_AGENT_CONTEXT.md).

The musical profile stores the user's explicit technical self-assessments. It
does not store calculated practice totals and never changes automatically when
practice is recorded.

## Session shape

```json
{
  "musicalProfile": {
    "version": 1,
    "areas": [{
      "id": "area:chord-changes",
      "label": "Chord changes",
      "conceptIds": ["transition:a-minor_to_c-major"],
      "assessments": [{
        "id": "a UUID",
        "score": 57,
        "confidence": "medium",
        "note": "Clean at 70 BPM",
        "assessedAt": "2026-11-22T10:00:00Z",
        "source": "self"
      }],
      "createdAt": "2026-11-01T10:00:00Z",
      "updatedAt": "2026-11-22T10:00:00Z"
    }]
  }
}
```

- Profile and area ids are stable; an area id uses `area:slug`.
- `score` is an explicit self-assessment from 0 to 100. Missing means not
  assessed; it must never be interpreted as zero.
- `confidence` is `low`, `medium` or `high` and qualifies the user's certainty,
  not an algorithmic probability.
- Every update appends an assessment. History is not overwritten, allowing the
  Progress screen and external agents to describe change over time.
- `conceptIds` connect an area to declared musical concepts. They do not imply
  that practicing one related resource improves the score.
- Practice time, active days, practiced resources and material difficulty are
  derived from `practiceLog` and resource metadata. They are evidence displayed
  separately and are not persisted as profile totals.
- Unknown fields in the profile, areas and existing history are preserved.

## Progress behavior

Progress offers starter areas for chord changes, rhythm, arpeggios, scales,
patterns, harmony, technique and repertoire. It combines them with saved profile
areas, calculates evidence once per session document and shows material
difficulty explicitly as material difficulty, never as personal level.

The overview average includes only areas with a manual assessment. Recording
practice, importing a difficult resource or completing a Study block cannot
change that average. A new assessment requires a deliberate Save action.

