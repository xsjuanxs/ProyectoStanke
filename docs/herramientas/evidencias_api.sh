#!/usr/bin/env bash
# =====================================================================
# Genera las evidencias del documento (sección 1.4 y pruebas de la API).
#
# 1. Recrea la base "stanke" con sql/01..05 (¡borra la base si existe!).
# 2. Necesita la API corriendo contra esa base en $API (por defecto
#    http://localhost:8080). Como la base se recrea, conviene arrancar la
#    API DESPUÉS del paso 1, o reiniciarla: el script espera a que responda.
# 3. Guarda las salidas reales en docs/evidencias/.
#
# Uso (Git Bash, desde la raíz del repositorio):
#   PSQL="/c/Program Files/PostgreSQL/18/bin/psql" PGHOST=localhost PGPORT=5432 \
#   PGUSER=postgres PGPASSWORD=*** bash docs/herramientas/evidencias_api.sh
# =====================================================================
set -u
cd "$(dirname "$0")/../.."
PSQL="${PSQL:-psql}"
DB="${DB:-stanke}"
API="${API:-http://localhost:8080}"
OUT=docs/evidencias
export PGCLIENTENCODING=UTF8
mkdir -p "$OUT"

sql()  { "$PSQL" -d "$DB" -X -P footer=off "$@"; }
# Muestra la petición, el código HTTP y el cuerpo de la respuesta
pedir() {
  local metodo=$1 ruta=$2 cuerpo=${3:-}
  echo "\$ curl -X $metodo $ruta ${cuerpo:+-d '$cuerpo'}"
  if [ -n "$cuerpo" ]; then
    curl -s -w '\nHTTP %{http_code}\n' -X "$metodo" "$API$ruta" -H 'Content-Type: application/json' -d "$cuerpo"
  else
    curl -s -w '\nHTTP %{http_code}\n' -X "$metodo" "$API$ruta"
  fi
  echo
}

# ---------------------------------------------------------------------
# 1. Base desde cero
# ---------------------------------------------------------------------
"$PSQL" -d postgres -q -c "DROP DATABASE IF EXISTS $DB WITH (FORCE);" -c "CREATE DATABASE $DB;" || exit 1
{
  "$PSQL" -d postgres -At -c "SELECT version();"
  for f in 01_create 02_datos 03_procedimientos_triggers 04_vistas_subconsultas 05_indices; do
    "$PSQL" -d "$DB" -q -v ON_ERROR_STOP=1 -f "sql/$f.sql" 2>&1 | grep -v -e 'omitiendo' -e 'skipping'
    echo "sql/$f.sql -> código de salida ${PIPESTATUS[0]}"
  done
} > "$OUT/ejecucion_scripts.txt"
cat "$OUT/ejecucion_scripts.txt"

echo "Esperando la API en $API ..."
for i in $(seq 1 60); do curl -s -o /dev/null "$API/generos" && break; sleep 1; done

# ---------------------------------------------------------------------
# 2. Sección 1.4 · rollback de una compra que falla a mitad de camino
#    Carrito de Luis (9): [8, 5, 2]
#      8 Half-Life 2      → se compra (y sale de su lista de deseos)
#      5 Resident Evil 2  → se compra
#      2 Portal 2         → YA lo tiene → RAISE EXCEPTION → se deshace todo
# ---------------------------------------------------------------------
ANTES="SELECT id, nombre, saldo FROM usuario WHERE id = 9;
SELECT count(*) AS compras_de_luis, max(id) AS ultima_compra FROM compra WHERE usuario_id = 9;
SELECT usuario_id, videojuego_id FROM biblioteca WHERE usuario_id = 9 AND videojuego_id IN (8, 5) ORDER BY 2;
SELECT usuario_id, videojuego_id FROM lista_deseos WHERE usuario_id = 9 ORDER BY 2;"
{
  echo "=== 1. Estado ANTES (pgAdmin / psql)"
  sql -c "$ANTES"
  echo "=== 2. Petición desde la interfaz: comprar [8, 5, 2] en una transacción"
  pedir POST /compras '{"usuarioId":9,"videojuegoIds":[8,5,2]}'
  echo "=== 3. Estado DESPUÉS: idéntico (saldo, compras, biblioteca y lista de deseos)"
  sql -c "$ANTES"
  echo "=== 4. Prueba de que SÍ llegó a mitad de camino: el mismo CALL en psql muestra"
  echo "===    los NOTICE de las dos compras que se registraron antes del error"
  sql -c "CALL pr_comprar_videojuegos(9, ARRAY[8, 5, 2]::BIGINT[], NULL);" 2>&1
  echo
  echo "=== 5. La compra correcta [8, 5] funciona. Los id saltan porque las"
  echo "===    secuencias IDENTITY no se devuelven en un ROLLBACK: las compras de los"
  echo "===    intentos fallidos llegaron a insertarse y luego se deshicieron."
  pedir POST /compras '{"usuarioId":9,"videojuegoIds":[8,5]}'
  sql -c "$ANTES"
} > "$OUT/rollback_api.txt" 2>&1

