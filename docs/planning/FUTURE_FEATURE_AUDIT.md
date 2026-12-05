# Auditoría de funcionalidades futuras

**Archivo de planificación anterior.** Para las prioridades actuales de estabilidad consulta [CONSOLIDATION_PLAN.md](CONSOLIDATION_PLAN.md). Para generar material consulta [CONTENT_AGENT_CONTEXT.md](../../CONTENT_AGENT_CONTEXT.md).

Estado: **funcionalidades planificadas implementadas; validación en curso**.
Revisión original realizada el 2026-11-21
sobre la rama `feat/android-native-migration`, con `f78d9e0` como último commit
observado. Antes de empezar una feature hay que comprobar de nuevo rama, estado
Git y documentación vigente.

Validación de esta auditoría: `git diff --check` correcto. El intento de ejecutar
`JAVA_HOME=/usr/lib/jvm/java-21-openjdk ./gradlew :session-core:test
:app:assembleDebug` no llegó a iniciar Gradle porque el entorno restringido no
puede crear el archivo `.lck` dentro de `~/.gradle`. Quedan pendientes la build,
los tests y la comprobación en dispositivo indicados en el plan de consolidación.

## Conclusión

La secuencia recomendada es consolidar primero la versión instalada, mejorar
después el recorrido diario de práctica y construir a continuación Study blocks
como nueva estructura central. El perfil de nivel 0–100 debe llegar después:
necesita datos de práctica y etapas con significado estable para no convertir
minutos acumulados en una falsa medida de dominio.

El afinador es independiente del contrato de sesión y se puede desarrollar en
paralelo una vez fijada la versión base. Requiere una rama propia por el trabajo
de audio, permisos y pruebas en dispositivos reales.

La preescucha de tablaturas con timbre de guitarra es otra vía de audio, pero
no debe compartir responsabilidades con el afinador: consume eventos TAB v2 y
programa sonido, mientras el afinador analiza micrófono. Su MVP debe reproducir
offline notas, acordes, silencios, duraciones y tempo con transporte básico. La
elección entre muestras y síntesis requiere un prototipo de latencia, tamaño del
APK y naturalidad; no registrará práctica ni simulará técnicas no soportadas.

## Estado técnico que condiciona el plan

- La sesión v2 ya conserva recursos, rutinas, historial, campos desconocidos y
  práctica pendiente. `session-core` es el único lugar donde deben vivir las
  mutaciones del documento.
- Cada recurso puede declarar conceptos musicales y dificultad 1–5, además de
  estado de aprendizaje, dominio manual, organización y prioridad.
- El historial guarda tiempo real por habilidad y por recurso. Los datos
  antiguos sin atribución no se reconstruyen.
- Progress mide tiempo, actividad, objetivos y habilidades. No existe todavía
  un historial de evaluaciones técnicas ni una puntuación personal por concepto.
- Study path es una vista derivada para un recurso concreto. No guarda orden,
  etapas, selección del usuario o progreso, por lo que no sustituye a Study
  blocks.
- El borrado actual mueve el recurso a `trash` y elimina su vínculo en las
  rutinas. Study blocks necesitará una política explícita para no perder su
  recorrido ni su historial cuando falte un recurso.
- La navegación inferior ya tiene cinco destinos. Study blocks encaja mejor
  como una sección de Library que como un sexto destino permanente.

## Propuesta para Study blocks

Un Study block es un plan persistente que agrupa material con intención y orden.
Debe cubrir al menos tres tipos: recorrido por niveles, canción y plan libre.

Modelo inicial recomendado dentro de la sesión:

```text
studyBlocks[]
  id, title, kind, description, status, createdAt, updatedAt
  stages[]
    id, title, order, status, notes
    items[]
      id, resourceId, role, status, addedAt, completedAt
```

Decisiones que deben mantenerse:

- `kind`: `levels`, `song` o `custom`; sirve para presentación y no cambia las
  reglas de persistencia.
- El bloque, cada etapa y cada elemento tienen ids estables. Reordenar no crea
  ids nuevos ni rompe el progreso.
- El estado del elemento dentro del bloque (`planned`, `current`, `completed`,
  `skipped`) es distinto de `resources[].organization.status`. Completar un
  nivel no marca el recurso global como Completed.
- Un recurso puede aparecer en varios bloques. El bloque guarda referencias,
  no copias del contenido musical.
- Retirar una referencia del bloque no elimina el recurso. Si el recurso se
  borra de Library, el bloque conserva una entrada visible como no disponible y
  permite sustituirla o retirarla de forma explícita.
- La primera entrega debe importar y exportar Study blocks únicamente como
  parte de la sesión completa. Los paquetes independientes pueden añadirse
  después de estabilizar el contrato.
