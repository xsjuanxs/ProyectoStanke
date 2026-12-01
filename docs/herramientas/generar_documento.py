"""Genera docs/ProyectoFinal_Stanke.docx (Parte 1 · Documentación) con las
salidas REALES de docs/evidencias/ (las produce evidencias_api.sh).

Uso (desde la raíz del repositorio):  python docs/herramientas/generar_documento.py
Luego exportar a PDF desde Word (o con exportar_pdf.ps1).
"""
import re
from pathlib import Path

from docx import Document
from docx.enum.table import WD_TABLE_ALIGNMENT
from docx.enum.text import WD_ALIGN_PARAGRAPH, WD_BREAK
from docx.oxml import OxmlElement
from docx.oxml.ns import qn
from docx.shared import Cm, Pt, RGBColor

RAIZ = Path(__file__).resolve().parents[2]
EVI = RAIZ / "docs" / "evidencias"
OUT = RAIZ / "docs" / "ProyectoFinal_Stanke.docx"
REPO = "https://github.com/xsjuanxs/ProyectoStanke"

AZUL = RGBColor(0x1F, 0x3A, 0x5F)
FUENTE, MONO = "Calibri", "Consolas"


# ---------------------------------------------------------------------------
# Formato
# ---------------------------------------------------------------------------

def shade(cell, color):
    tcPr = cell._tc.get_or_add_tcPr()
    shd = OxmlElement("w:shd")
    shd.set(qn("w:val"), "clear"); shd.set(qn("w:color"), "auto"); shd.set(qn("w:fill"), color)
    tcPr.append(shd)


def margins(table, v=60, h=100):
    mar = OxmlElement("w:tblCellMar")
    for side, val in (("top", v), ("bottom", v), ("left", h), ("right", h)):
        el = OxmlElement(f"w:{side}"); el.set(qn("w:w"), str(val)); el.set(qn("w:type"), "dxa")
        mar.append(el)
    table._tbl.tblPr.append(mar)


def runs(p, text, size=None, color=None):
    """Texto con **negrita** y `código`."""
    for part in re.split(r"(\*\*[^*]+\*\*|`[^`]+`)", text):
        if not part:
            continue
        if part.startswith("**"):
            r = p.add_run(part[2:-2]); r.bold = True
        elif part.startswith("`"):
            r = p.add_run(part[1:-1]); r.font.name = MONO
            r._element.get_or_add_rPr().get_or_add_rFonts().set(qn("w:eastAsia"), MONO)
            r.font.size = Pt((size or 10.5) - 1)
        else:
            r = p.add_run(part)
        if size and not part.startswith("`"):
            r.font.size = Pt(size)
        if color:
            r.font.color.rgb = color
    return p


def para(doc, text, size=None, after=6, align=None):
    p = runs(doc.add_paragraph(), text, size=size)
    p.paragraph_format.space_after = Pt(after)
    if align is not None:
        p.alignment = align
    return p


def bullets(doc, items, size=None):
    for it in items:
        p = runs(doc.add_paragraph(style="List Bullet"), it, size=size)
        p.paragraph_format.space_after = Pt(2)


def heading(doc, text, level):
    h = doc.add_heading(text, level)
    for r in h.runs:
        r.font.color.rgb = AZUL; r.font.name = FUENTE
    return h


def code(doc, text, size=7.5):
    t = doc.add_table(rows=1, cols=1)
    t.style = "Table Grid"; t.alignment = WD_TABLE_ALIGNMENT.CENTER
    margins(t, 80, 120)
    c = t.rows[0].cells[0]; shade(c, "F4F6F9")
    for i, line in enumerate(text.rstrip("\n").split("\n")):
        p = c.paragraphs[0] if i == 0 else c.add_paragraph()
        p.paragraph_format.space_after = Pt(0); p.paragraph_format.line_spacing = 1.0
        r = p.add_run(line or " "); r.font.name = MONO; r.font.size = Pt(size)
        r._element.get_or_add_rPr().get_or_add_rFonts().set(qn("w:eastAsia"), MONO)
        if line.startswith(("ERROR:", "HTTP 4", '{"error"')) or "HTTP 400" in line:
            r.font.color.rgb = RGBColor(0xB0, 0x00, 0x20); r.bold = True
        elif line.startswith(("NOTICE:", "HTTP 2")) or "HTTP 201" in line:
            r.font.color.rgb = RGBColor(0x1B, 0x5E, 0x20); r.bold = line.startswith("HTTP")
        elif line.startswith("==="):
            r.font.color.rgb = AZUL; r.bold = True
    doc.add_paragraph().paragraph_format.space_after = Pt(2)


