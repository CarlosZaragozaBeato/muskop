# Retomar Muskop en otro dispositivo

**Corte del 5 de diciembre de 2026.** La rama de consolidación es `feat/automatic-practice-profile`. La revisión funcional de referencia es `b24979d`. El objetivo acordado es usar esta versión durante un periodo largo. La siguiente tarea es la aceptación en Android del recorrido de práctica y del último ajuste visual.

## Obtener el proyecto

Desde una máquina con acceso al repositorio, clona la rama de trabajo y comprueba la revisión.

```bash
git clone --branch feat/automatic-practice-profile git@github.com:CarlosZaragozaBeato/muskop.git
cd muskop
git status -sb
git log -1 --oneline --decorate
git merge-base --is-ancestor b24979d HEAD
```

El último comando debe terminar con código 0. En un clon existente, ejecuta `git fetch origin` y revisa `git status -sb` antes de cambiar de rama. Lee las [reglas de ingeniería](../AGENTS.md). Para trabajar en paralelo crea tu rama desde la punta actualizada de consolidación y acuerda con el coordinador quién toca navegación, tema o persistencia.

## Preparar el equipo y verificar

Abre **muskop_android** como proyecto de Android Studio. Selecciona JDK 21 para Gradle e instala la plataforma Android SDK 36. En terminal configura `JAVA_HOME` para ese JDK y señala el SDK mediante `ANDROID_HOME` o `muskop_android/local.properties` con `sdk.dir`. Desde la raíz del clon:

```bash
cd muskop_android
./gradlew --version
./gradlew :session-core:test :app:testDebugUnitTest :app:compileDebugKotlin
```

En Windows usa `gradlew.bat`. El wrapper fija Gradle 8.14.3. Para la prueba manual el propietario genera la APK con `./gradlew :app:assembleDebug` o ejecuta la variante debug desde Android Studio. La APK queda en `app/build/outputs/apk/debug/app-debug.apk` dentro del proyecto Android.

## Punto de partida para la aceptación

La aplicación tiene cuatro destinos principales: Home, Library, Progress y Settings. La práctica libre se abre desde Home o desde un recurso. La navegación del recurso separa Score, Listen y Options & info. La sesión exportable v2 conserva el historial, los campos desconocidos y el contenido de los recursos archivados.

La última verificación de la implementación compiló directamente las fuentes Kotlin/Compose y ejecutó 150 métodos de prueba JVM. La validación visual y de ciclo de vida en el dispositivo sigue pendiente para este corte. Para reproducirla usa una **sesión de prueba** y la [plantilla sintética PIMA](../muskop_android/session-core/src/test/resources/fixtures/resource-bundle-v1.json).

1. Crea la sesión, importa el lote y abre su bloque en Library. Comprueba en tema claro y oscuro que puedes leer el título y distinguir Score, Listen y Options & info con texto ampliado.
2. Practica un recurso, pausa, sal y reanuda. Comprueba el tiempo antes y después, el espacio para la TAB a pantalla completa y el acceso a los controles. Finaliza y contrasta el resumen con el tiempo del día.
3. Marca el recurso como Completed, archívalo y exporta la sesión desde Settings. Comprueba que la entrada de práctica sigue presente y que el recurso archivado conserva el objetivo en `trash[].resource.content.blockContext`.
4. Reabre esa copia en una sesión de prueba y comprueba el historial y los recursos restantes. Importar una sesión completa reemplaza el documento activo.

## Reparto entre agentes

| Trabajo | Dónde empezar | Qué revisar al entregar |
| --- | --- | --- |
| UI y navegación | [Componentes y pantallas](../muskop_android/app/src/main/java/com/muskop/android), [dirección visual](android/DESIGN_DIRECTION.md) | Inglés, legibilidad con texto grande, modo claro/oscuro y espacio de la TAB |
| Práctica y progreso | [Práctica](../muskop_android/app/src/main/java/com/muskop/android/practice), [progreso](../muskop_android/app/src/main/java/com/muskop/android/progress), [contrato de tiempo](contracts/RESOURCE_PRACTICE.md) | Reanudación, atribución por recurso y un solo registro al guardar |
| Sesión e importación | [Dominio Kotlin](../muskop_android/session-core/src/main/kotlin/com/muskop/session), [pruebas](../muskop_android/session-core/src/test), [importación](contracts/RESOURCE_IMPORT.md) | Compatibilidad v1/v2, conservación de campos y reapertura de la exportación |
| Generación de ejercicios | [Guía autónoma del agente de contenido](../CONTENT_AGENT_CONTEXT.md) | Entregar un lote importable con objetivo del bloque. Usar la exportación que el usuario indique para personalizarlo |

Al hacer el relevo, actualiza este archivo si cambian la rama, el punto de partida o la próxima prueba. Indica el commit funcional, los comandos ejecutados, su resultado, las limitaciones y el siguiente paso reproducible. El [índice](README.md) enlaza los contratos y la planificación histórica. El worklog externo, las sesiones personales y las rutas del ordenador del propietario son opcionales para un clon nuevo.
