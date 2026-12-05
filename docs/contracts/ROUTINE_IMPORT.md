# Importación de rutinas

Practice → Your routines → **Import routine** permite elegir un archivo JSON o pegar una rutina
`muskopRoutine: 1` o un paquete `muskopRoutines: 1`. Una rutina individual se
abre como borrador en el editor normal y no se añade hasta pulsar **Save
routine**. Un paquete completo se revisa en el diálogo y se añade en un único
guardado al confirmar **Import routines**.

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

Para varias rutinas, envolver entre 1 y 50 objetos con la misma estructura. El
marcador individual es opcional dentro del paquete:

```json
{
  "muskopRoutines": 1,
  "routines": [
    { "name": "Warm-up", "blocks": [{ "name": "PIMA", "minutes": 5 }] },
    { "name": "Repertoire", "blocks": [{ "name": "Song", "minutes": 15 }] }
  ]
}
```

## Referencias e identidad

- Un `resourceId` solo se conserva si existe en la sesión abierta.
- `resourceTitle` se resuelve únicamente cuando coincide exactamente con un
  único recurso. Si falta o está duplicado, el bloque queda sin enlazar y el
  editor muestra la advertencia para elegirlo manualmente.
- Cada rutina y sus bloques reciben UUID nuevos al guardar. Un id incluido en
  el archivo nunca sobrescribe una rutina existente, tampoco si coincide el
  título.
- Los campos desconocidos de rutina y bloques se conservan al guardar; el
  marcador portable `muskopRoutine` no se escribe dentro de la sesión.

## Límites y seguridad

Se admiten hasta 50 rutinas, 100 bloques por rutina y 2 MB por operación.
Sesiones, paquetes de recursos, packs de ejercicios, arrays sueltos y versiones
futuras se rechazan antes de guardar. Cancelar la revisión no modifica la
sesión. El paquete se valida por completo antes de mutar y se persiste una sola
vez; si falla cualquier rutina no se añade ninguna.

Los packs `muskopExercisePack` se importan desde Library como recursos TAB o
THEORY. Una sesión completa se importa desde Settings y reemplaza la activa.
