# Stanke · Plataforma de gestión y distribución digital de videojuegos

Proyecto final de **Bases de Datos Avanzadas**.

## Descripción del sistema

Stanke es una tienda digital de videojuegos: los **jugadores** recargan saldo, compran, reembolsan,
reseñan y guardan juegos en su lista de deseos; los **desarrolladores** publican juegos, cambian
precios y consultan sus ventas; los **administradores** aprueban o retiran juegos, crean promociones
y gestionan cuentas. El sistema es una base PostgreSQL con procedimientos, triggers, vistas e índices,
una API REST en Spring Boot (JdbcTemplate) y una interfaz web que solo usa la API.

Documento del proyecto (Parte 1): [`docs/ProyectoFinal_Stanke.pdf`](docs/ProyectoFinal_Stanke.pdf).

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

## Estructura del repositorio

```
sql/                      Scripts en orden de ejecución
  01_create.sql             14 tablas, PK, FK, CHECK, UNIQUE, NOT NULL
  02_datos.sql              datos de prueba coherentes
  03_procedimientos_triggers.sql   procedimientos (RF-03, 06, 14, 15, 17, carrito, recarga) y 5 triggers
  04_vistas_subconsultas.sql       4 vistas y 3 funciones con subconsulta
  05_indices.sql            7 índices, cada uno con su justificación
  06_pruebas.sql            pruebas (se ejecuta aparte; algunas DEBEN fallar)
api/                      API REST (Spring Boot 4 + JdbcTemplate)
  src/main/java/com/stanke/       controller / repository / model / error / config
  src/main/resources/static/      interfaz web (index.html, app.js, estilos.css)
docs/                     documento final, diagrama ER, evidencias y herramientas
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

`06_pruebas.sql` se ejecuta sentencia por sentencia sobre una base recién creada (modifica datos).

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

### Demo del caso de uso principal (sustentación)

1. Pestaña **Comprar** → jugador *9 · Luis Fernando Torres* (saldo 120.00).
2. **Falla a mitad de camino**: agregar al carrito, en este orden, *Half-Life 2*, *Resident Evil 2* y
   *Portal 2* (que ya tiene) → *Comprar* →
   `HTTP 400 · El usuario 9 ya tiene "Portal 2" en su biblioteca`.
   En pgAdmin, `SELECT saldo FROM usuario WHERE id = 9;` sigue en 120.00 y no hay compras nuevas.
3. **Éxito**: quitar *Portal 2* del carrito → *Comprar* → `HTTP 201`. Sin promociones vigentes el total
   es 54.98 y el saldo queda en 65.02 (el descuento depende de la fecha: `now()` dentro de la promoción).
4. Otros errores para mostrar: carrito que supera el saldo (jugador 10), reseñar un juego que no se posee
   (pestaña Reseñas → 409), cambiar un precio y ver el **Historial** (trigger RN-16).

`docs/herramientas/evidencias_api.sh` reproduce todas las pruebas y guarda las salidas en `docs/evidencias/`.

## Diagrama ER

![Diagrama ER](docs/diagrama_er.png)

Fuente Mermaid: [`docs/diagrama_er.mmd`](docs/diagrama_er.mmd).

## Endpoints principales

Errores: `{"error": "mensaje"}` · **400** regla de negocio (`RAISE EXCEPTION`) o dato inválido ·
**404** el id no existe · **409** restricción (FK, CHECK, UNIQUE, NOT NULL) o trigger.

| Método | URL | Descripción |
|---|---|---|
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
| Juan David Escallón Guzmán | 20231020002 | _por completar_ |
| Juan Pablo Sarmiento Ramírez | 20221020138 | _por completar_ |