- Los agentes solo podrán crear o modificar bloques cuando el contrato se haya
  añadido a `CONTENT_AGENT_CONTEXT.md`; deben conservar ids, estados y progreso
  que ya existan.

## Orden recomendado

| Prioridad | Entrega | Motivo y dependencias |
| --- | --- | --- |
| P0 | Cerrar `CONSOLIDATION_PLAN.md` y fijar versión estable | Protege la sesión real y ofrece una base conocida para comparar regresiones. Ninguna nueva estructura de datos debería precederlo. |
| P1 | Acceso directo Resource → Free practice, controles de práctica en pantalla completa y menor zoom | Mejoras pequeñas o medias sobre el flujo usado cada día. Deben compartir el temporizador existente y no crear otro estado de práctica. |
| P2 | Study blocks: contrato y operaciones de `session-core` | Añadir lectura, creación, edición, reordenación, estados, preservación de campos y tratamiento de referencias ausentes, con pruebas del JSON antes de crear la UI. |
| P3 | Study blocks en Library | Lista, detalle, editor de etapas y recursos, progreso explícito y estados vacíos. Reutilizar selectores y metadatos existentes. |
| P4 | Integración de práctica y metas por recurso | Abrir un elemento del bloque en práctica, volver al bloque correcto y mostrar minutos reales frente a una meta. Registrar la identidad del bloque/etapa en nuevas prácticas sin romper registros anteriores. |
| P5 | Perfil musical 0–100 y contexto para agentes | Derivar actividad y tendencias por conceptos a partir de datos ya fiables; guardar evaluaciones manuales con historial y confianza. No subir nivel solo por tiempo o dificultad. |
| P6 | Gestión de recursos desde Settings | Filtros y acciones en lote por tipo/estado. Antes del borrado rápido debe existir recuperación clara desde `trash` y advertencia de vínculos con rutinas y Study blocks. |
| P7 | Borrador de rutina desde Study path e importadores de planes | Aprovecha el contrato estable de Study blocks y evita crear un segundo formato incompatible para recorridos generados. |
| P8 | Notación avanzada y otras ampliaciones del motor | Alto esfuerzo visual y musical; conviene abordarlo por técnicas concretas y fixtures reales después del flujo de estudio. |
| P9 | Revisión final de diseño y rendimiento | Optimizar recomposiciones, agregaciones, listas, memoria y apertura sobre la sesión real; toda mejora visual debe conservar o mejorar la fluidez medida. |

La primera entrega de P8 para notación gráfica está implementada en
`feat/tab-graphical-notation`: cinco duraciones/silencios y siete técnicas sobre
la proyección compartida. Quedan fuera ligaduras, puntillos, tresillos, cantidad
de bend y duración de técnica porque el contrato actual no contiene esos datos.

### Vía paralela: afinador

El afinador puede arrancar después de P0 en una rama separada. El MVP debe
detectar una nota monofónica, frecuencia y desviación en cents, funcionar sin
red, solicitar micrófono al abrirse y soportar afinación estándar. Afinaciones
alternativas y lectura de la afinación del recurso pertenecen a una segunda
entrega. Su validación necesita al menos dos dispositivos o micrófonos, ruido
ambiente, las seis cuerdas, permiso denegado, pausa y retorno desde segundo plano.

El MVP estándar está implementado en `feat/tuner-mvp`: acceso desde Home y
práctica, permiso bajo demanda, análisis offline, frecuencia/nota/cents y estados
de error. Sigue pendiente la matriz manual anterior y una segunda fase para
afinaciones alternativas o derivadas del recurso.

La primera prueba real detecta una regresión prioritaria de usabilidad: durante
el sustain de una cuerda la lectura desaparece demasiado pronto. Antes de añadir
afinaciones alternativas hay que estabilizar el seguimiento con ventanas
solapadas, umbrales adaptados, suavizado y retención visual limitada, comprobando
que esta última no muestre indefinidamente una frecuencia ya ausente.

La corrección quedó validada por el propietario el 2026-11-25: el afinador ya
mantiene una señal suficiente para completar una afinación. Sigue pendiente la
matriz ampliada con todas las cuerdas, ruido y un segundo micrófono/dispositivo.

La siguiente fase incorpora seis presets seleccionables y guarda su id en
`settings.tunerTuningId`: Standard, Drop D, Half step down, D standard, Open G
y Open D. El cambio de preset reinicia únicamente el análisis del micrófono y
adapta las seis cuerdas objetivo. La derivación desde una tablatura de seis
cuerdas está implementada desde Library y no reemplaza el preset guardado. Los
presets globales completamente personalizados quedan fuera del alcance acordado.

