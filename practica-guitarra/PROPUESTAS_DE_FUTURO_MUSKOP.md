# Qué podría ser Muskop después de los bloques guiados

**Empezaría por poder guardar dos compases como ejercicio propio.** Cuando durante una práctica de 50 minutos encuentres un cambio que falla, esos dos compases ya contienen el material de tu próximo estudio. Si Muskop te deja copiarlos, escribir qué quieres oír y abrirlos al día siguiente, habrás pasado de consumir un bloque a crear otro con una necesidad musical concreta.

Estas propuestas toman como referencia la edición web y Android con Capacitor de esta carpeta. Ya dispone de editor con digitación PIMA, reproducción, metrónomo, rutinas cronometradas, recursos multimedia y paquetes portables. La hoja de ruta también registra gestión por lotes, zoom y exportación opcional del contenido multimedia. Las prioridades siguientes son propuestas para decidir qué construir. [Descripción de la aplicación](../README.md) · [Hoja de ruta del proyecto](../ROADMAP.md)

## 1. Tres mejoras que probaría primero

| Propuesta | Primera versión que se puede probar | Prueba para decidir si merece ampliarse |
| --- | --- | --- |
| **Del compás difícil al ejercicio propio** · editor y práctica | Elegir compás inicial y final de una sección, preescuchar el fragmento y guardarlo como otra TAB con título y una nota de estudio. Copiar afinación, tempo efectivo, digitación y técnicas. | Extrae dos compases de un estudio en Drop D. Cierra la app, abre la copia y toca con su reproducción. Comprueba que conserva el re grave y que puedes variar el final sin modificar el original. |
| **Crear desde plantilla** · biblioteca y editor | Guardar una TAB como plantilla personal y abrir una copia editable. Empezar con las que uses de verdad: preparación técnica, dictado y arreglo por capas. Mostrar un ejemplo rellenado al elegirla. | Crea una pareja A/B para el mismo concepto. Pon un objetivo distinto en cada recurso y prepara tus 50 + 50 minutos. Si sigues volviendo al JSON para cambiar los compases o las notas, anota qué operación falta. |
| **Comparar dos tomas** · práctica y multimedia | Vincular dos audios cortos que ya hayas grabado al mismo ejercicio y compás. Alternar su reproducción y guardar una observación, por ejemplo «en la segunda toma el pulgar tapa el mi». | Escucha las tomas al día siguiente en orden mezclado. Conserva la función si te ayuda a escoger un cambio concreto para tu siguiente práctica. Antes de incorporar grabación directa, prueba cuánto ocupan las tomas y cómo se recuperan desde una copia. |

Las dos primeras mejoras pueden compartir la operación de copiar una TAB con identidad nueva. La tercera depende de vincular recursos de audio y de indicar con claridad si la copia de seguridad contiene el sonido. Si solo puedes implementar una, elegiría la extracción de compases: la puedes probar con tu biblioteca actual en una sola sesión.

## 2. Ideas para la aplicación durante la práctica

| Idea | Primer alcance | Señal que observar |
| --- | --- | --- |
| Bucle de compases | Marcar dos extremos, escuchar una cuenta de entrada y repetir el enlace a un BPM elegido. | Puedes trabajar la llegada del último pulso al siguiente compás sin soltar la guitarra en cada vuelta. |
| Dictado con solución oculta | Reproducir la frase con la tablatura tapada, permitir nuevos intentos y revelar un compás cada vez. | Puedes completar el bloque 16 sin apartar la vista ni tapar la pantalla físicamente. |
| Escucha por voces | En un estudio a dos voces, marcar manualmente qué notas forman la melodía y silenciar el acompañamiento. | En el canon del bloque 24 puedes cantar la segunda entrada y después reconocerla al reunir las voces. |
| Metrónomo con huecos | Alternar dos compases con clic y dos en silencio. Permitir elegir cuántos dura cada tramo. | Oyes si tu entrada coincide con el primer clic que vuelve. |
| Control con manos ocupadas | Asignar reproducir, parar y repetir al teclado y probar esas acciones con un pedal que emule teclas. | Puedes practicar sentado con el móvil en el atril y repetir la frase sin tocar la pantalla. |
| Retomar una práctica larga | Conservar el recurso, el compás y el tiempo realizado al interrumpir una sesión. | Tras una llamada puedes continuar el segundo tramo y el historial cuenta la práctica una sola vez. |
| Repaso por dificultad declarada | Al terminar, marcar el pasaje que quieres volver a probar y una fecha orientativa. | Al abrir Muskop encuentras el compás y recuerdas qué escuchar para decidir si ya sale. |

