# SDD-30: Consultas parametrizadas y vistas seguras: informe de auditoría

Requisito (EARS): *WHILE cualquier controlador consulte o filtre datos en MySQL, THE capa JPA SHALL usar
parámetros nombrados (:param) en JPQL y Criteria, y THE vistas Thymeleaf SHALL escribir el texto ingresado
por usuarios con th:text, que lo escapa.*

## Verificación estática (revisión del código fuente)

| Control | Resultado |
|---|---|
| Consultas armadas con texto concatenado (`createQuery`, `EntityManager`, `Statement`) | Ninguna. No hay consultas construidas a mano. |
| `@Query` (11 en total) | Todas JPQL con parámetros nombrados (`:texto`, `:jugador`, `:estado`, `:id`, ...). Ninguna concatena variables ni usa `?1`. |
| Consultas nativas (`nativeQuery`) | Ninguna. |
| Métodos derivados de Spring Data (`findBy...`, `existsBy...`) | Parametrizados por construcción. |
| Salida sin escapar en vistas (`th:utext`, `[(...)]`, `th:inline`) | Ninguna. 142 usos de `th:text`, 0 de `th:utext`. |
| JavaScript embebido con datos del usuario | Ninguno. Los `confirm(...)` usan texto fijo. |
| Enlaces con datos del usuario | Se arman con `@{...(param=${valor})}`, que codifica el valor en la URL. |
| Formularios POST con token CSRF | 25 de 25 usan `th:action` (Spring agrega el token). CSRF activo, sin `disable()`. |
| Asignación masiva (mass assignment) | Los formularios usan objetos propios (`*Form`); la entidad `Videojuego` bloquea `id` y `activo` con `@InitBinder`. |

## Controles específicos de la búsqueda pública (SDD-28)
- El texto entra como parámetro nombrado `:texto`.
- Se escapan los comodines de LIKE (`%`, `_`) y el carácter de escape (`!`), y se limita a 50 caracteres.

## Pruebas manuales (criterios Given/When/Then)
1. Buscar `' OR '1'='1` en `/jugadores` y en el login: se trata como texto, no altera la consulta ni devuelve datos.
2. Buscar `%` en `/jugadores`: no devuelve a todos los jugadores.
3. Crear (como Administrador) un usuario con nombre `<b>prueba</b>` y rol Jugador, abrir su perfil público:
   las etiquetas se ven como texto y no se ejecutan.