def table(doc, headers, rows, widths, size=9):
    t = doc.add_table(rows=1, cols=len(headers))
    t.style = "Table Grid"; t.alignment = WD_TABLE_ALIGNMENT.CENTER
    margins(t)
    tr = t.rows[0]._tr.get_or_add_trPr(); el = OxmlElement("w:tblHeader"); tr.append(el)
    for i, h in enumerate(headers):
        c = t.rows[0].cells[i]; shade(c, "1F3A5F")
        r = c.paragraphs[0].add_run(h); r.bold = True; r.font.size = Pt(size)
        r.font.color.rgb = RGBColor(0xFF, 0xFF, 0xFF)
    for k, row in enumerate(rows):
        cells = t.add_row().cells
        for i, val in enumerate(row):
            if k % 2:
                shade(cells[i], "F2F5F9")
            for j, v in enumerate(val if isinstance(val, list) else [val]):
                p = cells[i].paragraphs[0] if j == 0 else cells[i].add_paragraph()
                p.paragraph_format.space_after = Pt(1)
                runs(p, v, size=size)
    for row in t.rows:
        for i, w in enumerate(widths):
            row.cells[i].width = Cm(w)
    doc.add_paragraph().paragraph_format.space_after = Pt(2)
    return t


def numero_pagina(section):
    p = section.footer.paragraphs[0]; p.alignment = WD_ALIGN_PARAGRAPH.CENTER
    for tipo, texto in (("begin", None), (None, "PAGE"), ("end", None)):
        r = p.add_run()
        if tipo:
            f = OxmlElement("w:fldChar"); f.set(qn("w:fldCharType"), tipo); r._r.append(f)
        else:
            it = OxmlElement("w:instrText"); it.set(qn("xml:space"), "preserve"); it.text = texto
            r._r.append(it)
        r.font.size = Pt(9)


def evidencia(nombre):
    return (EVI / nombre).read_text(encoding="utf-8")


def bloque(texto, desde, hasta=None):
    """Fragmento de una evidencia entre dos marcas '=== n.'"""
    i = texto.index(desde)
    j = texto.index(hasta, i) if hasta else len(texto)
    return texto[i:j].rstrip()


# ---------------------------------------------------------------------------
# Documento
# ---------------------------------------------------------------------------

