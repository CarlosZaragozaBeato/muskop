# Plan de consolidación de Muskop Android

**Corte del 30 de noviembre de 2026.** Implementadas las cinco fases de la revisión de la base: cómputo común de prácticas, protección del archivo activo, reloj monotónico, reducción de trabajo al abrir la biblioteca y la TAB, y ajuste de controles para ancho estrecho y texto ampliado. Settings incluye el archivado conjunto de recursos Completed. Pendiente aceptación conjunta en Android: reloj y reanudación, rendimiento de lectura en el teléfono, modo claro/oscuro, texto ampliado y cierre del resumen. El historial de planificación figura a continuación.

Actualización del 29 de noviembre: la rama de trabajo revisada es `feat/automatic-practice-profile`. El orden vigente comienza por coherencia del tiempo y seguridad del reemplazo del archivo de sesión, seguido de reloj, rendimiento y revisión visual en dispositivo.

Estado: **feature freeze; listo para pruebas**. Preparado el 2026-11-15,
retomado el 2026-11-21 y actualizado el 2026-11-27 tras completar las
funcionalidades planificadas y la auditoría estática final. Quedan pendientes la
build Gradle/APK y la validación sistemática en dispositivo.

## Corte actual para comenzar a probar — 2026-11-27

- Rama de trabajo apilada: `chore/final-design-performance-audit`; su padre
  funcional es `a453c60` (`feat: add reliable tab audio preview`).
- No añadir nuevas funcionalidades durante esta fase. Corregir únicamente
  pérdidas de datos, crashes, bloqueos, regresiones reproducibles o defectos de
  usabilidad que impidan completar los recorridos.
- La exportación privada usada para dimensionar la auditoría ronda 1,9 MB. Es
  contexto de solo lectura y no se copia al repositorio.
- Las fuentes Android completas compilan directamente con Kotlin 2.2.21,
  Compose y API 36. El sandbox no puede ejecutar el wrapper porque no puede
  crear el lock bajo `~/.gradle`; el intento con la distribución exacta y caché
  temporal tampoco puede iniciar el coordinador de locks por la restricción de
  red local del sandbox. Por tanto aún no existe una APK verificada de este corte.

Orden inicial de prueba:

1. Exportar dos copias de seguridad y conservar una fuera del teléfono.
2. Ejecutar tests/build con el wrapper, instalar el APK y comprobar arranque y
   reapertura de la sesión.
3. Probar primero un compás corto en **Guitar preview**, porque MediaPlayer
   sustituye dos salidas AudioTrack que fallaron previamente.
4. Probar afinador desde Home y desde una TAB alternativa, confirmando que el
   preset global no cambia.
5. En una sesión desechable, probar importación individual/múltiple de recursos,
   exercise pack, rutina individual y paquete de rutinas inválido/válido.
6. Completar después las fases 2 y 3 de este documento con uso diario real.

## Alcance y punto de partida

- Repositorio: `muskop_develop/muskop/`; aplicación activa:
  `muskop_android/`; rama actual: `feat/android-native-migration`.
- Arquitectura: Kotlin + Jetpack Compose, `session-core` para el contrato JSON,
  sesión local exportable `muskopSession: 2`, sin backend.
- La versión anterior React/Capacitor y su rama de archivo son referencias, no
  objetivos de esta consolidación.
- En la revisión de 2026-11-15 el árbol Git estaba limpio. Al reanudar, volver
  a comprobar rama, `git status`, `git log`, README y worklog: este documento
  describe la situación de partida, no garantiza que siga siendo la actual.
- La exportación local `../Muskop.muskop.json` observada en esa revisión era del
  **2026-11-12**. Es una instantánea privada y puede quedar desactualizada.
  Solicitar o generar una exportación reciente cuando proceda, sin añadirla a
  Git ni modificar la copia original.
- La entrega 060 registró 94 pruebas del núcleo correctas y compilación directa
  de fuentes Android; el wrapper y las pruebas en dispositivo de ese corte
  seguían pendientes. No confundir compilación de fuentes con APK verificado.

## Regla de la consolidación inicial (histórica)