# ---------------------------------------------------------------------
# 3. Concurrencia por la API: dos peticiones simultáneas del mismo carrito
#    para Sebastián (15). FOR UPDATE sobre su fila serializa las compras.
# ---------------------------------------------------------------------
{
  echo "=== Antes"
  sql -c "SELECT id, nombre, saldo FROM usuario WHERE id = 15;"
  echo "=== Dos POST /compras simultáneos {\"usuarioId\":15,\"videojuegoIds\":[9]}"
  for n in A B; do
    ( r=$(curl -s -w ' HTTP %{http_code}' -X POST "$API/compras" -H 'Content-Type: application/json' \
            -d '{"usuarioId":15,"videojuegoIds":[9]}'); echo "Petición $n -> $r" ) &
  done
  wait
  echo
  echo "=== Después: una sola compra y un solo descuento"
  sql -c "SELECT id, nombre, saldo FROM usuario WHERE id = 15;" \
      -c "SELECT id, usuario_id, videojuego_id, monto, estado FROM compra WHERE usuario_id = 15 AND videojuego_id = 9;"
} > "$OUT/concurrencia_api.txt" 2>&1

# ---------------------------------------------------------------------
# 4. Requerimientos técnicos probados por la API (R2-R6)
# ---------------------------------------------------------------------
{
  echo "######## R2 · CRUD y códigos HTTP"
  pedir GET /generos/3
  pedir GET /generos/999
  pedir POST /generos '{"nombre":"Plataformas","descripcion":"Saltos y precision"}'
  pedir POST /generos '{"nombre":"Plataformas"}'
  pedir PUT /generos/9 '{"nombre":"Plataformas 2D","descripcion":"Saltos y precision"}'
  pedir PUT /generos/999 '{"nombre":"X"}'
  pedir DELETE /generos/9
  pedir DELETE /generos/9
  pedir DELETE /generos/1
  pedir POST /usuarios '{"nombre":"Prueba","correo":"carlos.perez@gmail.com","contrasena":"clave123","rol":"jugador"}'
  pedir POST /usuarios '{"nombre":"Prueba","correo":"prueba@stanke.co","contrasena":"clave123","rol":"pirata"}'

  echo "######## R3 · Procedimientos llamados desde la API (RAISE EXCEPTION -> 400)"
  pedir POST /videojuegos '{"desarrolladorId":5,"titulo":"Selva Neon","descripcion":"Plataformas en la selva","precio":19.99,"fechaLanzamiento":"2026-12-15","generoIds":[1,6],"imagenes":["https://img.stanke.co/selva/1.png"]}'
  pedir POST /videojuegos '{"desarrolladorId":5,"titulo":"Otro juego","precio":9.99,"generoIds":[99]}'
  pedir POST /promociones '{"nombre":"Navidad","descuento":95,"fechaInicio":"2026-12-01T00:00:00-05:00","fechaFin":"2026-12-31T00:00:00-05:00","videojuegoIds":[1]}'
  pedir POST /usuarios/9/recargas '{"monto":-5}'
  pedir POST /compras/1/reembolso '{"usuarioId":7}'
  pedir GET "/desarrolladores/1/reporte-ventas?desde=2026-12-31&hasta=2026-01-01"

  echo "######## R4 · Triggers disparados por la API"
  echo "--- BEFORE (RN-15): reseñar un juego que no está en la biblioteca"
  pedir POST /resenas '{"usuarioId":13,"videojuegoId":1,"calificacion":5,"comentario":"Sin haberlo comprado"}'
  echo "--- AFTER (RN-16): cambiar el precio inserta en historial_precio"
  pedir GET /videojuegos/2/historial-precios
  pedir PUT /videojuegos/2 '{"desarrolladorId":2,"titulo":"Portal 2","descripcion":"Puzles con una pistola de portales y modo cooperativo","precio":14.99,"fechaLanzamiento":"2011-04-18","estado":"publicado"}'
  pedir GET /videojuegos/2/historial-precios
  echo "--- AFTER (RN-14): la compra agrega el juego a la biblioteca (ver rollback_api.txt)"

  echo "######## R5 · Subconsultas"
  pedir GET "/catalogo/buscar?generoId=1&precioMax=30"
  pedir GET /usuarios/9/recomendaciones
  pedir GET /usuarios/top-compradores

  echo "######## R6 · Vistas"
  pedir GET "/catalogo/top-vendidos?limite=5"
  pedir GET /usuarios/9/biblioteca
} > "$OUT/api_pruebas.txt" 2>&1

# ---------------------------------------------------------------------
# 5. Pruebas SQL (06_pruebas.sql) sobre una base aparte
# ---------------------------------------------------------------------
"$PSQL" -d postgres -q -c "DROP DATABASE IF EXISTS ${DB}_pruebas WITH (FORCE);" -c "CREATE DATABASE ${DB}_pruebas;"
for f in 01_create 02_datos 03_procedimientos_triggers 04_vistas_subconsultas 05_indices; do
  "$PSQL" -d "${DB}_pruebas" -q -v ON_ERROR_STOP=1 -f "sql/$f.sql" >/dev/null 2>&1
done
"$PSQL" -d "${DB}_pruebas" -X -e -f sql/06_pruebas.sql > "$OUT/salida_06_pruebas.txt" 2>&1
"$PSQL" -d postgres -q -c "DROP DATABASE ${DB}_pruebas;"

echo "Listo: revise $OUT/"