## 3. Ideas para componer y editar en la web

| Idea | Primera entrega | Qué conviene resolver |
| --- | --- | --- |
| Comparar variantes de un arreglo | Colocar dos versiones lado a lado, resaltar los compases distintos y escucharlos seguidos. | Poder comparar una versión con anacrusa o un compás añadido sin desplazar toda la comparación. |
| Transponer una selección | Subir o bajar una frase un intervalo y dejar elegir entre dos digitaciones posibles. | Una altura puede tocarse en varias cuerdas. Escuchar el resultado y confirmar los cambios de posición antes de guardar. |
| Avisos musicales del editor | Señalar la cuerda escrita dos veces en un mismo ataque, una nota fuera del compás y saltos de posición que merezcan revisión. | Distinguir errores comprobables de decisiones de digitación que el guitarrista puede aceptar. |
| Montar un paquete desde la biblioteca | Seleccionar estudios, ordenar las parejas A/B y previsualizar títulos, objetivos y tiempos antes de exportar. | Importar el paquete en una biblioteca de prueba y reconstruir el orden previsto. |
| Recuperar un borrador | Guardar versiones locales al cerrar una sesión de edición y permitir escuchar una anterior. | Restaurar un final descartado conservando el trabajo posterior como otra versión. |
| Relacionar conceptos y ejercicios | Elegir un concepto de tu listado y enlazar una explicación, una preparación y un estudio que lo aplique. | Al buscar «sextas» puedes pasar de oír el intervalo a tocarlo dentro de una frase. |

## 4. Proyectos que podrían vivir por separado

| Proyecto | Prototipo pequeño | Cómo decidir su destino |
| --- | --- | --- |
| **Taller web de paquetes** | Abrir un paquete local, editar títulos y objetivos, ordenar ejercicios y descargar otro JSON. | Si editas varias parejas seguidas en el ordenador, puede funcionar como herramienta de escritorio o web independiente. El paquete exportado sirve de enlace con Muskop. |
| **Entrenador de oído** | Generar dictados de dos compases a partir de cuatro notas elegidas, aceptar una respuesta y revelar la primera diferencia de ritmo o altura. | Si lo usas para practicar de forma espontánea, tiene sentido por sí solo. Añade exportación a TAB cuando quieras conservar un dictado como estudio. |
| **Cuaderno de arreglos** | Guardar para una misma frase tres capas editables: melodía, bajo y relleno. Escuchar cualquier combinación. | Si la decisión habitual es dónde colocar cada voz, dale su propio editor. Exporta una versión terminada a Muskop para practicarla. |
| **Biblioteca pública de estudios originales** | Página estática con tres paquetes propios, una muestra legible y descarga directa. | Comprueba si otra persona entiende el objetivo y consigue importar un paquete. Añade búsqueda o contribuciones cuando el catálogo lo justifique. |
| **Herramienta para profesorado** | Intercambiar un paquete y una devolución corta sobre un compás concreto. | Prueba primero el intercambio por archivo con un alumno. Valora cuentas y sincronización solo si compartir revisiones se convierte en el obstáculo principal. |
| **Comprobador de archivos Muskop** | Arrastrar una TAB o un paquete a una página que indique el primer error, el recurso y el compás afectados. | Puede servir tanto a quien escribe JSON a mano como a otras aplicaciones que generen contenido para Muskop. |

## 5. Pasos para elegir qué implementar

1. **Observa dos sesiones reales.** Cada vez que dejes la guitarra para manejar la app, apunta qué intentabas conseguir. Distingue entre una acción frecuente, como repetir un compás, y una decisión ocasional, como exportar un bloque entero.
2. **Elige una sola prueba.** Si predomina la repetición, prueba el bucle. Si predomina la creación, prueba extraer compases. Guarda un ejemplo real que permita comparar el flujo actual con el prototipo.
3. **Prueba la ida y la vuelta.** Crea el recurso, practícalo en el móvil, expórtalo y vuelve a abrirlo en una biblioteca de prueba. Comprueba los campos que importan a esa función: por ejemplo, afinación y digitación para una TAB o presencia del audio para una toma.
4. **Decide con lo que pasó al tocar.** Anota qué acción se hizo más fácil, qué tuviste que resolver fuera y si usarías la función en el siguiente bloque. Amplía el prototipo cuando puedas describir esa segunda ocasión de uso.

Para valorar otra idea, basta con rellenar esta frase: **«Cuando practico ___, ahora tengo que ___. La primera versión me permitiría ___. Sabré que merece quedarse si ___.»**