def build():
    doc = Document()
    st = doc.styles["Normal"]; st.font.name = FUENTE; st.font.size = Pt(10.5)
    st.element.rPr.rFonts.set(qn("w:eastAsia"), FUENTE)
    for s in doc.sections:
        s.top_margin = s.bottom_margin = Cm(2.2); s.left_margin = s.right_margin = Cm(2.3)

    # ---------------- Portada ----------------
    for _ in range(5):
        doc.add_paragraph()
    para(doc, "BASES DE DATOS AVANZADAS", 13, align=WD_ALIGN_PARAGRAPH.CENTER).runs[0].bold = True
    p = para(doc, "Stanke", 34, after=2, align=WD_ALIGN_PARAGRAPH.CENTER)
    p.runs[0].bold = True; p.runs[0].font.color.rgb = AZUL
    para(doc, "Plataforma de gestión y distribución digital de videojuegos", 14, align=WD_ALIGN_PARAGRAPH.CENTER)
    para(doc, "Proyecto final · Parte 1: Documentación", 12, after=40, align=WD_ALIGN_PARAGRAPH.CENTER)
    for linea in ["**Integrantes**",
                  "Juan David Escallón Guzmán · 20231020002",
                  "Juan Pablo Sarmiento Ramírez · 20221020138",
                  "", f"Repositorio: {REPO}", "1 de diciembre de 2026"]:
        para(doc, linea, 11, after=2, align=WD_ALIGN_PARAGRAPH.CENTER)
    doc.add_paragraph().add_run().add_break(WD_BREAK.PAGE)

    # ---------------- 1.1 ----------------
    heading(doc, "1.1 Descripción del sistema", 1)
    para(doc, "**Problema.** Los estudios de videojuegos necesitan un canal para vender sus "
              "juegos digitales sin intermediarios costosos, y los jugadores necesitan un lugar confiable donde "
              "comprar con un saldo prepagado, conservar lo que compran y opinar sobre ello. En una venta digital "
              "no hay inventario que agotar: el riesgo está en el dinero. Un cobro sin entrega, una entrega sin "
              "cobro o una compra duplicada por un doble clic son los errores que el sistema no puede cometer.")
    para(doc, "**Usuarios.** **Jugadores**, que recargan saldo, buscan, compran, reembolsan, reseñan y guardan "
              "deseos; **desarrolladores**, que publican juegos, cambian precios y consultan sus ventas; y "
              "**administradores**, que aprueban o retiran juegos, crean promociones y gestionan cuentas y géneros.")
    para(doc, "**Funcionalidades principales.**", after=2)
    bullets(doc, [
        "Compra de uno o varios videojuegos en **una sola transacción**, con la mejor promoción vigente (caso principal).",
        "Reembolso de compras de menos de 14 días; recarga de saldo.",
        "Catálogo con precio vigente, géneros, calificación y ventas; búsqueda por texto, género y precio máximo.",
        "Publicación de videojuegos con géneros e imágenes; historial de cambios de precio (auditoría por trigger).",
        "Promociones por porcentaje y periodo; top 10 de más vendidos; reporte de ventas por desarrollador.",
        "Biblioteca, lista de deseos, reseñas (solo de juegos propios) y recomendaciones por género.",
    ])
    para(doc, "**Arquitectura.** PostgreSQL 18 con 14 tablas, 7 procedimientos/funciones de negocio, 5 triggers, "
              "4 vistas y 3 funciones con subconsulta (`sql/01` a `05`). Una API REST en Spring Boot 4 con "
              "JdbcTemplate (`api/`) expone 47 endpoints y sirve una interfaz web (HTML + JavaScript) que solo "
              "habla con la API. Los errores de la base llegan al usuario con su mensaje: "
              "`RAISE EXCEPTION` → HTTP 400, restricciones y triggers → HTTP 409, id inexistente → HTTP 404.")
    para(doc, "**Datos de prueba.** El catálogo usa 11 juegos reales de Steam (ELDEN RING, Portal 2, Stellaris, "
              "Resident Evil 2, entre otros) de 5 estudios (FromSoftware, Valve, Klei, Paradox y Capcom), con sus "
              "portadas oficiales guardadas como URL en `imagen_videojuego`. Precios, compras y reseñas son de prueba.")

    # ---------------- 1.2 ----------------
    heading(doc, "1.2 Casos de uso", 1)
    para(doc, "Se conservan los identificadores RF/RN de las entregas anteriores donde aplican. "
              "El caso de uso principal (diseño transaccional de la Entrega 2) es **CU-04 · Comprar videojuegos**.",
         after=4)
    P = "**★ CU-04**"
    table(doc, ["#", "Caso de uso", "Actor", "Descripción", "Implementación"], [
        ["CU-01", "Registrar cuenta", "Visitante / Admin", "Crea un usuario con correo único y contraseña cifrada (BCrypt).", "`POST /usuarios`"],
        ["CU-02", "Recargar saldo", "Jugador", "Suma saldo a la cuenta de un jugador activo, con bloqueo de su fila.", "`pr_recargar_saldo`"],
        ["CU-03", "Buscar en el catálogo (RF-05)", "Jugador", "Filtra juegos publicados por texto, género y precio vigente máximo.", "`fn_buscar_videojuegos` (subconsulta)"],
        [P, "**Comprar videojuegos (RF-06) · PRINCIPAL**", "Jugador", "Compra uno o varios juegos con su saldo y la mejor promoción vigente; todo o nada.", "`pr_comprar_videojuegos`"],
        ["CU-05", "Reembolsar compra (RF-17)", "Jugador", "Devuelve el monto de una compra de menos de 14 días y retira el juego de la biblioteca.", "`pr_reembolsar_compra`"],
        ["CU-06", "Consultar biblioteca y compras", "Jugador", "Muestra los juegos que posee y su historial de compras.", "vistas `v_biblioteca_jugador`, `v_compras_detalle`"],
        ["CU-07", "Gestionar lista de deseos", "Jugador", "Agrega o quita juegos; la compra los saca de la lista.", "`/usuarios/{id}/deseos`"],
        ["CU-08", "Reseñar videojuego", "Jugador", "Califica de 1 a 5 un juego que posee (una reseña por juego).", "trigger RN-15"],
        ["CU-09", "Ver recomendaciones", "Jugador", "Sugiere juegos no comprados de los géneros que ya juega.", "`fn_recomendaciones` (subconsulta)"],
        ["CU-10", "Publicar videojuego (RF-03)", "Desarrollador", "Registra juego, géneros e imágenes en una operación; queda pendiente.", "`pr_publicar_videojuego`"],
        ["CU-11", "Cambiar precio y ver historial (RF-04)", "Desarrollador", "Todo cambio de precio queda auditado con valor anterior y nuevo.", "trigger RN-16"],
        ["CU-12", "Reporte de ventas (RF-15)", "Desarrollador", "Copias vendidas, reembolsadas e ingresos por juego en un periodo.", "`fn_reporte_ventas_desarrollador`"],
        ["CU-13", "Aprobar o retirar videojuego (RF-13)", "Administrador", "Cambia el estado pendiente → publicado → retirado.", "`PUT /videojuegos/{id}`"],
        ["CU-14", "Crear promoción (RF-14)", "Administrador", "Crea un descuento (1–90 %) con periodo y juegos en una operación.", "`pr_crear_promocion`"],
        ["CU-15", "Gestionar usuarios, géneros y estudios", "Administrador", "CRUD con validación de restricciones (409 si se violan).", "CRUD REST"],
        ["CU-16", "Ver más vendidos y mejores compradores", "Administrador", "Top 10 de ventas y jugadores que gastan más que el promedio.", "`v_top_vendidos`, `fn_jugadores_sobre_promedio`"],
    ], [1.3, 3.6, 2.3, 6.0, 3.6], size=8.5)

    # ---------------- 1.3 ----------------
    heading(doc, "1.3 Diagrama entidad-relación", 1)
    para(doc, "Coincide con `sql/01_create.sql` (14 tablas). Notación pata de gallo; PK, FK y UK marcadas en cada "
              "tabla. Fuente Mermaid en `docs/diagrama_er.mmd`.", after=4)
    doc.add_picture(str(RAIZ / "docs" / "diagrama_er.png"), width=Cm(16.4))
    doc.paragraphs[-1].alignment = WD_ALIGN_PARAGRAPH.CENTER
    table(doc, ["Relación", "Cardinalidad", "Cómo se implementa"], [
        ["usuario — desarrollador", "1 : 1 (opcional)", "`desarrollador.usuario_id` FK + UNIQUE"],
        ["desarrollador — videojuego", "1 : N", "`videojuego.desarrollador_id` FK, ON DELETE RESTRICT"],
        ["videojuego — genero", "N : M", "`videojuego_genero` (PK compuesta)"],
        ["videojuego — promocion", "N : M", "`promocion_videojuego` (PK compuesta)"],
        ["usuario — videojuego (posee)", "N : M", "`biblioteca` (PK compuesta), la llena el trigger RN-14"],
        ["usuario — videojuego (desea)", "N : M", "`lista_deseos` (PK compuesta)"],
        ["usuario — compra — videojuego", "1 : N y N : 1", "`compra` con id propio: se puede comprar, reembolsar y recomprar"],
        ["usuario — resena — videojuego", "1 : N y N : 1", "`resena` con UNIQUE (usuario, videojuego)"],
        ["videojuego — imagen / historial_precio", "1 : N", "FK `videojuego_id` en cada tabla"],
        ["usuario — usuario (amistad)", "N : M reflexiva", "`amistad` con CHECK de distintos e índice único por pareja"],
    ], [5.2, 3.0, 8.6], size=8.5)

    # ---------------- 1.4 ----------------
    heading(doc, "1.4 Caso de uso principal: transacción", 1)
    para(doc, "**CU-04 · Comprar videojuegos.** El jugador marca uno o varios juegos en la interfaz y pulsa "
              "«Comprar». La interfaz envía `POST /compras {\"usuarioId\":9,\"videojuegoIds\":[8,5,2]}`; la API "
              "ejecuta `CALL pr_comprar_videojuegos(9, ARRAY[8,5,2], NULL)`, que llama a "
              "`pr_comprar_videojuego` por cada juego (la lógica de RF-06 de la Entrega 2, sin cambios).")
    heading(doc, "Cómo se ejecuta como una sola transacción y por qué", 3)
    bullets(doc, [
        "**CALL a un procedimiento**, no `@Transactional`. JdbcTemplate trabaja en autocommit, y PostgreSQL ejecuta "
        "una sentencia `CALL` completa como una transacción: si cualquier paso lanza un error, se deshace todo lo "
        "que hizo el CALL, incluidas las compras de los juegos anteriores del carrito.",
        "Se eligió así porque las reglas, los bloqueos y el cálculo del precio ya vivían en la base (Entrega 2): "
        "la compra se comporta igual desde la API que desde pgAdmin, se hace en **un solo viaje de red** y no queda "
        "una transacción abierta en Java mientras se valida. Con `@Transactional` habría que repetir en Java las "
        "validaciones y mantener la conexión abierta entre varias sentencias.",
        "Cada juego ejecuta: bloquear y validar al jugador → validar el juego (publicado, no comprado) → precio con "
        "la mejor promoción → `UPDATE usuario SET saldo = saldo - monto` → `INSERT INTO compra` (triggers RN-12 y "
        "RN-13 BEFORE, RN-14 AFTER que inserta en `biblioteca`) → `DELETE FROM lista_deseos`.",
        "Respuesta de la API: **201** con las compras y el saldo restante; **400** con el mensaje del "
        "`RAISE EXCEPTION` (regla de negocio); **409** si salta una restricción o un trigger (código 23xxx).",
    ])
    heading(doc, "Qué filas se bloquean y qué problema de concurrencia evita", 3)
    bullets(doc, [
        "`SELECT … FROM usuario WHERE id = ? FOR UPDATE`: la fila del jugador, **antes** de validar saldo y biblioteca. "
        "Se mantiene hasta el COMMIT, así que una segunda compra, recarga o reembolso del mismo jugador espera.",
        "`SELECT … FROM videojuego WHERE id = ? FOR SHARE`: cada juego del carrito. Otros jugadores lo pueden comprar "
        "a la vez, pero nadie puede cambiar su precio ni retirarlo mientras dura la compra.",
        "Problema evitado: **compra duplicada y actualización perdida del saldo** (doble clic o dos pestañas). Sin el "
        "bloqueo, dos sesiones verían el juego fuera de la biblioteca y el mismo saldo, y ambas cobrarían. Con él, la "
        "segunda sesión espera, luego ve el juego ya comprado y falla con un mensaje claro. Nivel de aislamiento: "
        "READ COMMITTED; basta porque la decisión se toma después de tomar el bloqueo, y la PK de `biblioteca` "
        "impide el duplicado aunque algo fallara. Todos los procedimientos bloquean primero al usuario, por lo que "
        "no se forman ciclos de espera (deadlocks).",
    ])
    para(doc, "Prueba real por la API: dos `POST /compras` simultáneos del mismo juego para Sebastián (15). "
              "Uno responde 201 y el otro 400; queda una sola compra y un solo descuento (75.00 − 34.99 = 40.01):", after=3)
    code(doc, evidencia("concurrencia_api.txt"))

    heading(doc, "Evidencia del rollback: falla a mitad de camino", 3)
    para(doc, "Luis (usuario 9, saldo 120.00) intenta comprar desde la interfaz el carrito [8, 5, 2]. Los juegos 8 "
              "y 5 se compran (se descuenta el saldo, se insertan las compras, el trigger RN-14 los agrega a la "
              "biblioteca y el 8 sale de la lista de deseos); el 2 ya está en su biblioteca, así que el tercer paso "
              "lanza `RAISE EXCEPTION` y todo se deshace. Salidas reales (`docs/evidencias/rollback_api.txt`):",
         after=3)
    rb = evidencia("rollback_api.txt")
    code(doc, bloque(rb, "=== 1.", "=== 4."))
    para(doc, "La petición sí llegó a mitad de camino: el mismo CALL ejecutado en psql muestra los NOTICE de las dos "
              "compras registradas antes del error. Además, la compra correcta siguiente recibe los id 35 y 36 "
              "(no 31): las secuencias IDENTITY no se devuelven en un ROLLBACK, lo que prueba que las filas "
              "llegaron a insertarse y luego se deshicieron.", after=3)
    code(doc, bloque(rb, "=== 4.", "=== 5."))
    para(doc, "En la interfaz, el error aparece en rojo tal como lo devuelve la API: "
              "«HTTP 400 · El usuario 9 ya tiene \"Portal 2\" en su biblioteca», junto con el aviso "
              "«No se registró ninguna compra».")

    # ---------------- Anexo ----------------
    heading(doc, "Anexo · Dónde se cumple cada requerimiento técnico", 1)
    table(doc, ["Req.", "Dónde"], [
        ["R1 · BD relacional", "14 tablas con FK, CHECK, UNIQUE y NOT NULL (`sql/01_create.sql`); los scripts 01→05 corren sin errores sobre una base vacía (`docs/evidencias/ejecucion_scripts.txt`)."],
        ["R2 · CRUD", "Usuarios, desarrolladores, géneros, videojuegos, reseñas y promociones con GET/POST/PUT/DELETE; 200/201/204, 404 y 409 (`docs/evidencias/api_pruebas.txt`)."],
        ["R3 · Procedimientos", "RF-03, RF-06, RF-14 y RF-17 se llaman desde la API (`POST /videojuegos`, `/compras`, `/promociones`, `/compras/{id}/reembolso`), además de la recarga y el reporte RF-15. Sus RAISE llegan con su mensaje (400)."],
        ["R4 · Triggers", "BEFORE RN-15 rechaza `POST /resenas` (409); AFTER RN-16 escribe en `historial_precio` con `PUT /videojuegos/{id}`; AFTER RN-14 escribe en `biblioteca` con `POST /compras`."],
        ["R5 · Subconsulta", "`GET /catalogo/buscar` (EXISTS), `/usuarios/{id}/recomendaciones` (IN + NOT EXISTS), `/usuarios/top-compradores` (FROM + WHERE)."],
        ["R6 · Vista", "`v_catalogo`, `v_top_vendidos`, `v_compras_detalle`, `v_biblioteca_jugador`, todas con JOIN y usadas por endpoints."],
        ["R7 · Índices", "7 índices en `sql/05_indices.sql`, cada uno con el comentario de la consulta que lo justifica."],
        ["R8 · Transacción", "`POST /compras` → `CALL pr_comprar_videojuegos` (sección 1.4)."],
        ["R9 · Interfaz", "`http://localhost:8080/`: lista el catálogo, ejecuta la compra y muestra los errores de la API con su código HTTP."],
    ], [3.4, 13.4], size=8.5)

    numero_pagina(doc.sections[0])
    doc.save(OUT)
    print("Generado", OUT)


if __name__ == "__main__":
    build()
