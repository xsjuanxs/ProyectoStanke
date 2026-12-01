# Stanke · Plataforma de gestión y distribución digital de videojuegos

Proyecto final de **Bases de Datos Avanzadas** · PostgreSQL 18 + Spring Boot 4 (JdbcTemplate) + interfaz web.

## Descripción del sistema

Stanke es una tienda digital de videojuegos que conecta a los estudios con los jugadores sin
intermediarios. Los **jugadores** recargan saldo, compran, reembolsan, reseñan y guardan juegos en su
lista de deseos; los **desarrolladores** publican juegos, cambian precios y consultan sus ventas; los
**administradores** aprueban o retiran juegos, crean promociones y gestionan cuentas y géneros.
Como en una venta digital no hay inventario, el riesgo está en el dinero: el sistema garantiza que una
compra nunca quede a medias (cobro sin entrega o entrega sin cobro) ni se cobre dos veces.

Documento del proyecto (Parte 1: descripción, casos de uso, diagrama ER y transacción con evidencias):
[`docs/ProyectoFinal_Stanke.pdf`](docs/ProyectoFinal_Stanke.pdf) · [`.docx`](docs/ProyectoFinal_Stanke.docx).

## Requerimientos funcionales implementados

| # | Funcionalidad | Cómo |
|---|---|---|
| 1 | **Comprar uno o varios videojuegos en una sola transacción** (caso de uso principal, RF-06): descuenta saldo con la mejor promoción vigente, registra las compras, las agrega a la biblioteca y las quita de la lista de deseos; si un juego falla, no queda nada | `pr_comprar_videojuegos` · `POST /compras` |
| 2 | Publicar un videojuego con géneros e imágenes (RF-03); queda pendiente hasta que un administrador lo publique (RF-13) | `pr_publicar_videojuego` · `POST /videojuegos` |
| 3 | Crear una promoción con sus juegos (RF-14) | `pr_crear_promocion` · `POST /promociones` |
| 4 | Reembolsar una compra de menos de 14 días (RF-17) | `pr_reembolsar_compra` · `POST /compras/{id}/reembolso` |
| 5 | Reporte de ventas de un desarrollador por periodo (RF-15) | `fn_reporte_ventas_desarrollador` |
| 6 | Recargar saldo | `pr_recargar_saldo` · `POST /usuarios/{id}/recargas` |
| 7 | Catálogo con precio vigente, géneros, calificación promedio y copias vendidas | vista `v_catalogo` |
| 8 | Buscar videojuegos por texto, género y precio máximo (RF-05) | subconsulta `EXISTS` en `fn_buscar_videojuegos` |
| 9 | Top 10 de videojuegos más vendidos | vista `v_top_vendidos` |
| 10 | Historial de cambios de precio de un videojuego (RF-04) | trigger AFTER `trg_rn16_historial_precio` |
| 11 | Reseñar solo juegos de la propia biblioteca (una por juego, nota 1–5) | trigger BEFORE `trg_rn15_resena_solo_propios` |
| 12 | Biblioteca e historial de compras del jugador | vistas `v_biblioteca_jugador`, `v_compras_detalle` |
| 13 | Recomendaciones según los géneros que juega | subconsulta `IN` + `NOT EXISTS` en `fn_recomendaciones` |
| 14 | Jugadores que gastan más que el promedio | subconsultas en `FROM` y `WHERE` en `fn_jugadores_sobre_promedio` |
| 15 | Lista de deseos | `/usuarios/{id}/deseos` |
| 16 | CRUD de usuarios, desarrolladores, géneros, videojuegos, reseñas y promociones | API REST |
| 17 | Inicio de sesión con contraseña BCrypt y una vista para cada rol (jugador, desarrollador, administrador) | `POST /auth/login` |

## Requerimientos técnicos: dónde se cumple cada uno