### Vía paralela: preescucha de guitarra

Crear `feat/tab-guitar-preview` después de estabilizar la notación rítmica. El
primer prototipo debe comparar un banco de muestras pequeño con síntesis de
cuerda pulsada, medir latencia y APK, y reproducir una sección TAB con su BPM.
Play/pause/stop, audio focus, interrupciones y segundo plano son obligatorios;
loop, cambio de tempo y técnicas expresivas pertenecen a entregas posteriores.

Los dos intentos de salida con AudioTrack fallaron en el dispositivo aunque el
plan y el PCM eran correctos. La implementación final conserva la síntesis
Karplus–Strong offline, transporte, selección sección/compás y límite de dos
minutos, pero escribe un WAV PCM efímero y lo reproduce mediante MediaPlayer.
Quedan pendientes la validación auditiva real y futuras técnicas expresivas,
loop/cambio de tempo y reproducción de secciones solo de acordes.

## Cómo medir el progreso sin engañar

El futuro panel puede mostrar por área musical:

- minutos y días activos recientes;
- recursos y etapas practicados;
- dificultad del material, siempre identificada como dificultad del recurso;
- valoración manual actual e historial de valoraciones;
- tendencia y fecha de la última evidencia;
- confianza de la estimación según cantidad y calidad de datos.

La actividad puede actualizarse automáticamente. El nivel técnico debe basarse
en confirmaciones del usuario o pruebas explícitas —por ejemplo, tocar a un BPM
objetivo o completar una fase evaluada— y explicar sus factores. No se debe
promediar directamente tiempo, dificultad y dominio manual como si fueran la
misma magnitud. Un promedio general 0–100 solo será útil si permite abrir cada
área y entender de dónde sale.

## Entregas y ramas sugeridas

1. `feat/practice-resource-entry`
2. `feat/practice-fullscreen-controls`
3. `feat/study-blocks-core`
4. `feat/study-blocks-library`
5. `feat/study-blocks-practice`
6. `feat/progress-skill-profile`
7. `feat/resource-management`
8. `feat/tuner-mvp` como vía paralela

P1–P6 se han adelantado o completado en ramas apiladas. El perfil musical P5
está implementado en `feat/progress-skill-profile` con contrato v1, historial,
confianza y evidencia derivada separada. La build Gradle y la validación visual
con la sesión real siguen pendientes.

El borrador de rutina de P7 está implementado en
`feat/study-path-routine-draft`: selecciona material del recorrido y abre el
editor existente sin persistencia automática. La importación individual
`muskopRoutine: 1` reutiliza ahora ese mismo editor y resuelve recursos por id o
título único. `muskopExercisePack: 1` queda integrado en Import resources con
validación y guardado atómico. Los paquetes `muskopRoutines: 1` de varias
rutinas también están implementados con ids nuevos, vista previa y un único
guardado; los formatos de planificación distintos de rutinas o Study blocks no
se introducirán sin un caso de uso concreto.

Cada entrega que cambie la sesión debe incluir pruebas de importación,
exportación, reapertura, campos desconocidos, referencias ausentes y ausencia de
cambios en recursos, rutinas e historial no relacionados. La integración debe
ejecutar `:session-core:test` y `:app:assembleDebug`, seguida de prueba manual en
dispositivo para los recorridos afectados.

## Riesgos que no conviene adelantar

- No automatizar la eliminación o sustitución de recursos según una puntuación.
- No usar Active/Hidden/Completed como progreso interno de un Study block.
- No duplicar recursos dentro de cada bloque ni guardar acumulados de tiempo que
  puedan divergir de `practiceLog`.
- No definir una puntuación 0–100 antes de guardar evidencias y valoraciones con
  fecha; cambiar la fórmula más tarde haría incomparable el historial.
- No introducir varias features que modifiquen a la vez `SessionDocument`,
  `SessionViewModel` o `MuskopApp.kt` en ramas paralelas sin coordinación.

Referencias: [CONSOLIDATION_PLAN.md](CONSOLIDATION_PLAN.md),
[ROADMAP.md](ROADMAP.md), [RESOURCE_STUDY_PATH.md](../contracts/RESOURCE_STUDY_PATH.md),
[RESOURCE_PRACTICE.md](../contracts/RESOURCE_PRACTICE.md),
[RESOURCE_LEARNING.md](../contracts/RESOURCE_LEARNING.md),
[RESOURCE_ORGANIZATION.md](../contracts/RESOURCE_ORGANIZATION.md) y
[CONTENT_AGENT_CONTEXT.md](../../CONTENT_AGENT_CONTEXT.md).
