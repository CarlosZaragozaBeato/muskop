# Crear tus propias plantillas de práctica en Muskop

Elige una entrada del [listado de conceptos y fundamentos](CONCEPTOS_Y_FUNDAMENTOS.md). Convierte el término en una decisión que puedas tomar con la guitarra. Por ejemplo, de «diferencia entre fundamental del acorde y nota del bajo» sale una pregunta concreta: ¿cómo cambia una frase si mantengo los agudos y muevo solo el bajo?

## Ficha para diseñar cualquier recurso

Copia y rellena esta ficha antes de abrir el editor. La ficha sirve para planificar; los tres ejemplos JSON de abajo sirven para importar.

```text
Concepto que quiero aprender:
Al terminar podré tocar, cantar o reconocer:
A · movimiento o escucha que voy a aislar:
B · frase nueva donde voy a aplicarlo:
Qué mantendré igual entre las dos versiones:
Qué cambiaré en mi propia variación:
Si me atasco, simplificaré así:
Qué escucharé en la grabación para darlo por conseguido:
```

| Si eliges este concepto | Recurso A de 50 minutos | Recurso B de 50 minutos | Qué escuchar al final |
| --- | --- | --- | --- |
| Bajo e inversión | Cantar el bajo de dos compases con los mismos agudos | Elegir un bajo diferente para el tercer compás | La melodía sigue siendo reconocible y el bajo conduce al cierre |
| Acentos 3+3+2 | Palmear ocho corcheas sobre cuatro pulsos | Aplicar los acentos a un arpegio de dos acordes | Los acentos cambian y el siguiente primer pulso coincide con el clic |
| Transcripción de oído | Reproducir una frase con la pantalla cubierta y cantar su ritmo | Escribir la frase en una TAB vacía y comparar los ataques | Puedes señalar el primer punto donde difieren las dos versiones |
| Campanella | Buscar dos digitaciones de la misma frase | Repartirla entre cuerdas y grabar ambas digitaciones | Se oye una nota resonar mientras empieza la siguiente |

## 1. Plantilla de tablatura individual

En el editor de tablaturas, usa **Importar**, pega el JSON y guarda el recurso A. Copia desde la primera llave hasta la última. Para crear otro recurso, cambia el título, las instrucciones de la sección y los compases. Puedes duplicar una sección para guardar una segunda digitación o una variante rítmica.

```json
{
  "version": 2,
  "title": "Oído A · Un mi sobre do y la",
  "category": "fingerstyle",
  "tuning": [
    "E",
    "A",
    "D",
    "G",
    "B",
    "E"
  ],
  "timeSignature": "4/4",
  "baseBpm": 56,
  "sections": [
    {
      "kind": "fingerstyle",
      "name": "La misma frase sobre dos bajos",
      "notes": "Canta el mi de la primera cuerda. Alterna los dos compases y escucha el bajo del primer pulso. Graba ambas versiones y señala dónde cambia el color.",
      "measures": [
        {
          "events": [
            {
              "beat": 1,
              "duration": "quarter",
              "notes": [
                {
                  "string": 5,
                  "fret": 3,
                  "finger": "p"
                },
                {
                  "string": 1,
                  "fret": 0,
                  "finger": "a"
                }
              ]
            },
            {
              "beat": 2,
              "duration": "quarter",
              "notes": [
                {
                  "string": 2,
                  "fret": 1,
                  "finger": "m"
                }
              ]
            },
            {
              "beat": 3,
              "duration": "quarter",
              "notes": [
                {
                  "string": 3,
                  "fret": 0,
                  "finger": "i"
                }
              ]
            },
            {
              "beat": 4,
              "duration": "quarter",
              "notes": [
                {
                  "string": 1,
                  "fret": 0,
                  "finger": "a"
                }
              ]
            }
          ]
        },
        {
          "events": [
            {
              "beat": 1,
              "duration": "quarter",
              "notes": [
                {
                  "string": 5,
                  "fret": 0,
                  "finger": "p"
                },
                {
                  "string": 1,
                  "fret": 0,
                  "finger": "a"
                }
              ]
            },
            {
              "beat": 2,
              "duration": "quarter",
              "notes": [
                {
                  "string": 2,
                  "fret": 1,
                  "finger": "m"
                }
              ]
            },
            {
              "beat": 3,
              "duration": "quarter",
              "notes": [
                {
                  "string": 3,
                  "fret": 0,
                  "finger": "i"
                }
              ]
            },
            {
              "beat": 4,
              "duration": "quarter",
              "notes": [
                {
                  "string": 1,
                  "fret": 0,
                  "finger": "a"
                }
              ]
            }
          ]
        }
      ]
    }
  ]
}
```

