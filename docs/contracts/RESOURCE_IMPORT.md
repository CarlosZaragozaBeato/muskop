# Importación múltiple de recursos

Library → **Import resources** (icono de subida en la cabecera o menú ⋮ junto al filtro cuando el espacio es reducido; también disponible en el estado vacío). Permite seleccionar varios archivos JSON o pegar un lote,
revisar sus títulos/tipos y pulsar Import. Añade recursos a la sesión actual;
no importa ni reemplaza una sesión completa.

## Formatos admitidos

1. Varios archivos, cada uno con una tablatura v2 o un recurso TAB/THEORY.
2. Un array JSON de documentos de tablatura v2 y/o objetos recurso.
3. Un paquete portable `muskopResources: 1` con `resources` como array.
4. Un único documento/recurso, por comodidad, desde el mismo flujo.
5. Un paquete `muskopExercisePack: 1` con `exercises` TAB/THEORY y metadatos
   `skill`, `level` y `description`.

Ejemplo mínimo de paquete con dos recursos THEORY, válido para comprobar el lote:

```json
{
  "muskopResources": 1,
  "resources": [
    {"title": "Practice note", "type": "THEORY", "content": {"kind": "theory", "body": "Keep a steady pulse."}},
    {"title": "Review note", "type": "THEORY", "content": {"kind": "theory", "body": "Repeat slowly before increasing tempo."}}
  ]
}
```

La [plantilla importable PIMA](../../muskop_android/session-core/src/test/resources/fixtures/resource-bundle-v1.json)
incluye el objetivo del bloque, una tablatura con digitación y su explicación teórica. Adapta estos tres elementos al generar un lote. La vista previa muestra el bloque de destino una sola vez si todo el lote va al mismo bloque, o junto a cada recurso si hay varios destinos.

Para un recurso TAB, `content` es el documento v2 completo. Para THEORY,
`content` tiene `kind: "theory"` y `body` de texto. Los metadatos musicales
permanecen en `content.musical` según [RESOURCE_METADATA.md](RESOURCE_METADATA.md).
Los objetos recurso admiten `title`, `type`, categoría/tags opcionales y campos
adicionales. Tags del objeto recurso prevalecen sobre los del contenido; si
faltan se reutilizan los del documento. El importador conserva el primer tag normalizado como bloque. Daily se puede ajustar aparte en Options & info. Los paquetes heredados TAB/THEORY del
frontend usan esta misma envoltura.

No se admiten otros tipos (MEDIA, COLLECTION, CHORD, SNIPPET), rutinas ni
sesiones completas en esta entrada.
Las rutinas individuales se importan desde Practice → Your routines → Import routine; ver
[ROUTINE_IMPORT.md](ROUTINE_IMPORT.md).
Tampoco paquetes anidados o versiones futuras. Import generated tablature del
editor individual sigue esperando un documento TAB; los lotes van a la entrada
Import resources de Library.

## Descripción de un bloque generado

Los dos formatos de paquete admiten un objeto opcional `blockContext` en la raíz. Ejemplo completo:

```json
{
  "muskopResources": 1,
  "blockContext": {
    "name": "Bajo alterno",
    "description": "Sostener el pulso del pulgar mientras cambia la melodía en las cuerdas agudas."
  },
  "resources": [
    {"title": "Preparación del pulso", "type": "THEORY", "content": {"kind": "theory", "body": "Alterna las cuerdas graves en negras y canta la melodía antes de añadirla."}}
  ]
}
```

Nombre y descripción deben ser texto no vacío. Cada recurso recibe el nombre en su primer tag y el contexto en `content.blockContext`. Un tag de otro bloque o un contexto individual contradictorio se comunica en la revisión del lote. Un paquete sin este objeto conserva el comportamiento anterior. Un archivo de sesión importado mantiene sus datos históricos. El archivado individual y conjunto conserva el objeto completo en `trash[].resource`.

## Validación, identidad y conservación

- Se valida todo antes de guardar. Si falla un archivo o elemento, el mensaje
  indica su nombre/posición y no se importa una parte de la selección.
- Máximo 100 recursos, 100 archivos, 2 MB por archivo o texto pegado y 10 MB
  entre todos los archivos y entre los recursos preparados.
- TAB usa la validación de importTabResource, incluidos metadatos y referencias
  de sección. THEORY valida kind/body y los metadatos musicales presentes.
  No equivale a una evaluación musical completa.
- Los ids de recurso del lote no se reutilizan. Cada recurso obtiene un UUID
  nuevo, sin sobrescribir recursos o vínculos existentes. Los ids válidos de
  sección y los ids de conceptos musicales sí se conservan.
- Los títulos repetidos están permitidos: se avisa de coincidencias con la
  biblioteca y se crean copias separadas. Importar otra vez crea nuevas copias;
  no hay actualización o deduplicación automática por título.
- Se conservan campos adicionales de cada recurso/contenido, exercise, PIMA,
  técnicas y metadatos. A excepción de `blockContext`, los metadatos adicionales del contenedor del paquete no
  se incorporan a la sesión. Los campos learning/organization incluidos en un
  objeto recurso se conservan; los documentos TAB simples no los promueven desde
  el contenido a datos personales.
- Si el lote contiene recursos ocultos/completados o estados no interpretables,
  el resumen y el resultado avisan de que están fuera de Active. Se accede a ellos
  desde All resources. Los nuevos recursos sin clasificación quedan Active/Normal.
- Los exercise packs usan TAB por defecto, skill `general` y level 1 cuando se
  omiten. Skill o level presentes pero inválidos se corrigen a esos valores con
  un aviso en la revisión. Sus metadatos quedan en `resource.exercise`.
- Se conserva la sesión actual: rutinas, historial, valoraciones, objetivos,
  trash, práctica pendiente y campos desconocidos. Solo se añaden recursos y
  se actualiza user.updatedAt. No se importan rutinas ni se remapean referencias
  arbitrarias a ids de recurso contenidos en campos ajenos al contrato.

## Guardado y experiencia

La lectura/validación se ejecuta fuera del hilo de UI. El lote preparado no se
guarda hasta Import. Antes de guardar se revalida y se añade en una sola mutación
de SessionDocument; SessionViewModel serializa esa operación con las demás y usa
el guardado existente de AndroidSessionRepository. Se comunica éxito después
del guardado; un error permite revisar/reintentar desde el diálogo.

Se puede cerrar el diálogo antes de Import, incluso durante la lectura. Durante
el guardado se bloquea una segunda pulsación y el cierre del diálogo. Tras éxito
se muestra el resultado en Library y se limpian búsqueda/filtros a Active. Selecciona el bloque o busca el título para ver los recursos importados.
La vista previa no se persiste en SavedState por su tamaño: una recreación puede
requerir volver a elegir los archivos o pegar el JSON. El guardado ya iniciado
pertenece al ViewModel y no se convierte en una serie de guardados por recurso.

La importación completa desde Settings sigue reemplazando la sesión activa.
Este flujo permite añadir material sin devolver una copia antigua del historial.
Para generar lotes: [CONTENT_AGENT_CONTEXT.md](../../CONTENT_AGENT_CONTEXT.md).