| Req. | Qué hay | Dónde |
|---|---|---|
| **R1** · Base relacional | 14 tablas con PK, FK, `CHECK`, `UNIQUE` y `NOT NULL`; los scripts 01 → 05 corren sin errores sobre una base vacía | `sql/01_create.sql` · `docs/evidencias/ejecucion_scripts.txt` |
| **R2** · CRUD | 6 entidades con GET/POST/PUT/DELETE y códigos 200/201/204, 404 y 409 | `api/.../controller` · `docs/evidencias/api_pruebas.txt` |
| **R3** · Procedimientos | 7 procedimientos/funciones de negocio (RF-03, 06, 14, 15, 17, carrito y recarga); 5 se llaman con `CALL` desde la API y sus `RAISE EXCEPTION` llegan con su mensaje (400) | `sql/03_procedimientos_triggers.sql` |
| **R4** · Triggers | 5 triggers. BEFORE que rechazan: RN-12, RN-13 (compra) y RN-15 (`POST /resenas` → 409). AFTER con efecto en otra tabla: RN-14 (`compra` → `biblioteca`) y RN-16 (`videojuego` → `historial_precio`) | `sql/03_procedimientos_triggers.sql` |
| **R5** · Subconsultas | 3 funciones: `EXISTS` correlacionado, `IN` + `NOT EXISTS`, subconsulta en `FROM` y en `WHERE` | `sql/04_vistas_subconsultas.sql` |
| **R6** · Vistas | 4 vistas con JOIN, todas usadas por endpoints | `sql/04_vistas_subconsultas.sql` |
| **R7** · Índices | 7 índices, cada uno con un comentario sobre la consulta que lo justifica | `sql/05_indices.sql` |
| **R8** · Transacción | `POST /compras` → `CALL pr_comprar_videojuegos`: todo o nada, con bloqueo `FOR UPDATE` del jugador y `FOR SHARE` de cada juego | sección siguiente · `docs/evidencias/rollback_api.txt`, `concurrencia_api.txt` |
| **R9** · Interfaz | Web servida por la API (no toca la base): lista el catálogo, ejecuta la compra y muestra el error de la API con su código HTTP | `api/src/main/resources/static/` |

Todos los procedimientos, triggers y subconsultas del código SQL tienen comentarios con su propósito,
cuándo se ejecutan y qué hace cada bloque.

### Caso de uso principal: compra en una sola transacción

- **Cómo:** la API ejecuta `CALL pr_comprar_videojuegos(usuario, ARRAY[juegos], NULL)`. JdbcTemplate trabaja
  en autocommit y PostgreSQL ejecuta el `CALL` completo como **una transacción**: si falla el juego N, se
  deshacen también las compras 1..N-1, sus filas de biblioteca, la lista de deseos y el descuento de saldo.
  Se eligió `CALL` y no `@Transactional` porque las reglas ya viven en la base (se comportan igual desde
  pgAdmin), se hace en un solo viaje de red y no queda una conexión abierta en Java mientras se valida.
- **Bloqueos:** `SELECT ... FROM usuario ... FOR UPDATE` (la fila del jugador, hasta el COMMIT) y
  `SELECT ... FROM videojuego ... FOR SHARE` (cada juego del carrito). Así se evitan la **compra duplicada**
  y la **actualización perdida del saldo** (doble clic, dos pestañas). Aislamiento READ COMMITTED; todos los
  procedimientos bloquean primero al usuario, así que no se forman deadlocks.
- **Errores:** regla de negocio (`RAISE EXCEPTION`) → **400**; restricción o trigger (SQLSTATE 23xxx) → **409**.

## Estructura del repositorio

```
sql/                      Scripts en orden de ejecución
  01_create.sql             14 tablas, PK, FK, CHECK, UNIQUE, NOT NULL
  02_datos.sql              datos de prueba (11 juegos reales de Steam, 5 estudios, 15 usuarios)
  03_procedimientos_triggers.sql   7 procedimientos/funciones (RF-03, 06, 14, 15, 17, carrito, recarga) y 5 triggers
  04_vistas_subconsultas.sql       4 vistas y 3 funciones con subconsulta
  05_indices.sql            7 índices, cada uno con su justificación
  06_pruebas.sql            pruebas (se ejecuta aparte; algunas DEBEN fallar)
api/                      API REST (Spring Boot 4 + JdbcTemplate)
  src/main/java/com/stanke/       controller / repository / model / error / config
  src/main/resources/static/      interfaz web (index.html, app.js, estilos.css)
docs/                     documento final, diagrama ER, evidencias y herramientas
  evidencias/               salidas reales: scripts, API, rollback, concurrencia y pruebas SQL
SegundaEntrega/           entrega 2 (histórico)
TallerSpirngBoot/         taller Spring Boot de clase (histórico)
```

## Instalación y configuración

Requisitos: **PostgreSQL 14+** (probado en 18.1) y **Java 17+** (probado en 21). Maven no es necesario:
se incluye el Maven Wrapper (`mvnw`).

### 1. Crear la base y ejecutar los scripts

En pgAdmin: crear la base `stanke` y ejecutar, en orden, `01` → `02` → `03` → `04` → `05`
(cada archivo completo). Con psql:

```bash
createdb -U postgres stanke
for f in 01_create 02_datos 03_procedimientos_triggers 04_vistas_subconsultas 05_indices; do
  psql -U postgres -d stanke -v ON_ERROR_STOP=1 -f sql/$f.sql
done
```