**Cómo leer el primer ataque.** En el pulso 1 tocas juntos el do de la quinta cuerda, traste 3, y el mi de la primera al aire. Ambas notas pertenecen al mismo evento. En el segundo compás solo cambia el bajo inicial, de do a la. Aquí estás comparando dos apoyos armónicos; para oír una inversión de do mayor, usa mi en el bajo manteniendo do, mi y sol arriba, como al comienzo del ejemplo B.

- `tuning` enumera las cuerdas de grave a aguda. En cada nota, `string: 1` indica la más aguda y `fret: 0` una cuerda al aire.
- En 4/4, `beat: 1.5` es la segunda corchea del primer pulso. Las duraciones disponibles son `whole`, `half`, `quarter`, `eighth` y `sixteenth`.
- `finger` indica el dedo de la mano derecha: `p`, `i`, `m` o `a`. En `notes` de la **sección** escribe las instrucciones; en `notes` de un **evento** van las notas que suenan juntas.

## 2. Plantilla de paquete con tablatura y teoría

Desde **Explorar → Importar pack**, importa este ejemplo para añadir el recurso B y una ficha de consulta. Para crear un bloque más grande, copia un elemento de `exercises` por cada ejercicio, dale un título propio y ajusta su contenido. En una TAB, conserva el mismo título en el ejercicio y en su documento interior.

```json
{
  "muskopExercisePack": 1,
  "exercises": [
    {
      "title": "Oído B · Elegir el bajo de una frase",
      "type": "TAB",
      "skill": "repertorio",
      "level": 2,
      "description": "Cambiar el bajo conservando los agudos.",
      "content": {
        "version": 2,
        "title": "Oído B · Elegir el bajo de una frase",
        "category": "fingerstyle",
        "tuning": [
          "E",
          "A",
          "D",
          "G",
          "B",
          "E"
        ],
        "timeSignature": "4/4",
        "baseBpm": 56,
        "sections": [
          {
            "kind": "fingerstyle",
            "name": "La misma frase sobre dos bajos",
            "notes": "Toca los cuatro compases. En una copia cambia solo el bajo del tercero. Graba las dos versiones y elige cuál prepara mejor la llegada al último do.",
            "measures": [
              {
                "events": [
                  {
                    "beat": 1,
                    "duration": "quarter",
                    "notes": [
                      {
                        "string": 4,
                        "fret": 2,
                        "finger": "p"
                      },
                      {
                        "string": 1,
                        "fret": 0,
                        "finger": "a"
                      }
                    ]
                  },
                  {
                    "beat": 2,
                    "duration": "quarter",
                    "notes": [
                      {
                        "string": 2,
                        "fret": 1,
                        "finger": "m"
                      }
                    ]
                  },
                  {
                    "beat": 3,
                    "duration": "quarter",
                    "notes": [
                      {
                        "string": 3,
                        "fret": 0,
                        "finger": "i"
                      }
                    ]
                  },
                  {
                    "beat": 4,
                    "duration": "quarter",
                    "notes": [
                      {
                        "string": 1,
                        "fret": 0,
                        "finger": "a"
                      }
                    ]
                  }
                ]
              },
              {
                "events": [
                  {
                    "beat": 1,
                    "duration": "quarter",
                    "notes": [
                      {
                        "string": 5,
                        "fret": 0,
                        "finger": "p"
                      },
                      {
                        "string": 1,
                        "fret": 0,
                        "finger": "a"
                      }
                    ]
                  },
                  {
                    "beat": 2,
                    "duration": "quarter",
                    "notes": [
                      {
                        "string": 2,
                        "fret": 1,
                        "finger": "m"
                      }
                    ]
                  },
                  {
                    "beat": 3,
                    "duration": "quarter",
                    "notes": [
                      {
                        "string": 3,
                        "fret": 0,
                        "finger": "i"
                      }
                    ]
                  },
                  {
                    "beat": 4,
                    "duration": "quarter",
                    "notes": [
                      {
                        "string": 1,
                        "fret": 0,
                        "finger": "a"
                      }
                    ]
                  }
                ]
              },
              {
                "events": [
                  {
                    "beat": 1,
                    "duration": "quarter",
                    "notes": [
                      {
                        "string": 5,
                        "fret": 3,
                        "finger": "p"
                      },
                      {
                        "string": 1,
                        "fret": 0,
                        "finger": "a"
                      }
                    ]
                  },
                  {
                    "beat": 2,
                    "duration": "quarter",
                    "notes": [
                      {
                        "string": 2,
                        "fret": 1,
                        "finger": "m"
                      }
                    ]
                  },
                  {
                    "beat": 3,
                    "duration": "quarter",
                    "notes": [
                      {
                        "string": 3,
                        "fret": 0,
                        "finger": "i"
                      }
                    ]
                  },
                  {
                    "beat": 4,
                    "duration": "quarter",
                    "notes": [
                      {
                        "string": 1,
                        "fret": 0,
                        "finger": "a"
                      }
                    ]
                  }
                ]
              },
              {
                "events": [
                  {
                    "beat": 1,
                    "duration": "quarter",
                    "notes": [
                      {
                        "string": 5,
                        "fret": 3,
                        "finger": "p"
                      },
                      {
                        "string": 1,
                        "fret": 0,
                        "finger": "a"
                      }
                    ]
                  },
                  {
                    "beat": 2,
                    "duration": "quarter",
                    "notes": [
                      {
                        "string": 2,
                        "fret": 1,
                        "finger": "m"
                      }
                    ]
                  },
                  {
                    "beat": 3,
                    "duration": "quarter",
                    "notes": [
                      {
                        "string": 3,
                        "fret": 0,
                        "finger": "i"
                      }
                    ]
                  },
                  {
                    "beat": 4,
                    "duration": "quarter",
                    "notes": [
                      {
                        "string": 1,
                        "fret": 0,
                        "finger": "a"
                      }
                    ]
                  }
                ]
              }
            ]
          }
        ]
      }
    },
    {
      "title": "Oído · Qué es una inversión",
      "type": "THEORY",
      "skill": "general",
      "level": 2,
      "content": {
        "kind": "theory",
        "body": "Una inversión coloca una nota del acorde distinta de la fundamental en el bajo. En C/E, el acorde sigue siendo do mayor y el bajo es mi. Toca do–mi–sol y después mi–sol–do. Canta la nota más grave de cada versión."
      }
    }
  ]
}
```

