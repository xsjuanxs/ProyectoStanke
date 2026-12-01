/* =====================================================================
 * Stanke · interfaz web
 * Usa SOLO la API REST (fetch). Nunca se conecta a la base de datos.
 * Todo error de la API se muestra tal cual: "HTTP <código> · <mensaje>".
 * ===================================================================== */

// La interfaz la sirve la misma API (http://localhost:8080/), así que las rutas
// son relativas. Si se abre el archivo directamente (file://) se usa
// http://localhost:8080; desde otro servidor: index.html?api=http://host:puerto
// (la API tiene CORS habilitado).
const API = new URLSearchParams(location.search).get("api")
  || (location.protocol === "file:" ? "http://localhost:8080" : "");

document.getElementById("api-url").textContent = API || location.origin;

/* ---------------------------------------------------------------------
 * Llamadas a la API y mensajes
 * ------------------------------------------------------------------- */

/** fetch + JSON. Si la respuesta no es 2xx lanza {status, mensaje} con el texto de la API. */
async function api(metodo, ruta, cuerpo) {
  const opciones = { method: metodo, headers: {} };
  if (cuerpo !== undefined) {
    opciones.headers["Content-Type"] = "application/json";
    opciones.body = JSON.stringify(cuerpo);
  }
  let resp;
  try {
    resp = await fetch(API + ruta, opciones);
  } catch (e) {
    throw { status: 0, mensaje: "No se pudo conectar con la API (" + (API || location.origin) + "). ¿Está corriendo?" };
  }
  const texto = await resp.text();
  const datos = texto ? JSON.parse(texto) : null;
  if (!resp.ok) {
    throw { status: resp.status, mensaje: (datos && datos.error) || resp.statusText };
  }
  return datos;
}

const caja = document.getElementById("mensaje");
const cajaTexto = document.getElementById("mensaje-texto");
document.getElementById("mensaje-cerrar").onclick = () => caja.classList.add("oculto");

function mostrarOk(texto) {
  caja.className = "mensaje ok";
  cajaTexto.textContent = texto;
}

/** Muestra el error que devolvió la API, con su código HTTP, sin reemplazar el mensaje. */
function mostrarError(err) {
  caja.className = "mensaje error";
  cajaTexto.textContent = err && err.status !== undefined
    ? (err.status ? "HTTP " + err.status + " · " : "") + err.mensaje
    : String(err);
}

/** Ejecuta una acción y muestra su error si falla. */
async function intentar(accion) {
  try { return await accion(); }
  catch (e) { mostrarError(e); return undefined; }
}

/* ---------------------------------------------------------------------
 * Utilidades de presentación
 * ------------------------------------------------------------------- */

