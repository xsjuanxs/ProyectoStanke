# stanke-api · Taller Spring Boot (Sesión 2, Parte 2)

Caso de uso **RF-06 · Comprar un videojuego** con Spring Boot + JdbcTemplate.
Tablas: `usuario`, `videojuego` (principal) y `compra`.

## Cómo ejecutar

1. En pgAdmin o psql: `CREATE DATABASE stanke_taller;` y ejecutar completo `sql/stanke_taller.sql`
   (crea las tablas, los datos de prueba y el procedimiento `pr_comprar_videojuego`).
2. En `src/main/resources/application.properties` poner el puerto y la contraseña de su PostgreSQL
   (no suban su contraseña real al repositorio).
3. Abrir la carpeta en VS Code y dar **Run** sobre `StankeApplication.main`
   (o `mvn spring-boot:run`). Debe aparecer `Tomcat started on port 8080`.

## Endpoints

| Método y ruta | Qué hace | Códigos |
|---|---|---|
| `GET /videojuegos` | Lista todos | 200 |
| `GET /videojuegos/{id}` | Uno por id | 200 · 404 |
| `POST /videojuegos` + JSON | Crea | 201 · 409 |
| `PUT /videojuegos/{id}` + JSON | Actualiza | 200 · 404 · 409 |
| `DELETE /videojuegos/{id}` | Elimina | 204 · 404 · 409 |
| `GET /compras` · `GET /compras/{id}` | Consulta compras | 200 · 404 |
| `POST /compras` + JSON | INSERT directo | 201 · 409 (FK/CHECK) |
| `POST /compras/comprar` + `{"usuarioId":3,"videojuegoId":2}` | `CALL pr_comprar_videojuego` | 201 · 400 |

El script se debe volver a ejecutar antes de repetir las pruebas, para que los ids coincidan con las evidencias.