En tus fichas de teoría, escribe una definición en una frase, un ejemplo que puedas tocar y una pregunta que puedas resolver de oído. En un ejercicio, usa `description` para el objetivo general y las notas de cada sección para la acción concreta. Las habilidades admitidas son `general`, `arpegios`, `cambios-acordes`, `patrones`, `velocidad`, `tecnica` y `repertorio`.

## 3. Plantilla de rutina de 100 minutos

Guarda A y B en la biblioteca antes de usar **Rutinas → Importar**. La rutina encuentra ambos por `resourceTitle`. Si cambiaste un título al guardar, copia ese nombre en la rutina para que Muskop lo enlace.

```json
{
  "muskopRoutine": 1,
  "name": "Del bajo escuchado al bajo elegido",
  "blocks": [
    {
      "name": "A · Aislar y reconocer",
      "minutes": 50,
      "bpm": 56,
      "skill": "tecnica",
      "resourceTitle": "Oído A · Un mi sobre do y la",
      "notes": "10 min para cantar, 20 para alternar los bajos y 20 para grabar, comparar y corregir."
    },
    {
      "name": "B · Aplicar y escribir",
      "minutes": 50,
      "bpm": 56,
      "skill": "repertorio",
      "resourceTitle": "Oído B · Elegir el bajo de una frase",
      "notes": "10 min para leer, 20 para probar dos bajos y 20 para escribir, grabar y elegir una versión."
    }
  ]
}
```

## Comprobar tu primera plantilla

1. Reproduce el primer compás y compara lo que oyes con lo que pretendías escribir.
2. Toca el cambio entre el último pulso de un compás y el primero del siguiente. Ajusta la digitación o el BPM si necesitas interrumpir el pulso.
3. Abre la rutina y comprueba que aparecen A y B y que cada uno tiene 50 minutos.
4. Escucha tu grabación y responde la pregunta de la ficha inicial. Guarda tu variación con un nombre que recuerde qué cambiaste, por ejemplo «Bajo en mi · cierre en do».
