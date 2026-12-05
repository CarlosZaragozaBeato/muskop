# Mapa de documentación

Para continuar una entrega, empieza por el [relevo](HANDOFF.md). Las rutas de código que aparecen en los contratos se expresan desde la raíz del repositorio.

## Entrada para agentes

| Documento | Alcance |
| --- | --- |
| [AGENTS.md](../AGENTS.md) | Engineering rules and architecture for development agents |
| [CONTENT_AGENT_CONTEXT.md](../CONTENT_AGENT_CONTEXT.md) | Standalone context for a practice/content agent receiving a session |
| [AGENT_CONTEXT.md](../AGENT_CONTEXT.md) | Individual tablature format and explicitly marked legacy formats |
| [muskop_android/README.md](../muskop_android/README.md) | Native structure and build instructions |

## Contratos de contenido y sesión

| Documento | Alcance |
| --- | --- |
| [RESOURCE_METADATA.md](contracts/RESOURCE_METADATA.md) | Musical metadata v1 and exact connection semantics |
| [RESOURCE_IMPORT.md](contracts/RESOURCE_IMPORT.md) | Multiple JSON files, resource packages, validation and append behavior |
| [ROUTINE_IMPORT.md](contracts/ROUTINE_IMPORT.md) | Standalone/package routine validation, resource matching and atomic import |
| [RESOURCE_LEARNING.md](contracts/RESOURCE_LEARNING.md) | Personal learning status and persistence contract |
| [RESOURCE_ORGANIZATION.md](contracts/RESOURCE_ORGANIZATION.md) | Hide/complete resources, recover them and prioritize selection |
| [RESOURCE_PRACTICE.md](contracts/RESOURCE_PRACTICE.md) | Resource time, last practice, checkpoints and idempotent recording |
| [PRACTICE_REVIEW.md](contracts/PRACTICE_REVIEW.md) | End-of-practice summary, day totals, save retry and manual assessment |
| [RESOURCE_STUDY_PATH.md](contracts/RESOURCE_STUDY_PATH.md) | Historical study-path contract and preparation rules for content agents |
| [STUDY_BLOCKS.md](contracts/STUDY_BLOCKS.md) | Persistent ordered study-plan contract, states and ownership rules |
| [MUSICAL_PROFILE.md](contracts/MUSICAL_PROFILE.md) | Contrato histórico del perfil musical conservado en sesión |

## Android y diseño

| Documento | Alcance |
| --- | --- |
| [TUNER.md](android/TUNER.md) | Offline microphone tuner, lifecycle, privacy, algorithm and validation limits |
| [DESIGN_DIRECTION.md](android/DESIGN_DIRECTION.md) | Agreed visual baseline and remaining design proposals |
| [TAB_READING.md](android/TAB_READING.md) | PIMA, contrast and dense-measure reading behavior |
| [TAB_AUDIO_PREVIEW.md](android/TAB_AUDIO_PREVIEW.md) | Offline TAB synthesis, transport, data boundaries and audio limitations |

## Planificación e histórico

| Documento | Alcance |
| --- | --- |
| [ROADMAP.md](planning/ROADMAP.md) | Current status followed by historical decisions |
| [CONSOLIDATION_PLAN.md](planning/CONSOLIDATION_PLAN.md) | Deferred stabilization checklist and release criteria |
| [FUTURE_FEATURE_AUDIT.md](planning/FUTURE_FEATURE_AUDIT.md) | Recommended implementation order, dependencies and risks for future features |
