# Cambios a la especificación (para aprobación del Product Owner)

Según el proceso del proyecto, todo cambio se escribe primero en la especificación EARS. Estos son los
cambios que el código ya refleja y que deben incorporarse al documento (Especificación v1.0 → v1.1).

## Cambios al modelo Entidad-Relación

| Entidad | Cambio | Motivo |
|---|---|---|
| `Usuario` (usuarios) | Nuevo atributo `debe_cambiar_clave` (booleano, por defecto falso) | Lo exige SDD-24: el administrador inicial debe cambiar su clave en el primer ingreso. |
| `Torneo` (torneos) | Nuevo atributo `premio` (texto de hasta 150 caracteres, opcional) | SDD-31: los torneos pueden tener premio. |

## Nuevos requisitos

### SDD-31: Premio opcional del torneo (Organizador)
- **EARS:** WHEN el Organizador cree o edite un Torneo en estado BORRADOR, THE controlador MVC SHALL permitirle
  indicar un premio de hasta 150 caracteres y guardarlo mediante JPA; IF el premio se deja vacío, THEN THE sistema
  SHALL guardar el torneo sin premio.
- **Given/When/Then:** GIVEN el Organizador en el formulario de torneo WHEN escribe «500.000 COP y un trofeo» y guarda
  THEN el torneo queda con ese premio y los jugadores lo ven en /torneos; GIVEN el campo vacío WHEN guarda THEN el
  torneo queda sin premio y no se muestra ninguna línea de premio.

### SDD-32: Torneo destacado en la landing page (Visitante)
- **EARS:** WHEN cualquier persona abra la landing page, THE controlador MVC SHALL mostrar mediante JPA un torneo
  destacado, elegido entre los torneos en estado INSCRIPCIONES: el de fecha de inicio más próxima que tenga premio, o,
  si ninguno lo tiene, el de fecha de inicio más próxima; IF no hay torneos con inscripciones abiertas, THEN THE
  sistema SHALL NOT mostrar la sección.
- **Given/When/Then:** GIVEN dos torneos abiertos, uno sin premio que empieza el día 5 y otro con premio que empieza
  el día 7 WHEN un visitante abre la landing THEN el destacado es el del día 7; GIVEN ningún torneo abierto WHEN abre
  la landing THEN la sección no aparece.
