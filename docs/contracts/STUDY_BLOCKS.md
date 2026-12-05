# Study blocks contract

**Referencia histórica de Study blocks.** El documento describe el contrato conservado en sesiones y la interfaz de etapas anteriores. La navegación actual y las instrucciones de generación están en [CONTENT_AGENT_CONTEXT.md](../../CONTENT_AGENT_CONTEXT.md).

Study blocks are persistent, ordered study plans stored in a Muskop session v2.
The first delivery implements the contract and mutations in `session-core`; the
Library interface is a separate delivery.

## Shape

```json
{
  "studyBlocks": [{
    "id": "stable-uuid",
    "title": "Fingerstyle levels",
    "kind": "levels",
    "description": "Optional",
    "status": "active",
    "createdAt": "ISO instant",
    "updatedAt": "ISO instant",
    "stages": [{
      "id": "stable-stage-uuid",
      "title": "Level 1",
      "order": 0,
      "status": "current",
      "notes": null,
      "items": [{
        "id": "stable-item-uuid",
        "resourceId": "resource-uuid",
        "role": "exercise",
        "status": "current",
        "addedAt": "ISO instant",
        "completedAt": null
      }]
    }]
  }]
}
```

- Block kind: `levels`, `song`, `custom`.
- Block status: `active`, `completed`, `archived`.
- Stage status: `planned`, `current`, `completed`.
- Item status: `planned`, `current`, `completed`, `skipped`.
- Array order is canonical; `stages[].order` is rewritten to match it.
- Block, stage and item ids are stable. New inputs may omit ids so the core
  generates UUIDs; edits must retain them.

## Ownership and deletion

Items reference Library resources; they never copy or own them. Removing an item
does not delete its resource. Deleting a resource leaves the item and the reader
marks `resourceAvailable = false`, allowing a future UI to replace or remove it.
Deleting a whole block archives its complete JSON in session trash with kind
`studyBlock`; resources and practice history remain unchanged.

Block/stage/item status is local to the plan. It never changes resource
Active/Hidden/Completed, learning status, mastery or practice targets.

## Mutations and compatibility

- `studyBlocks()` reads supported fields and reports missing resource references.
- `saveStudyBlock()` creates or replaces one full block, preserves unknown fields
  on retained identities, generates missing ids/timestamps and validates input.
- `updateStudyItemStatus()` changes one item and its completion timestamp.
- `deleteStudyBlock()` moves one complete block to trash.

Unknown session, block, stage and item fields are preserved. Older sessions with
no `studyBlocks` read as an empty list; newly created sessions contain an empty
array. Independent package import/export is intentionally out of scope.

## Practice navigation

An available item can open the existing Free practice flow with its resource
selected. Saving and closing the summary returns to the originating block and
scrolls to/highlights its stage. Leaving practice without saving clears that
navigation context. Time remains ordinary resource-attributed practice; opening
an item does not create another timer or automatically complete its status.
