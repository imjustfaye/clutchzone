# Despliegue de ClutchZone en Clever Cloud (SDD-21, SDD-22 y SDD-23)

Clever Cloud compila el WAR con Maven a partir de tu repositorio Git (lo indica `clevercloud/war.json`),
así que no hace falta subir un `.war` ya generado.

## Qué hay en el proyecto para el despliegue
| Archivo | Para qué sirve |
|---|---|
| `pom.xml` | `packaging war`, Tomcat embebido en `provided` y nombre fijo `target/clutchzone.war` |
| `ClutchZoneApplication` | Extiende `SpringBootServletInitializer`: arranca dentro del Tomcat de la plataforma |
| `clevercloud/war.json` | Compila con `mvn package` y publica en `TOMCAT10` (Jakarta EE) en la raíz `/` |
| `ValidadorVariablesEntorno` | En producción, si falta una variable, detiene el arranque y dice cuáles faltan |
| `application-prod.properties` | Pool de 2 conexiones, cabeceras `X-Forwarded-*` y caché de plantillas |
| `schema.sql` / `data.sql` | Crean las tablas y los datos iniciales (idempotentes) en la base MySQL en la nube |

## Variables de entorno
| Variable | Valor | Quién la define |
|---|---|---|
| `MYSQL_ADDON_HOST`, `_PORT`, `_DB`, `_USER`, `_PASSWORD` | La conexión a la base | Clever Cloud, solo al **enlazar** el add-on de MySQL |
| `SPRING_PROFILES_ACTIVE` | `prod` | Tú |
| `CC_JAVA_VERSION` | `21` (o `17`) | Tú |
| `APP_BASE_URL` | `https://TU-DOMINIO.cleverapps.io` (sin `/` final) | Tú |
| `MAIL_HOST` | p. ej. `smtp.gmail.com` | Tú |
| `MAIL_PORT` | p. ej. `587` (solo número) | Tú |
| `MAIL_USER` | correo remitente | Tú |
| `MAIL_PASSWORD` | contraseña de aplicación del correo | Tú |
| `MAIL_FROM` | (opcional) remitente visible | Tú |

## Pasos
1. **Compilar localmente** (Eclipse: clic derecho en el proyecto → Run As → Maven build… → Goals: `clean package`).
   Debe terminar en `BUILD SUCCESS` y crear `target/clutchzone.war`.
2. **Crear el repositorio Git** en la carpeta del proyecto: `git init`, `git add .`, `git commit -m "ClutchZone v1.0.0"`.
3. **Crear la aplicación** en https://console.clever-cloud.com: tipo Java WAR, instancia mínima recomendada: Nano o mayor.
4. **Crear y enlazar el add-on MySQL** (plan DEV). Al enlazarlo aparecen las variables `MYSQL_ADDON_*`.
5. **Definir las demás variables** en el menú "Environment variables" de la aplicación.
6. **Desplegar:** `git remote add clever <URL Git de la app>` y `git push clever master`.
   (Si tu rama se llama `main`: `git push clever main:master`.)
7. **Verificar:** abrir el dominio, entrar con `admin` / `Admin2026*` (te obliga a cambiar la clave) y revisar los logs.

## Si algo falla
| Síntoma en los logs | Causa y solución |
|---|---|
| `No se puede iniciar ClutchZone: falta(n) la(s) variable(s)...` | Define las variables que nombra el mensaje y redespliega |
| `No enum constant ...ContainerEnum` | El valor de `container` en `war.json` no es válido (debe ser `TOMCAT10`) |
| El despliegue falla en la verificación | `/login` debe responder 200: revisa los logs de arranque |
| `Schema-validation` o error de columna | Copia el mensaje completo |
| `Too many connections` | El plan DEV tiene pocas conexiones: el pool ya es de 2; revisa que no haya otra instancia o cliente conectado |
| La app se reinicia sola o `OutOfMemory` | La instancia es muy pequeña: sube de tamaño |
| La compilación falla en la plataforma | Revisa `CC_JAVA_VERSION` y el log de Maven |