`01_create.sql` borra y vuelve a crear las tablas, así que repetir los pasos deja la base en su estado
inicial. `06_pruebas.sql` se ejecuta sentencia por sentencia sobre una base recién creada (modifica datos).

### 2. Configurar la conexión

La API lee la conexión de variables de entorno (valores por defecto entre paréntesis):

| Variable | Valor por defecto |
|---|---|
| `DB_URL` | `jdbc:postgresql://localhost:5432/stanke` |
| `DB_USER` | `postgres` |
| `DB_PASSWORD` | `postgres` |
| `PORT` | `8080` |

No escriban su contraseña real en `application.properties`; usen las variables.

### 3. Arrancar la API y la interfaz

```bash
cd api
# Windows (PowerShell)
$env:DB_PASSWORD="su_clave"; $env:DB_URL="jdbc:postgresql://localhost:5432/stanke"; .\mvnw.cmd spring-boot:run
# Linux / macOS / Git Bash
DB_PASSWORD=su_clave ./mvnw spring-boot:run
```

Cuando aparezca `Started StankeApplication`, abrir **http://localhost:8080/**: la misma aplicación sirve
la interfaz web. También se puede ejecutar `StankeApplication.main` desde VS Code o IntelliJ.

### Inicio de sesión y vistas por rol

Al abrir la interfaz aparece el login (`POST /auth/login`). Todas las cuentas de `02_datos.sql` usan la
contraseña **`stanke123`**; la pantalla de login tiene botones que llenan las cuentas de prueba.

| Rol | Cuenta de prueba | Pestañas |
|---|---|---|
| Jugador | `lf.torres@outlook.com` | Tienda (caso de uso principal: carrito, saldo, biblioteca, compras, reembolsos, deseos, recomendaciones), Catálogo, Mis reseñas |
| Desarrollador | `valve@socios.stanke.co` | Mis videojuegos (publicar, cambiar precio, historial), Mis ventas (RF-15), Catálogo |
| Administrador | `laura.castano@stanke.co` | Todos los CRUD, Promociones, Reportes, Catálogo |
| Cuenta suspendida | `juliana.ospina@gmail.com` | No entra: `HTTP 403 · La cuenta ... está suspendida` |

Una contraseña incorrecta responde `401`. La API no emite tokens: la sesión la guarda la interfaz
(`sessionStorage`) y con el rol decide qué pestañas mostrar.

### Demo del caso de uso principal (sustentación)

1. Iniciar sesión como *Luis Fernando Torres* (`lf.torres@outlook.com` / `stanke123`, saldo 120.00) → pestaña **Tienda**.
2. **Falla a mitad de camino**: agregar al carrito, en este orden, *Half-Life 2*, *Resident Evil 2* y
   *Portal 2* (que ya tiene) → *Comprar* →
   `HTTP 400 · El usuario 9 ya tiene "Portal 2" en su biblioteca`.
   En pgAdmin, `SELECT saldo FROM usuario WHERE id = 9;` sigue en 120.00 y no hay compras nuevas.
3. **Éxito**: quitar *Portal 2* del carrito → *Comprar* → `HTTP 201`. Sin promociones vigentes el total
   es 54.98 y el saldo queda en 65.02 (el descuento depende de la fecha: `now()` dentro de la promoción).
4. Otros errores para mostrar: carrito que supera el saldo (jugadora 10, `sofia.martinez@gmail.com`),
   reseñar un juego que no se posee (pestaña Mis reseñas → 409) y, como desarrollador o administrador,
   cambiar un precio y ver el **Historial** (trigger RN-16).

Consultas de pgAdmin para el antes y el después de la demo:

```sql
SELECT id, nombre, saldo FROM usuario WHERE id = 9;
SELECT id, videojuego_id, monto, estado FROM compra WHERE usuario_id = 9 ORDER BY id;
SELECT * FROM biblioteca   WHERE usuario_id = 9;
SELECT * FROM lista_deseos WHERE usuario_id = 9;
```

`docs/herramientas/evidencias_api.sh` reproduce todas las pruebas y guarda las salidas en `docs/evidencias/`.

## Diagrama ER

![Diagrama ER](docs/diagrama_er.png)

Notación pata de gallo con PK, FK y UK marcadas; coincide con `sql/01_create.sql`.
Fuente Mermaid: [`docs/diagrama_er.mmd`](docs/diagrama_er.mmd).