Esta regla gobernó el corte inicial y queda sustituida ahora por el feature
freeze anterior. No abrir todavía funcionalidades que cambien la estructura de
la sesión. Se
pueden implementar mejoras aisladas de P1 sin mutaciones nuevas del documento.
Los defectos reproducidos, pérdida de datos, fallos de importación/exportación,
problemas de acceso a la práctica o regresiones claras de interfaz mantienen
prioridad. Cada entrega debe tener verificación proporcional y entrada en
`../worklog/`.

## Registro de referencia — 2026-11-21

- Commit funcional de partida: `f78d9e0`; commit de planificación: `7b25440`.
  Rama de consolidación creada: `chore/android-consolidation`.
- App declarada: `2.0.0-dev` (`versionCode 1`, compile/target SDK 36, min SDK 24).
- APK disponible generado el 2026-11-13, de 18.628.318 bytes. No se puede
  demostrar que corresponda al commit actual, por lo que no cuenta como APK de
  consolidación verificado.
- Los resultados conservados del 2026-11-13 contienen 94 tests, sin fallos,
  errores ni omisiones. Desde `f78d9e0` hasta `7b25440` no cambió código Android.
- La exportación privada observada en modo lectura está actualizada el
  2026-11-21 y usa sesión v2. No se copió, modificó ni añadió al repositorio.
- Gradle y ADB no pueden iniciar sus servicios de coordinación dentro del
  sandbox por restricciones de sockets. Las fuentes Android sí se pueden
  validar mediante compilación directa con Kotlin 2.2.21, Compose, JDK 21 y API
  36; esto no sustituye tests, empaquetado ni prueba en dispositivo.

## Fase 1. Fijar una referencia verificable

- [x] Registrar commit, rama, estado Git, versión de la app y fecha del último
      APK disponible.
- [ ] Registrar la versión y fecha del APK instalado en el dispositivo y
      confirmar si corresponde al commit probado.
- [ ] Ejecutar con JDK 21 y Android SDK API 36:

  ```bash
  cd ~/Documents/develop/muskop_develop/muskop/muskop_android
  JAVA_HOME=/usr/lib/jvm/java-21-openjdk ./gradlew :session-core:test :app:assembleDebug
  ```

- [ ] Conservar el resultado de tests, build y cualquier warning relevante.
      El APK debug queda en `app/build/outputs/apk/debug/app-debug.apk`.
- [ ] Instalar el APK en un dispositivo/emulador de prueba y registrar versión
      Android y modelo. No sobrescribir una instalación con datos importantes
      sin exportar antes la sesión.

## Fase 2. Verificar datos y recuperación

Esta es la prioridad más alta porque una sesión contiene biblioteca, rutinas y
todo el historial.

- [ ] Exportar una copia actual desde Settings y guardar una segunda copia
      fuera del teléfono. Comprobar que se puede abrir como JSON y que contiene
      `muskopSession`, `resources`, `routines` y `practiceLog`.
- [ ] En una instalación de prueba, importar esa copia y comparar inventario,
      historial, objetivos, datos de aprendizaje y vínculos entre recursos y
      rutinas. Probar también una sesión v1 y un archivo inválido.
- [ ] Confirmar qué ocurre al importar otra sesión: actualmente reemplaza el
      documento activo. Verificar que se entiende antes de pulsar; si el uso
      real revela riesgo, planificar una confirmación con resumen y salida
      segura para cancelar.
- [ ] Comprobar el borrado de recursos: el recurso completo debe ir a `trash`,
      los bloques vinculados deben quedar utilizables y el historial debe
      conservarse. La recuperación desde `trash` no tiene interfaz actual;
      decidir si es un defecto de seguridad de datos que debe corregirse en
      consolidación o si basta con la copia exportada.
- [ ] Comprobar que exportar, cerrar la aplicación y reabrir no cambia campos
      desconocidos del JSON ni elimina PIMA, técnica, metadatos, prioridad,
      maestría o atribución de tiempo.

## Fase 3. Recorridos diarios en el dispositivo

