# Importación de rutinas

Routines → **Import routine** permite elegir un archivo JSON o pegar una rutina
`muskopRoutine: 1`. La importación prepara un borrador y abre el editor normal;
nada se añade a la sesión hasta pulsar **Save routine**.

## Formato

Se admite una rutina individual con `name`, `description`/`category` opcionales
y entre 1 y 100 bloques. Cada bloque requiere `name` y `minutes` (1–240), y puede
incluir `bpm` (20–300), `skill`, `notes`, `resourceId` o `resourceTitle`.

```json
{
  "muskopRoutine": 1,
  "name": "Daily fingerstyle",
  "description": "Short focused review",
  "blocks": [
    {
      "name": "PIMA warm-up",
      "minutes": 5,
      "bpm": 60,
      "skill": "arpegios",
      "resourceTitle": "PIMA exercise"
    }
  ]
}
```

Skills admitidas: `arpegios`, `cambios-acordes`, `patrones`, `velocidad`,
`tecnica`, `repertorio` y `general`.

## Referencias e identidad

- Un `resourceId` solo se conserva si existe en la sesión abierta.
- `resourceTitle` se resuelve únicamente cuando coincide exactamente con un
  único recurso. Si falta o está duplicado, el bloque queda sin enlazar y el
  editor muestra la advertencia para elegirlo manualmente.
- La rutina y sus bloques reciben UUID nuevos al guardar. Un id incluido en el
  archivo nunca sobrescribe una rutina existente.
- Los campos desconocidos de rutina y bloques se conservan al guardar; el
  marcador portable `muskopRoutine` no se escribe dentro de la sesión.

## Límites y seguridad

Solo se admite una rutina por operación, hasta 100 bloques y 2 MB. Sesiones,
paquetes de recursos, packs de ejercicios, arrays y versiones futuras se
rechazan antes de abrir el editor. Cancelar la revisión no modifica la sesión.
El guardado usa `saveRoutine`, con la misma validación y persistencia que una
rutina creada manualmente.

Los packs `muskopExercisePack` y los paquetes con varias rutinas siguen sin
importador. Import resources de Library continúa aceptando únicamente TAB y
THEORY; una sesión completa se importa desde Settings y reemplaza la activa.