| Relación | Cardinalidad | Implementación |
|---|---|---|
| usuario — desarrollador | 1 : 1 (opcional) | `desarrollador.usuario_id` FK + `UNIQUE` |
| desarrollador — videojuego | 1 : N | `videojuego.desarrollador_id` FK, `ON DELETE RESTRICT` |
| videojuego — genero | N : M | `videojuego_genero` (PK compuesta) |
| videojuego — promocion | N : M | `promocion_videojuego` (PK compuesta) |
| usuario — videojuego (posee) | N : M | `biblioteca` (PK compuesta), la llena el trigger RN-14 |
| usuario — videojuego (desea) | N : M | `lista_deseos` (PK compuesta) |
| usuario — compra — videojuego | 1 : N y N : 1 | `compra` con id propio: se puede comprar, reembolsar y volver a comprar |
| usuario — resena — videojuego | 1 : N y N : 1 | `resena` con `UNIQUE (usuario_id, videojuego_id)` |
| videojuego — imagen / historial_precio | 1 : N | FK `videojuego_id` en cada tabla |
| usuario — usuario (amistad) | N : M reflexiva | `amistad` con `CHECK` de distintos e índice único por pareja |

## Endpoints principales

48 endpoints. Errores: `{"error": "mensaje"}` · **400** regla de negocio (`RAISE EXCEPTION`) o dato
inválido · **404** el id no existe · **409** restricción (FK, CHECK, UNIQUE, NOT NULL) o trigger.

| Método | URL | Descripción |
|---|---|---|
| POST | `/auth/login` | `{"correo":"lf.torres@outlook.com","contrasena":"stanke123"}` → datos y rol del usuario (200 · 400 · 401 · 403) |
| POST | `/compras` | **Caso principal**: `{"usuarioId":9,"videojuegoIds":[8,5]}` → `CALL pr_comprar_videojuegos` (201 · 400 · 409) |
| GET | `/compras` · `/compras/{id}` | Compras (vista `v_compras_detalle`) |
| POST | `/compras/{id}/reembolso` | `{"usuarioId":9}` → `CALL pr_reembolsar_compra` |
| GET | `/catalogo` | Catálogo publicado (vista `v_catalogo`); `?todos=true` incluye pendientes y retirados |
| GET | `/catalogo/buscar?texto=&generoId=&precioMax=` | Búsqueda (subconsulta `EXISTS`) |
| GET | `/catalogo/top-vendidos?limite=10` | Más vendidos (vista `v_top_vendidos`) |
| GET · POST | `/videojuegos` | Listar · publicar con `pr_publicar_videojuego` |
| GET · PUT · DELETE | `/videojuegos/{id}` | Detalle con géneros e imágenes · actualizar (trigger RN-16) · eliminar |
| GET | `/videojuegos/{id}/historial-precios` | Auditoría de precios (trigger RN-16) |
| GET · POST | `/usuarios` (`?rol=jugador`) | Listar · crear |
| GET · PUT · DELETE | `/usuarios/{id}` | Uno · actualizar · eliminar |
| POST | `/usuarios/{id}/recargas` | `{"monto":50}` → `CALL pr_recargar_saldo` |
| GET | `/usuarios/{id}/compras` · `/biblioteca` | Compras y biblioteca del jugador (vistas) |
| GET | `/usuarios/{id}/recomendaciones` | Recomendaciones (subconsulta) |
| GET | `/usuarios/top-compradores` | Gasto mayor al promedio (subconsulta en FROM y WHERE) |
| GET · POST · DELETE | `/usuarios/{id}/deseos[/{videojuegoId}]` | Lista de deseos |
| GET · POST | `/desarrolladores` | Listar · crear |
| GET · PUT · DELETE | `/desarrolladores/{id}` | Uno · actualizar · eliminar |
| GET | `/desarrolladores/{id}/reporte-ventas?desde=&hasta=` | `fn_reporte_ventas_desarrollador` (RF-15) |
| GET · POST | `/generos` | Listar · crear |
| GET · PUT · DELETE | `/generos/{id}` | Uno · actualizar · eliminar |
| GET · POST | `/resenas` (`?videojuegoId=&usuarioId=`) | Listar · crear (trigger BEFORE RN-15) |
| GET · PUT · DELETE | `/resenas/{id}` | Una · actualizar · eliminar |
| GET · POST | `/promociones` | Listar · crear con `pr_crear_promocion` |
| GET · PUT · DELETE | `/promociones/{id}` | Una · actualizar · eliminar |

## Integrantes del grupo

| Integrante | Código | Rol |
|---|---|---|
| Juan David Escallón Guzmán | 20231020002 | API REST (Spring Boot + JdbcTemplate), interfaz web, documentación y evidencias |
| Juan Pablo Sarmiento Ramírez | 20221020138 | Modelo y scripts SQL: tablas, datos de prueba, procedimientos, triggers, vistas, índices y pruebas |

Ambos integrantes participaron en el diseño del modelo de datos y en las entregas anteriores.