const esc = (v) => String(v ?? "").replace(/[&<>"']/g,
  (c) => ({ "&": "&amp;", "<": "&lt;", ">": "&gt;", '"': "&quot;", "'": "&#39;" }[c]));
const dinero = (v) => v === null || v === undefined || v === "" ? "—" : Number(v).toFixed(2);
const fecha = (v) => {
  if (!v) return "—";
  if (/^\d{4}-\d{2}-\d{2}$/.test(v)) return v;                       // DATE
  const d = new Date(v);
  return isNaN(d) ? v : d.toLocaleString("es-CO", { dateStyle: "short", timeStyle: "short" });
};

/**
 * Pinta una tabla. columnas: [{t: "Título", v: fila => html, num: true}]
 * Los valores se escapan salvo que la columna use html: true.
 */
function tabla(el, columnas, filas, vacio = "Sin datos") {
  const cab = "<tr>" + columnas.map(c => `<th class="${c.num ? "num" : ""}">${esc(c.t)}</th>`).join("") + "</tr>";
  const cuerpo = filas.length
    ? filas.map(f => "<tr>" + columnas.map(c => {
        const valor = c.v(f);
        return `<td class="${c.num ? "num" : ""} ${c.clase || ""}">${c.html ? valor : esc(valor)}</td>`;
      }).join("") + "</tr>").join("")
    : `<tr><td class="vacio" colspan="${columnas.length}">${esc(vacio)}</td></tr>`;
  el.innerHTML = cab + cuerpo;
}

function precioHtml(j) {
  return Number(j.descuento) > 0
    ? `<span class="tachado">${dinero(j.precio)}</span><b>${dinero(j.precioVigente)}</b> <span class="etiqueta verde">-${Number(j.descuento)}%</span>`
    : dinero(j.precioVigente ?? j.precio);
}

/**
 * Imágenes de los juegos: salen de la tabla imagen_videojuego a través de la
 * API (GET /videojuegos/{id} → "imagenes", en orden). La 1 es la portada y
 * la 2 el banner; son URL públicas de Steam y se cargan en vivo.
 * Si un juego no tiene imágenes (o no hay internet) se usa una portada genérica.
 */
const GENERICA = "img/juegos/_generica.svg";
let imagenesPorTitulo = {};     // título → [url portada, url banner, ...]

async function cargarImagenes() {
  const juegos = await api("GET", "/videojuegos");
  const detalles = await Promise.all(juegos.map(j => api("GET", `/videojuegos/${j.id}`)));
  imagenesPorTitulo = Object.fromEntries(detalles.map(d => [d.titulo, d.imagenes || []]));
}

const portada = (titulo) => (imagenesPorTitulo[titulo] || [])[0] || GENERICA;
const banner = (titulo) => { const i = imagenesPorTitulo[titulo] || []; return i[1] || i[0] || GENERICA; };
const imgPortada = (titulo, clase = "", url = portada(titulo)) =>
  `<img class="${clase}" src="${esc(url)}" alt="" loading="lazy" referrerpolicy="no-referrer" onerror="this.onerror=null;this.src='${GENERICA}'">`;
const conPortada = (titulo) => `<div class="juego-celda">${imgPortada(titulo, "miniatura")}<span>${esc(titulo)}</span></div>`;
const chips = (generos) => (generos || "").split(",").map(g => g.trim()).filter(Boolean)
  .map(g => `<span class="chip">${esc(g)}</span>`).join("");

/** Tarjeta de un juego del catálogo. opciones.comprar agrega los botones de carrito y deseo. */
function tarjeta(j, i, opciones = {}) {
  const enCarrito = opciones.comprar ? carrito.indexOf(j.id) : -1;
  const poseido = opciones.comprar && bibliotecaIds.has(j.id);
  const nota = j.calificacion != null
    ? `<span class="nota">★ ${Number(j.calificacion).toFixed(1)} · ${j.numResenas} reseña(s)</span>`
    : `<span class="nota">Sin reseñas</span>`;
  return `<article class="juego ${enCarrito >= 0 ? "en-carrito" : ""} ${poseido ? "poseido" : ""}" style="--i:${i}">
    <div class="portada">${imgPortada(j.titulo)}
      <div class="insignias">
        ${Number(j.descuento) > 0 ? `<span class="descuento">-${Number(j.descuento)}%</span>` : ""}
        ${poseido ? '<span class="etiqueta verde">En tu biblioteca</span>' : ""}
        ${enCarrito >= 0 ? `<span class="orden" title="Orden en el carrito">${enCarrito + 1}</span>` : ""}
      </div>
    </div>
    <div class="cuerpo">
      <h3>${esc(j.titulo)}</h3>
      <div class="estudio">${esc(j.desarrollador)}</div>
      <div class="chips">${chips(j.generos)}</div>
      ${opciones.comprar ? "" : nota}
      <div class="pie">
        <span class="precio">${precioHtml(j)}</span>
        ${opciones.comprar ? `<div class="botones-tarjeta">
          <button class="mini" data-deseo="${j.id}" title="Agregar a la lista de deseos">♡</button>
          <button class="mini agregar ${enCarrito >= 0 ? "activo" : ""}" data-carrito="${j.id}">${enCarrito >= 0 ? "✓ En carrito" : "+ Carrito"}</button>
        </div>` : `<span class="nota">${j.copiasVendidas} vendidas</span>`}
      </div>
    </div>
  </article>`;
}

/** Saldo con un conteo animado hasta el valor nuevo. */
function animarSaldo(el, valor) {
  const fin = Number(valor);
  const inicio = el.dataset.valor === undefined ? fin : Number(el.dataset.valor);
  el.dataset.valor = fin;
  if (inicio === fin || matchMedia("(prefers-reduced-motion: reduce)").matches) { el.textContent = dinero(fin); return; }
  el.classList.remove("cambio"); void el.offsetWidth; el.classList.add("cambio");
  const t0 = performance.now();
  const paso = (t) => {
    const k = Math.min(1, (t - t0) / 700);
    el.textContent = dinero(inicio + (fin - inicio) * (1 - Math.pow(1 - k, 3)));
    if (k < 1) requestAnimationFrame(paso);
  };
  requestAnimationFrame(paso);
}

/* ---------------------------------------------------------------------
 * Pestañas
 * ------------------------------------------------------------------- */

const cargadores = {};          // pestaña → función que la recarga al abrirla

function abrirPestana(tab) {
  document.querySelectorAll("#pestanas button").forEach(x => x.classList.toggle("activa", x.dataset.tab === tab));
  document.querySelectorAll(".tab").forEach(t => t.classList.toggle("activa", t.id === "tab-" + tab));
  if (cargadores[tab]) cargadores[tab]();
}
document.querySelectorAll("#pestanas button").forEach(b => {
  b.dataset.texto = b.textContent;          // nombre por defecto (algunos roles lo cambian)
  b.onclick = () => abrirPestana(b.dataset.tab);
});

/* =====================================================================
 * SESIÓN · login y vistas por rol
 *
 * POST /auth/login devuelve {id, nombre, correo, rol, saldo, desarrolladorId}.
 * La sesión se guarda en sessionStorage (se pierde al cerrar la pestaña).
 * Cada rol ve sus propias pestañas:
 *   jugador        → tienda (caso de uso principal), catálogo y sus reseñas
 *   desarrollador  → sus videojuegos, sus ventas y el catálogo
 *   administrador  → todos los CRUD, promociones y reportes
 * ===================================================================== */

let sesion = JSON.parse(sessionStorage.getItem("stanke.sesion") || "null");

const PESTANAS = {
  jugador:       ["comprar", "biblioteca", "resenas", "catalogo"],
  desarrollador: ["videojuegos", "reportes", "catalogo"],
  administrador: ["videojuegos", "usuarios", "desarrolladores", "generos", "resenas", "promociones", "reportes", "catalogo"],
};

const NOMBRES_PESTANA = {
  jugador:       { comprar: "Tienda", biblioteca: "Mi biblioteca", resenas: "Mis reseñas" },
  desarrollador: { videojuegos: "Mis videojuegos", reportes: "Mis ventas" },
};

function entrar() {
  document.body.classList.remove("sin-sesion");
  document.getElementById("sesion-nombre").textContent = sesion.nombre;
  const rol = document.getElementById("sesion-rol");
  rol.textContent = sesion.rol;
  rol.className = "etiqueta " + (sesion.rol === "administrador" ? "roja" : sesion.rol === "jugador" ? "verde" : "");

  const visibles = PESTANAS[sesion.rol] || [];
  document.querySelectorAll("#pestanas button").forEach(b => {
    b.hidden = !visibles.includes(b.dataset.tab);
    b.textContent = (NOMBRES_PESTANA[sesion.rol] || {})[b.dataset.tab] || b.dataset.texto;
  });
  const nav = document.getElementById("pestanas");   // las ordena como en PESTANAS
  visibles.forEach(tab => nav.appendChild(nav.querySelector(`[data-tab="${tab}"]`)));
  document.getElementById("r-admin").hidden = sesion.rol !== "administrador";
  montarCruds();
  abrirPestana(visibles[0]);
}

const loginError = document.getElementById("login-error");

document.getElementById("login-form").onsubmit = async (e) => {
  e.preventDefault();
  loginError.hidden = true;
  try {
    sesion = await api("POST", "/auth/login", {
      correo: document.getElementById("login-correo").value,
      contrasena: document.getElementById("login-clave").value,
    });
    sessionStorage.setItem("stanke.sesion", JSON.stringify(sesion));
    entrar();
  } catch (err) {
    // El mensaje de la API tal cual: 401 credenciales, 403 cuenta suspendida
    loginError.textContent = (err.status ? "HTTP " + err.status + " · " : "") + err.mensaje;
    loginError.hidden = false;
  }
};

/* Botones de cuentas de prueba: llenan el formulario */
document.querySelectorAll("[data-correo]").forEach(b => b.onclick = () => {
  document.getElementById("login-correo").value = b.dataset.correo;
  document.getElementById("login-clave").value = "stanke123";
  loginError.hidden = true;
});

document.getElementById("sesion-salir").onclick = () => {
  sessionStorage.removeItem("stanke.sesion");
  location.reload();                       // deja la interfaz limpia para el siguiente usuario
};

/* =====================================================================
 * COMPRAR · caso de uso principal
 * ===================================================================== */

const C = {
  jugador: document.getElementById("c-jugador"),
  saldo: document.getElementById("c-saldo"),
  catalogo: document.getElementById("c-catalogo"),
  carrito: document.getElementById("c-carrito"),
  total: document.getElementById("c-total"),
  resultado: document.getElementById("c-resultado"),
};
let catalogoComprar = [];       // filas de GET /catalogo
let carrito = [];               // ids en el orden en que se agregaron
let bibliotecaIds = new Set();

async function cargarComprar() {
  await intentar(async () => {
    await cargarImagenes();
    catalogoComprar = await api("GET", "/catalogo");
    await cargarJugador();
  });
}

/** Saldo, compras, biblioteca, deseos y recomendaciones del jugador que inició sesión. */
async function cargarJugador() {
  const id = sesion.id;
  C.jugador.textContent = sesion.nombre;
  const [usuario, compras, biblioteca, deseos, recomendaciones] = await Promise.all([
    api("GET", `/usuarios/${id}`),
    api("GET", `/usuarios/${id}/compras`),
    api("GET", `/usuarios/${id}/biblioteca`),
    api("GET", `/usuarios/${id}/deseos`),
    api("GET", `/usuarios/${id}/recomendaciones`),
  ]);
  animarSaldo(C.saldo, usuario.saldo);
  bibliotecaIds = new Set(biblioteca.map(b => b.videojuegoId));
  pintarCatalogoComprar();

  tabla(document.getElementById("c-compras"), [
    { t: "#", v: c => c.id, num: true },
    { t: "Juego", v: c => conPortada(c.videojuego), html: true },
    { t: "Fecha", v: c => fecha(c.fecha) },
    { t: "Monto", v: c => dinero(c.monto), num: true },
    { t: "Estado", v: c => `<span class="etiqueta ${c.estado === "completada" ? "verde" : ""}">${esc(c.estado)}</span>`, html: true },
    { t: "", v: c => `<button class="mini peligro" data-reembolso="${c.id}" ${c.reembolsable ? "" : "disabled title='Solo compras completadas de hace menos de 14 días'"}>Reembolsar</button>`, html: true, clase: "acciones" },
  ], compras, "Este jugador no tiene compras");

  // Biblioteca como estante de portadas (vista v_biblioteca_jugador)
  document.getElementById("c-biblioteca").innerHTML = biblioteca.length
    ? biblioteca.map((b, i) => `<figure style="--i:${i}" title="${esc(b.titulo)} · ${esc(b.desarrollador)} · desde ${esc(fecha(b.fechaAdquisicion))}">
        ${imgPortada(b.titulo)}<figcaption>${esc(b.titulo)}${b.miCalificacion ? `<span>★ ${b.miCalificacion}</span>` : ""}</figcaption></figure>`).join("")
    : '<div class="estante-vacio">Biblioteca vacía</div>';

  tabla(document.getElementById("c-deseos"), [
    { t: "Juego", v: d => conPortada(d.titulo), html: true },
    { t: "Precio hoy", v: d => precioHtml(d), html: true, num: true },
    { t: "", v: d => `<button class="mini peligro" data-quitar-deseo="${d.id}">Quitar</button>`, html: true },
  ], deseos, "Sin juegos en la lista de deseos");

  tabla(document.getElementById("c-recomendaciones"), [
    { t: "Juego", v: r => conPortada(r.titulo), html: true },
    { t: "Géneros", v: r => r.generos },
    { t: "Nota", v: r => r.calificacion ?? "—", num: true },
  ], recomendaciones, "Sin recomendaciones");
}

function pintarCatalogoComprar() {
  C.catalogo.innerHTML = catalogoComprar.length
    ? catalogoComprar.map((j, i) => tarjeta(j, i, { comprar: true })).join("")
    : '<div class="estante-vacio">No hay juegos publicados</div>';
  pintarCarrito();
  iniciarDestacado();
}

/** Actualiza el estado de las tarjetas sin volver a pintarlas (no repite la animación de entrada). */
function marcarTarjetas() {
  C.catalogo.querySelectorAll("button[data-carrito]").forEach(b => {
    const id = Number(b.dataset.carrito);
    const pos = carrito.indexOf(id);
    const card = b.closest(".juego");
    card.style.animation = "none";
    card.classList.toggle("en-carrito", pos >= 0);
    b.classList.toggle("activo", pos >= 0);
    b.textContent = pos >= 0 ? "✓ En carrito" : "+ Carrito";
    const insignias = card.querySelector(".insignias");
    insignias.querySelector(".orden")?.remove();
    if (pos >= 0) insignias.insertAdjacentHTML("beforeend", `<span class="orden" title="Orden en el carrito">${pos + 1}</span>`);
  });
}

/** El carrito muestra el orden de compra: es el orden en que el procedimiento recorre los juegos. */
function pintarCarrito() {
  const juegos = carrito.map(id => catalogoComprar.find(j => j.id === id)).filter(Boolean);
  C.carrito.innerHTML = juegos.length
    ? juegos.map((j, i) => `<li class="item"><span class="n">${i + 1}</span>${imgPortada(j.titulo)}
        <span class="t">${esc(j.titulo)}<small>${dinero(j.precioVigente)}${bibliotecaIds.has(j.id) ? ' · <span class="etiqueta roja">ya lo tiene</span>' : ""}</small></span>
        <button data-quitar="${j.id}" title="Quitar del carrito">×</button></li>`).join("")
    : '<li class="vacio-carrito">Agregue juegos desde el catálogo</li>';
  C.total.textContent = dinero(juegos.reduce((s, j) => s + Number(j.precioVigente), 0));
  document.getElementById("c-comprar").classList.toggle("listo", juegos.length > 0);
}

function alternarCarrito(id) {
  carrito = carrito.includes(id) ? carrito.filter(x => x !== id) : [...carrito, id];
  marcarTarjetas();
  pintarCarrito();
}

/* Banner destacado: rota entre los juegos publicados del catálogo cada 7 s */
let destacadoTimer = null, destacadoIdx = 0;
const D = document.getElementById("c-destacado");

function iniciarDestacado() {
  if (!catalogoComprar.length) { D.hidden = true; return; }
  D.hidden = false;
  const ids = catalogoComprar.map(j => j.id).join();
  if (D.dataset.ids !== ids) {
    D.dataset.ids = ids;
    D.innerHTML = catalogoComprar.map(j => imgPortada(j.titulo, "", banner(j.titulo))).join("") +
      `<div class="destacado-info"></div><div class="puntos">` +
      catalogoComprar.map((_, i) => `<button data-punto="${i}" aria-label="Destacado ${i + 1}"></button>`).join("") + "</div>";
  }
  mostrarDestacado(Math.min(destacadoIdx, catalogoComprar.length - 1));
}

function mostrarDestacado(i) {
  if (!catalogoComprar.length) return;
  destacadoIdx = (i + catalogoComprar.length) % catalogoComprar.length;
  const j = catalogoComprar[destacadoIdx];
  D.querySelectorAll(":scope > img").forEach((img, k) => img.classList.toggle("visible", k === destacadoIdx));
  D.querySelectorAll(".puntos button").forEach((b, k) => b.classList.toggle("activo", k === destacadoIdx));
  const info = D.querySelector(".destacado-info");
  info.innerHTML = `<div class="eyebrow">Destacado · ${esc(j.generos)}</div><h3>${esc(j.titulo)}</h3>
    <p>${esc(j.descripcion || "")}</p>
    <span class="precio-grande">${precioHtml(j)}</span>
    ${bibliotecaIds.has(j.id) ? '<span class="etiqueta verde">En tu biblioteca</span>'
      : `<button class="primario" data-carrito="${j.id}">${carrito.includes(j.id) ? "✓ En el carrito" : "+ Agregar al carrito"}</button>`}`;
  info.classList.remove("cambia"); void info.offsetWidth; info.classList.add("cambia");
  clearTimeout(destacadoTimer);
  destacadoTimer = setTimeout(() => mostrarDestacado(destacadoIdx + 1), 7000);
}

D.addEventListener("click", (e) => {
  if (e.target.dataset.punto) { mostrarDestacado(Number(e.target.dataset.punto)); return; }
  const id = Number(e.target.dataset.carrito);
  if (id) { alternarCarrito(id); mostrarDestacado(destacadoIdx); }
});

C.catalogo.addEventListener("click", (e) => {
  const paraCarrito = Number(e.target.dataset.carrito);
  if (paraCarrito) { alternarCarrito(paraCarrito); return; }
  const id = e.target.dataset.deseo;
  if (!id) return;
  intentar(async () => {
    await api("POST", `/usuarios/${sesion.id}/deseos/${id}`);
    mostrarOk("Juego agregado a la lista de deseos");
    await cargarJugador();
  });
});

document.getElementById("c-deseos").addEventListener("click", (e) => {
  const id = e.target.dataset.quitarDeseo;
  if (!id) return;
  intentar(async () => {
    await api("DELETE", `/usuarios/${sesion.id}/deseos/${id}`);
    mostrarOk("Juego quitado de la lista de deseos");
    await cargarJugador();
  });
});

C.carrito.addEventListener("click", (e) => {
  const id = Number(e.target.dataset.quitar);
  if (id) alternarCarrito(id);
});

document.getElementById("c-vaciar").onclick = () => { carrito = []; marcarTarjetas(); pintarCarrito(); };

/** Repite una animación CSS de una sola vez (sacudida si falla, destello si sale bien). */
function animar(el, clase) {
  el.classList.remove("fallo", "exito"); void el.offsetWidth; el.classList.add(clase);
}

/** POST /compras: todo o nada. Si falla se muestra el mensaje de la API y se recargan los datos. */
document.getElementById("c-comprar").onclick = () => intentar(async () => {
  C.resultado.innerHTML = "";
  const usuarioId = sesion.id;
  try {
    const r = await api("POST", "/compras", { usuarioId, videojuegoIds: carrito });
    mostrarOk(`HTTP 201 · Compra registrada: ${r.compras.length} juego(s) por ${dinero(r.total)}. Saldo restante ${dinero(r.saldoRestante)}.`);
    C.resultado.innerHTML = "<b>Compras creadas:</b><ul>" +
      r.compras.map(c => `<li>#${c.id} ${esc(c.videojuego)} — ${dinero(c.monto)}</li>`).join("") + "</ul>";
    carrito = [];
    animar(document.getElementById("c-panel"), "exito");
  } catch (e) {
    mostrarError(e);
    animar(document.getElementById("c-panel"), "fallo");
    C.resultado.innerHTML = `<span class="etiqueta roja">No se registró ninguna compra</span>
      <p class="ayuda">La transacción se deshizo completa: el saldo y la biblioteca quedan como estaban.</p>`;
  }
  catalogoComprar = await api("GET", "/catalogo");
  await cargarJugador();
});

document.getElementById("c-recargar").onclick = () => intentar(async () => {
  const monto = document.getElementById("c-recarga").value;
  const r = await api("POST", `/usuarios/${sesion.id}/recargas`, { monto: monto === "" ? null : Number(monto) });
  mostrarOk(`Recarga aplicada. Saldo nuevo: ${dinero(r.saldo)}`);
  document.getElementById("c-recarga").value = "";
  await cargarJugador();
});

document.getElementById("c-compras").addEventListener("click", (e) => {
  const id = e.target.dataset.reembolso;
  if (!id) return;
  intentar(async () => {
    const r = await api("POST", `/compras/${id}/reembolso`, { usuarioId: sesion.id });
    mostrarOk(`Compra #${r.id} reembolsada: se devolvieron ${dinero(r.monto)}. Saldo: ${dinero(r.saldoUsuario)}`);
    catalogoComprar = await api("GET", "/catalogo");
    await cargarJugador();
  });
});

cargadores.comprar = cargarComprar;
cargadores.biblioteca = cargarComprar;     // misma carga: biblioteca y compras del jugador

/* =====================================================================
 * CATÁLOGO · búsqueda (subconsulta) y top vendidos (vista)
 * ===================================================================== */

const columnasCatalogo = [
  { t: "Juego", v: j => j.titulo },
  { t: "Estudio", v: j => j.desarrollador },
  { t: "Géneros", v: j => j.generos },
  { t: "Precio", v: j => precioHtml(j), html: true, num: true },
  { t: "Nota", v: j => j.calificacion ?? "—", num: true },
  { t: "Reseñas", v: j => j.numResenas, num: true },
  { t: "Vendidos", v: j => j.copiasVendidas, num: true },
];

async function buscarCatalogo() {
  const p = new URLSearchParams();
  const texto = document.getElementById("b-texto").value.trim();
  const genero = document.getElementById("b-genero").value;
  const precio = document.getElementById("b-precio").value;
  if (texto) p.set("texto", texto);
  if (genero) p.set("generoId", genero);
  if (precio) p.set("precioMax", precio);
  const juegos = await api("GET", "/catalogo/buscar?" + p);
  document.getElementById("b-resultados").innerHTML = juegos.length
    ? juegos.map((j, i) => tarjeta(j, i)).join("")
    : '<div class="estante-vacio">Ningún juego cumple los filtros</div>';
}

cargadores.catalogo = () => intentar(async () => {
  const generos = await api("GET", "/generos");
  const sel = document.getElementById("b-genero");
  const actual = sel.value;
  sel.innerHTML = '<option value="">Todos</option>' + generos.map(g => `<option value="${g.id}">${esc(g.nombre)}</option>`).join("");
  sel.value = actual;
  await buscarCatalogo();
  const top = await api("GET", "/catalogo/top-vendidos?limite=10");
  document.getElementById("b-top").innerHTML = top.length
    ? top.map((t, i) => `<div class="fila-rank" style="--i:${i}"><span class="pos">${t.posicion}</span>${imgPortada(t.titulo)}
        <span class="t">${esc(t.titulo)}<small>${esc(t.desarrollador)}</small></span>
        <span class="cifras"><b>${t.copiasVendidas} copias</b>${dinero(t.ingresos)} en ingresos</span></div>`).join("")
    : '<div class="estante-vacio">Sin ventas</div>';
});
document.getElementById("b-form").onsubmit = (e) => { e.preventDefault(); intentar(buscarCatalogo); };

/* =====================================================================
 * CRUD genérico (lista + formulario de crear/editar + eliminar)
 *
 * campos: {n: nombre JSON, t: etiqueta, tipo: text|number|date|datetime|
 *          password|textarea|select|checks|lista, opciones: async () => [[valor, texto]],
 *          soloCrear / soloEditar: el campo solo se envía en POST / PUT}
 * Los campos no tienen validación HTML a propósito: las reglas las aplica la
 * base de datos y su mensaje se muestra al usuario.
 * ===================================================================== */

const opcionesUsuarios = (rol) => async () =>
  (await api("GET", "/usuarios" + (rol ? "?rol=" + rol : ""))).map(u => [u.id, `${u.id} · ${u.nombre}`]);
const opcionesDesarrolladores = async () =>
  (await api("GET", "/desarrolladores")).map(d => [d.id, `${d.id} · ${d.nombre}`]);
const opcionesVideojuegos = async () =>
  (await api("GET", "/videojuegos")).map(v => [v.id, `${v.id} · ${v.titulo}`]);
const opcionesGeneros = async () =>
  (await api("GET", "/generos")).map(g => [g.id, g.nombre]);
const fijas = (...valores) => async () => valores.map(v => [v, v]);

/* Títulos de juegos y nombres de usuarios para mostrar nombres en vez de ids */
const nombres = { juegos: {}, usuarios: {} };
async function cargarNombres() {
  const [juegos, usuarios] = await Promise.all([api("GET", "/videojuegos"), api("GET", "/usuarios")]);
  nombres.juegos = Object.fromEntries(juegos.map(j => [j.id, j.titulo]));
  nombres.usuarios = Object.fromEntries(usuarios.map(u => [u.id, u.nombre]));
  if (!Object.keys(imagenesPorTitulo).length) await cargarImagenes();
}

/**
 * Juegos para reseñar. Al jugador se le marcan los que tiene en su biblioteca;
 * los demás siguen en la lista para que se vea el error del trigger RN-15.
 */
const opcionesJuegosResena = async () => {
  const juegos = await api("GET", "/videojuegos");
  if (sesion.rol !== "jugador") return juegos.map(v => [v.id, v.titulo]);
  const [biblioteca, resenas] = await Promise.all([
    api("GET", `/usuarios/${sesion.id}/biblioteca`), api("GET", `/resenas?usuarioId=${sesion.id}`)]);
  const propios = new Set(biblioteca.map(b => b.videojuegoId));
  const resenados = new Set(resenas.map(r => r.videojuegoId));
  return [...juegos].sort((a, b) => propios.has(b.id) - propios.has(a.id) || a.titulo.localeCompare(b.titulo))
    .map(v => [v.id, v.titulo + (resenados.has(v.id) ? "  (ya lo reseñaste)"
      : propios.has(v.id) ? "  ✓ en tu biblioteca" : "  (no lo tienes)")]);
};

const ENTIDADES = {
  videojuegos: {
    titulo: "Videojuegos", singular: "videojuego", ruta: "/videojuegos",
    nota: "Crear usa el procedimiento pr_publicar_videojuego (queda en estado pendiente). Cambiar el precio dispara el trigger AFTER RN-16 (botón Historial).",
    columnas: [
      { t: "#", v: v => v.id, num: true },
      { t: "Título", v: v => conPortada(v.titulo), html: true },
      { t: "Desarrollador", v: v => v.desarrolladorId, num: true },
      { t: "Precio", v: v => dinero(v.precio), num: true },
      { t: "Lanzamiento", v: v => fecha(v.fechaLanzamiento) },
      { t: "Estado", v: v => v.estado },
    ],
    campos: [
      { n: "desarrolladorId", t: "Desarrollador", tipo: "select", opciones: opcionesDesarrolladores, numero: true },
      { n: "titulo", t: "Título" },
      { n: "descripcion", t: "Descripción", tipo: "textarea" },
      { n: "precio", t: "Precio", tipo: "number" },
      { n: "fechaLanzamiento", t: "Fecha de lanzamiento", tipo: "date" },
      { n: "estado", t: "Estado", tipo: "select", opciones: fijas("pendiente", "publicado", "retirado"), soloEditar: true },
      { n: "generoIds", t: "Géneros", tipo: "checks", opciones: opcionesGeneros, soloCrear: true },
      { n: "imagenes", t: "URLs de imágenes (una por línea)", tipo: "lista", soloCrear: true },
    ],
    extra: (v) => `<button class="mini" data-historial="${v.id}">Historial</button>`,
  },
  usuarios: {
    titulo: "Usuarios", singular: "usuario", ruta: "/usuarios",
    nota: "El saldo cambia solo con recargas, compras y reembolsos. La contraseña se guarda con BCrypt.",
    columnas: [
      { t: "#", v: u => u.id, num: true },
      { t: "Nombre", v: u => u.nombre },
      { t: "Correo", v: u => u.correo },
      { t: "Rol", v: u => u.rol },
      { t: "Estado", v: u => u.estado },
      { t: "Saldo", v: u => dinero(u.saldo), num: true },
    ],
    campos: [
      { n: "nombre", t: "Nombre" },
      { n: "correo", t: "Correo" },
      { n: "contrasena", t: "Contraseña (al editar, vacía = no cambiar)", tipo: "password" },
      { n: "rol", t: "Rol", tipo: "select", opciones: fijas("jugador", "desarrollador", "administrador") },
      { n: "estado", t: "Estado", tipo: "select", opciones: fijas("activo", "suspendido") },
    ],
  },
  desarrolladores: {
    titulo: "Desarrolladores", singular: "desarrollador", ruta: "/desarrolladores",
    nota: "Cada perfil pertenece a un usuario con rol desarrollador (1:1). No se puede borrar uno que tenga videojuegos.",
    columnas: [
      { t: "#", v: d => d.id, num: true },
      { t: "Nombre", v: d => d.nombre },
      { t: "Usuario", v: d => d.usuarioId, num: true },
      { t: "País", v: d => d.pais },
      { t: "Sitio web", v: d => d.sitioWeb ?? "—" },
    ],
    campos: [
      { n: "usuarioId", t: "Usuario", tipo: "select", opciones: opcionesUsuarios("desarrollador"), numero: true },
      { n: "nombre", t: "Nombre" },
      { n: "pais", t: "País" },
      { n: "sitioWeb", t: "Sitio web" },
    ],
  },
  generos: {
    titulo: "Géneros", singular: "género", ruta: "/generos",
    columnas: [
      { t: "#", v: g => g.id, num: true },
      { t: "Nombre", v: g => g.nombre },
      { t: "Descripción", v: g => g.descripcion ?? "" },
    ],
    campos: [
      { n: "nombre", t: "Nombre" },
      { n: "descripcion", t: "Descripción", tipo: "textarea" },
    ],
  },
  resenas: {
    titulo: "Reseñas", singular: "reseña", femenino: true, ruta: "/resenas",
    nota: "Crear dispara el trigger BEFORE RN-15: solo se reseñan juegos de la biblioteca del autor.",
    preparar: cargarNombres,
    columnas: [
      { t: "#", v: r => r.id, num: true },
      { t: "Jugador", v: r => nombres.usuarios[r.usuarioId] ?? r.usuarioId },
      { t: "Juego", v: r => conPortada(nombres.juegos[r.videojuegoId] ?? "#" + r.videojuegoId), html: true },
      { t: "Nota", v: r => "★".repeat(r.calificacion) + "☆".repeat(Math.max(0, 5 - r.calificacion)), clase: "estrellas" },
      { t: "Comentario", v: r => r.comentario ?? "" },
      { t: "Fecha", v: r => fecha(r.fecha) },
    ],
    campos: [
      { n: "usuarioId", t: "Jugador", tipo: "select", opciones: opcionesUsuarios("jugador"), soloCrear: true, numero: true },
      { n: "videojuegoId", t: "Videojuego", tipo: "select", opciones: opcionesJuegosResena, soloCrear: true, numero: true },
      { n: "calificacion", t: "Calificación (1 a 5)", tipo: "number" },
      { n: "comentario", t: "Comentario", tipo: "textarea" },
    ],
  },
  promociones: {
    titulo: "Promociones", singular: "promoción", femenino: true, ruta: "/promociones",
    nota: "Crear usa el procedimiento pr_crear_promocion (RF-14). El catálogo aplica la mejor promoción vigente.",
    columnas: [
      { t: "#", v: p => p.id, num: true },
      { t: "Nombre", v: p => p.nombre },
      { t: "Descuento", v: p => Number(p.descuento) + " %", num: true },
      { t: "Inicio", v: p => fecha(p.fechaInicio) },
      { t: "Fin", v: p => fecha(p.fechaFin) },
      { t: "Juegos", v: p => p.videojuegoIds.join(", ") },
    ],
    campos: [
      { n: "nombre", t: "Nombre" },
      { n: "descuento", t: "Descuento %", tipo: "number" },
      { n: "fechaInicio", t: "Inicio", tipo: "datetime" },
      { n: "fechaFin", t: "Fin", tipo: "datetime" },
      { n: "videojuegoIds", t: "Videojuegos", tipo: "checks", opciones: opcionesVideojuegos, soloCrear: true },
    ],
  },
};

/**
 * Ajustes del CRUD según el rol de la sesión (se mezclan con ENTIDADES):
 *   consulta: filtro que se agrega al GET de la lista
 *   filtro:   filtra las filas en la interfaz
 *   fijos:    valores que se envían siempre y no se muestran en el formulario
 *   ocultar:  campos que ese rol no puede editar
 */
const VARIANTES = {
  jugador: {
    resenas: {
      titulo: "Mis reseñas",
      nota: "Crear dispara el trigger BEFORE RN-15: solo puede reseñar juegos de su biblioteca; si no lo tiene, la API responde 409.",
      consulta: () => "?usuarioId=" + sesion.id,
      fijos: () => ({ usuarioId: sesion.id }),
      columnas: ENTIDADES.resenas.columnas.filter(c => c.t !== "#" && c.t !== "Jugador"),
    },
  },
  desarrollador: {
    videojuegos: {
      titulo: "Mis videojuegos",
      nota: "Publicar usa pr_publicar_videojuego: el juego queda pendiente hasta que un administrador lo apruebe. Cambiar el precio dispara el trigger AFTER RN-16 (botón Historial).",
      filtro: (v) => v.desarrolladorId === sesion.desarrolladorId,
      fijos: () => ({ desarrolladorId: sesion.desarrolladorId }),
      ocultar: ["estado"],
    },
  },
};

const configDe = (entidad) => ({ ...ENTIDADES[entidad], ...((VARIANTES[sesion?.rol] || {})[entidad] || {}) });

/** Valor para un <input type="datetime-local"> a partir de un ISO con zona. */
function aLocal(iso) {
  if (!iso) return "";
  const d = new Date(iso);
  const pad = (n) => String(n).padStart(2, "0");
  return `${d.getFullYear()}-${pad(d.getMonth() + 1)}-${pad(d.getDate())}T${pad(d.getHours())}:${pad(d.getMinutes())}`;
}

function montarCrud(contenedor) {
  const cfg = configDe(contenedor.dataset.entidad);
  let editando = null;          // fila que se está editando (null = creando)
  const fijos = cfg.fijos ? cfg.fijos() : {};

  /** Campos del formulario: según se cree o edite, sin los fijos ni los ocultos para el rol. */
  const camposVisibles = () => cfg.campos.filter(c =>
    (editando ? !c.soloCrear : !c.soloEditar) && !(c.n in fijos) && !(cfg.ocultar || []).includes(c.n));

  contenedor.innerHTML = `
    <h1>${esc(cfg.titulo)}</h1>
    ${cfg.nota ? `<p class="ayuda">${esc(cfg.nota)}</p>` : ""}
    <button class="primario" data-nuevo>Nuevo ${esc(cfg.singular)}</button>
    <form class="formulario" hidden>
      <h2></h2>
      <div class="campos"></div>
      <div class="botones">
        <button class="primario" type="submit">Guardar</button>
        <button class="secundario" type="button" data-cancelar>Cancelar</button>
      </div>
    </form>
    <table class="tabla"></table>`;
  const form = contenedor.querySelector("form");
  const tablaEl = contenedor.querySelector("table");

  async function abrirFormulario(fila) {
    editando = fila;
    form.querySelector("h2").textContent = fila ? `Editar ${cfg.singular} #${fila.id}` : `Nuevo ${cfg.singular}`;
    const visibles = camposVisibles();
    const htmlCampos = [];
    for (const c of visibles) {
      const valor = fila ? fila[c.n] : undefined;
      const id = `f-${contenedor.dataset.entidad}-${c.n}`;
      let control;
      if (c.tipo === "select") {
        const ops = await c.opciones();
        control = `<select id="${id}" name="${c.n}"><option value="">—</option>` +
          ops.map(([v, t]) => `<option value="${esc(v)}" ${String(v) === String(valor) ? "selected" : ""}>${esc(t)}</option>`).join("") + "</select>";
      } else if (c.tipo === "checks") {
        const ops = await c.opciones();
        control = `<div class="checks">` + ops.map(([v, t]) =>
          `<label><input type="checkbox" name="${c.n}" value="${esc(v)}">${esc(t)}</label>`).join("") + "</div>";
      } else if (c.tipo === "textarea" || c.tipo === "lista") {
        control = `<textarea id="${id}" name="${c.n}">${esc(valor ?? "")}</textarea>`;
      } else {
        const tipo = { number: "number", date: "date", datetime: "datetime-local", password: "password" }[c.tipo] || "text";
        const v = c.tipo === "datetime" ? aLocal(valor) : (c.tipo === "password" ? "" : (valor ?? ""));
        control = `<input id="${id}" name="${c.n}" type="${tipo}" ${tipo === "number" ? 'step="any"' : ""} value="${esc(v)}">`;
      }
      htmlCampos.push(`<label>${esc(c.t)}${control}</label>`);
    }
    form.querySelector(".campos").innerHTML = htmlCampos.join("");
    form.hidden = false;
    form.scrollIntoView({ behavior: "smooth", block: "nearest" });
  }

  /** Arma el JSON con los campos visibles; vacío → null. */
  function leerFormulario() {
    const cuerpo = editando ? { ...editando } : {};
    for (const c of camposVisibles()) {
      if (c.tipo === "checks") {
        cuerpo[c.n] = [...form.querySelectorAll(`input[name="${c.n}"]:checked`)].map(i => Number(i.value));
        continue;
      }
      const raw = form.elements[c.n].value;
      if (c.tipo === "lista") {
        const lineas = raw.split("\n").map(s => s.trim()).filter(Boolean);
        cuerpo[c.n] = lineas.length ? lineas : null;
      } else if (raw === "") {
        cuerpo[c.n] = null;
      } else if (c.tipo === "number" || c.numero) {
        cuerpo[c.n] = Number(raw);
      } else if (c.tipo === "datetime") {
        cuerpo[c.n] = new Date(raw).toISOString();
      } else {
        cuerpo[c.n] = raw;
      }
    }
    return { ...cuerpo, ...fijos };
  }

  async function recargar() {
    if (cfg.preparar) await cfg.preparar();
    let filas = await api("GET", cfg.ruta + (cfg.consulta ? cfg.consulta() : ""));
    if (cfg.filtro) filas = filas.filter(cfg.filtro);
    tabla(tablaEl, [...cfg.columnas, {
      t: "", html: true, clase: "acciones",
      v: f => `<button class="mini" data-editar="${f.id}">Editar</button>
               <button class="mini peligro" data-eliminar="${f.id}">Eliminar</button>
               ${cfg.extra ? cfg.extra(f) : ""}`,
    }], filas);
    tablaEl._filas = filas;
  }

  contenedor.querySelector("[data-nuevo]").onclick = () => intentar(() => abrirFormulario(null));
  form.querySelector("[data-cancelar]").onclick = () => { form.hidden = true; };

  form.onsubmit = (e) => {
    e.preventDefault();
    intentar(async () => {
      const cuerpo = leerFormulario();
      const r = editando
        ? await api("PUT", `${cfg.ruta}/${editando.id}`, cuerpo)
        : await api("POST", cfg.ruta, cuerpo);
      mostrarOk(`HTTP ${editando ? 200 : 201} · ${cfg.singular} #${r.id} ${(editando ? "actualizad" : "cread") + (cfg.femenino ? "a" : "o")}`);
      form.hidden = true;
      await recargar();
    });
  };

  tablaEl.addEventListener("click", (e) => {
    const { editar, eliminar, historial } = e.target.dataset;
    if (editar) {
      intentar(async () => abrirFormulario(await api("GET", `${cfg.ruta}/${editar}`)));
    } else if (eliminar) {
      intentar(async () => {
        await api("DELETE", `${cfg.ruta}/${eliminar}`);
        mostrarOk(`HTTP 204 · ${cfg.singular} #${eliminar} ${cfg.femenino ? "eliminada" : "eliminado"}`);
        await recargar();
      });
    } else if (historial) {
      intentar(() => verHistorial(historial));
    }
  });

  return recargar;
}

async function verHistorial(id) {
  const el = document.getElementById("v-historial");
  const filas = await api("GET", `/videojuegos/${id}/historial-precios`);
  el.innerHTML = `<h2>Historial de precios del videojuego #${esc(id)} (trigger RN-16)</h2><table class="tabla"></table>`;
  tabla(el.querySelector("table"), [
    { t: "Fecha", v: h => fecha(h.fechaCambio) },
    { t: "Antes", v: h => dinero(h.precioAnterior), num: true },
    { t: "Después", v: h => dinero(h.precioNuevo), num: true },
  ], filas, "El precio no ha cambiado");
  el.scrollIntoView({ behavior: "smooth" });
}

/** Se montan al iniciar sesión, porque dependen del rol. */
function montarCruds() {
  document.querySelectorAll(".crud").forEach(c => {
    const recargar = montarCrud(c);
    cargadores[c.dataset.entidad] = () => intentar(recargar);
  });
}

/* =====================================================================
 * REPORTES
 * ===================================================================== */

const hoy = new Date();
document.getElementById("r-desde").value = `${hoy.getFullYear()}-01-01`;
document.getElementById("r-hasta").value = hoy.toISOString().slice(0, 10);

cargadores.reportes = () => intentar(async () => {
  const sel = document.getElementById("r-dev");
  if (!sel.options.length) {
    let ops = await opcionesDesarrolladores();
    // El desarrollador solo ve su propio reporte
    if (sesion.rol === "desarrollador") ops = ops.filter(([v]) => v === sesion.desarrolladorId);
    sel.innerHTML = ops.map(([v, t]) => `<option value="${v}">${esc(t)}</option>`).join("");
  }
  if (sesion.rol !== "administrador") return;
  tabla(document.getElementById("r-top"), [
    { t: "Jugador", v: j => j.nombre },
    { t: "Compras", v: j => j.compras, num: true },
    { t: "Total gastado", v: j => dinero(j.totalGastado), num: true },
    { t: "Promedio general", v: j => dinero(j.promedioGeneral), num: true },
  ], await api("GET", "/usuarios/top-compradores"));
});

document.getElementById("r-form").onsubmit = (e) => {
  e.preventDefault();
  intentar(async () => {
    const dev = document.getElementById("r-dev").value;
    const p = new URLSearchParams({ desde: document.getElementById("r-desde").value, hasta: document.getElementById("r-hasta").value });
    tabla(document.getElementById("r-ventas"), [
      { t: "Juego", v: r => r.titulo },
      { t: "Vendidas", v: r => r.copiasVendidas, num: true },
      { t: "Reembolsadas", v: r => r.copiasReembolsadas, num: true },
      { t: "Ingresos", v: r => dinero(r.ingresos), num: true },
    ], await api("GET", `/desarrolladores/${dev}/reporte-ventas?${p}`), "Sin juegos");
  });
};

/* Al abrir: si ya hay sesión se entra directo; si no, se muestra el login */
if (sesion) entrar();
else document.getElementById("login-correo").focus();