Usar una sesión de prueba y anotar resultado **real**, no solo revisión del
código. Cubrir una sesión vacía y otra con recursos/rutinas.

- [ ] Home → rutina → preparación → Start → pausar → salir → reanudar en el
      bloque y segundo esperados → finalizar. Repetir con práctica parcial.
- [ ] Práctica libre con un recurso, cambio de recurso, lectura oculta y un
      tramo sin recurso. Verificar tiempo atribuido y tiempo sin atribuir.
- [ ] En el resumen final: duración exacta, total del día, recursos utilizados,
      valoración opcional, Cancel/Save, cierre, reentrada y ausencia de doble
      registro. Probar reintento tras error si se puede reproducir sin riesgo.
- [ ] Metrónomo: BPM propio de rutina y presets; pausa y retorno desde fondo.
- [ ] Progreso: día/semana/mes/año, unidades de las barras, objetivos editados,
      coherencia con el historial y con el resumen al terminar.
- [ ] Biblioteca: importar un recurso y un lote, buscar/filtrar, abrir/leer,
      conexiones, estado/prioridad, borrar, volver y reabrir. Comprobar contenido
      largo/denso y PIMA en lectura completa, pantalla completa y práctica.
- [ ] Revisar modo claro/oscuro, 320/360/412 dp, fuente normal/ampliada,
      rotación, botón/gesto Atrás y salida/retorno a la aplicación. Registrar
      capturas o pasos solo cuando aparezca un problema.

## Fase 4. Corregir únicamente lo observado

Para cada incidencia: guardar pasos, resultado esperado/real, versión del APK,
tipo de sesión (sin compartir datos personales), prioridad y evidencia. Corregir
primero pérdida/corrupción de datos, luego bloqueos de práctica y después
presentación/accesibilidad. Añadir una prueba de regresión si afecta al contrato
de sesión o a cálculos de tiempo; repetir el recorrido manual afectado y los
recorridos cercanos. No actualizar Gradle, Compose, SDK o arquitectura como
parte de un arreglo de interfaz.

## Criterio de cierre

La consolidación puede declararse terminada cuando:

- [ ] Build y tests con wrapper completan correctamente desde una referencia
      identificada; APK instalado y probado en dispositivo.
- [ ] Una exportación reciente se restaura en un entorno de prueba sin pérdida
      observable de recursos, rutinas, historial y campos extendidos.
- [ ] Los recorridos diarios de la fase 3 pasan o sus excepciones están
      documentadas y aceptadas explícitamente.
- [ ] No quedan defectos abiertos de pérdida de datos o bloqueo de práctica.
- [ ] El README/ROADMAP reflejan el estado realmente validado y el worklog
      recoge las incidencias corregidas. Etiquetar la versión estable solo
      después de cerrar esos puntos y acordar el nombre de la etiqueta.

## Fuera de alcance por ahora

Importador individual de rutinas, borradores de rutina desde Study path,
notación gráfica avanzada de duraciones/técnicas, nuevos gráficos o métricas,
acceso rápido desde un recurso a Free practice, gestión de recursos por tipo y
estado desde Settings con borrado ágil, controles y temporizador en la lectura
a pantalla completa durante la práctica, meta de minutos por recurso visible en
Library y rutinas, perfil de progreso musical de 0 a 100 por áreas exportable
como contexto para agentes, mayor reducción de zoom en la lectura a pantalla
completa, afinador de guitarra local mediante micrófono, sincronización, backend
y rediseños generales, además de Study blocks persistentes con etapas y recursos.
Mantener las propuestas en `ROADMAP.md` y su prioridad en
`FUTURE_FEATURE_AUDIT.md` para reconsiderarlas cuando haya nuevas necesidades de
uso.

Referencias: [README.md](../../README.md), [ROADMAP.md](ROADMAP.md),
[AGENTS.md](../../AGENTS.md), [PRACTICE_REVIEW.md](../contracts/PRACTICE_REVIEW.md),
[RESOURCE_IMPORT.md](../contracts/RESOURCE_IMPORT.md) y `../worklog/060-practice-summary.md`.
