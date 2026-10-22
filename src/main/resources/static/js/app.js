// =========================================================
// Frontend de Inventario: consume la API REST /api/articulos
// JavaScript puro (sin frameworks). Spring Boot sirve este archivo
// desde src/main/resources/static/js/app.js
// =========================================================

// URL base de la API. Como el frontend lo sirve el mismo Spring Boot, alcanza con una ruta relativa.
const API = "/api/articulos";

// Un artículo con esta cantidad de unidades o menos se marca como "stock bajo" (igual que en el backend)
const UMBRAL_STOCK_BAJO = 5;

// Formateadores de números en formato argentino
const formatoPrecio = new Intl.NumberFormat("es-AR", { style: "currency", currency: "ARS", maximumFractionDigits: 2 });
const formatoNumero = new Intl.NumberFormat("es-AR");

// Atajo para buscar elementos por id
const $ = (id) => document.getElementById(id);

// Estado de la pantalla
const estado = {
    articulos: [],                                   // Resultado de la última búsqueda
    vista: leerPreferencia("vista") || "grilla",     // "grilla" o "tabla"
    articuloStock: null,                             // Artículo del modal de stock
    tipoMovimiento: "ingreso",                       // "ingreso" o "salida"
};

// =========================================================
// Comunicación con la API
// =========================================================

/**
 * Hace una petición a la API y devuelve el JSON (o null si no hay cuerpo).
 * Si la respuesta no es 2xx lanza un Error con el mensaje y los errores por campo del backend.
 */
async function pedir(url, opciones = {}) {
    let respuesta;
    try {
        respuesta = await fetch(url, {
            headers: { "Content-Type": "application/json" },
            ...opciones,
        });
    } catch {
        throw new Error("No se pudo conectar con el servidor. ¿Está levantada la app en el puerto 8080?");
    }
    if (respuesta.status === 204) return null;             // DELETE devuelve 204 sin cuerpo
    const datos = await respuesta.json().catch(() => null); // Puede no ser JSON
    if (!respuesta.ok) {
        const error = new Error(datos?.mensaje || `Error ${respuesta.status}`);
        error.campos = datos?.campos || {};                 // Errores de validación por campo
        throw error;
    }
    return datos;
}

// =========================================================
// Carga de datos
// =========================================================

/** Arma los parámetros de búsqueda a partir de los filtros de la pantalla. */
function parametrosDeFiltro() {
    const p = new URLSearchParams();
    const nombre = $("fNombre").value.trim();
    if (nombre) p.set("nombre", nombre);
    if ($("fCategoria").value) p.set("categoria", $("fCategoria").value);
    if ($("fMin").value !== "") p.set("minPrecio", $("fMin").value);
    if ($("fMax").value !== "") p.set("maxPrecio", $("fMax").value);
    if ($("fConStock").checked) p.set("soloConStock", "true");
    p.set("orden", $("fOrden").value);
    return p;
}

/** Trae los artículos que cumplen los filtros y los dibuja. */
async function cargarArticulos() {
    try {
        estado.articulos = await pedir(`${API}/buscar?${parametrosDeFiltro()}`);
        ocultarAviso();
        dibujarListado();
    } catch (e) {
        mostrarAviso(e.message);
        $("listado").innerHTML = "";
        $("resumenResultados").textContent = "";
    }
}

/** Trae y muestra el resumen del inventario. */
async function cargarEstadisticas() {
    try {
        const est = await pedir(`${API}/estadisticas`);
        $("estTotal").textContent = formatoNumero.format(est.totalArticulos);
        $("estCategorias").textContent = `${est.categorias} ${est.categorias === 1 ? "categoría" : "categorías"}`;
        $("estUnidades").textContent = formatoNumero.format(est.totalUnidades);
        $("estPromedio").textContent = `Precio promedio ${formatoPrecio.format(est.precioPromedio)}`;
        $("estValor").textContent = formatoPrecio.format(est.valorInventario);
        $("estAlertas").textContent = formatoNumero.format(est.sinStock + est.stockBajo);
        $("estAlertasDetalle").textContent = `${est.sinStock} sin stock · ${est.stockBajo} con stock bajo`;
    } catch {
        // Si falla, el aviso ya lo muestra cargarArticulos
    }
}

/** Llena el combo de categorías del filtro y las sugerencias del formulario. */
async function cargarCategorias() {
    try {
        const categorias = await pedir(`${API}/categorias`);
        const seleccionada = $("fCategoria").value;
        $("fCategoria").innerHTML = `<option value="">Todas</option>` +
            categorias.map((c) => `<option value="${escapar(c)}">${escapar(c)}</option>`).join("");
        // Si la categoría elegida sigue existiendo la mantenemos seleccionada
        $("fCategoria").value = categorias.includes(seleccionada) ? seleccionada : "";
        $("listaCategorias").innerHTML = categorias.map((c) => `<option value="${escapar(c)}">`).join("");
    } catch {
        // Sin categorías el filtro queda en "Todas"
    }
}

/** Recarga todo lo que puede cambiar después de un alta, edición o borrado. */
async function refrescarTodo() {
    await cargarCategorias();
    await Promise.all([cargarArticulos(), cargarEstadisticas()]);
}

// =========================================================
// Dibujo del listado
// =========================================================

function dibujarListado() {
    const lista = estado.articulos;
    const contenedor = $("listado");
    const cantidad = lista.length;
    $("resumenResultados").textContent = `${cantidad} ${cantidad === 1 ? "artículo" : "artículos"}`;
    $("vacio").hidden = cantidad > 0;

    if (cantidad === 0) {
        contenedor.innerHTML = "";
        return;
    }

    if (estado.vista === "tabla") {
        contenedor.className = "";
        contenedor.innerHTML = `
            <div class="tabla-envoltorio">
                <table>
                    <thead><tr>
                        <th>Artículo</th><th>Categoría</th><th class="num">Precio</th><th>Stock</th><th class="num">Acciones</th>
                    </tr></thead>
                    <tbody>${lista.map(filaTabla).join("")}</tbody>
                </table>
            </div>`;
    } else {
        contenedor.className = "grilla";
        contenedor.innerHTML = lista.map(tarjeta).join("");
    }
}

/** HTML de una tarjeta de la vista en grilla. */
function tarjeta(a) {
    return `
        <article class="tarjeta" data-id="${a.id}">
            <div class="tarjeta__imagen">
                ${imagenOPlaceholder(a)}
                ${a.categoria ? `<span class="tarjeta__chip">${escapar(a.categoria)}</span>` : ""}
            </div>
            <div class="tarjeta__cuerpo">
                <h3 class="tarjeta__nombre">${escapar(a.nombre)}</h3>
                ${a.descripcion ? `<p class="tarjeta__desc">${escapar(a.descripcion)}</p>` : ""}
                <div class="tarjeta__fila">
                    <span class="tarjeta__precio">${formatoPrecio.format(a.precio)}</span>
                    ${insigniaStock(a.stock)}
                </div>
            </div>
            <div class="tarjeta__acciones">
                <button class="btn btn--fantasma" data-accion="stock" title="Ingreso o salida de stock">⇅ Stock</button>
                <button class="btn btn--fantasma" data-accion="editar">✎ Editar</button>
                <button class="btn btn--icono" data-accion="borrar" title="Eliminar" aria-label="Eliminar">🗑</button>
            </div>
        </article>`;
}

/** HTML de una fila de la vista en tabla. */
function filaTabla(a) {
    return `
        <tr data-id="${a.id}">
            <td><div class="tabla__nombre"><div class="tabla__miniatura">${imagenOPlaceholder(a)}</div>${escapar(a.nombre)}</div></td>
            <td>${a.categoria ? escapar(a.categoria) : `<span class="texto-suave">—</span>`}</td>
            <td class="num">${formatoPrecio.format(a.precio)}</td>
            <td>${insigniaStock(a.stock)}</td>
            <td><div class="tabla__acciones">
                <button class="btn btn--icono" data-accion="stock" title="Movimiento de stock" aria-label="Movimiento de stock">⇅</button>
                <button class="btn btn--icono" data-accion="editar" title="Editar" aria-label="Editar">✎</button>
                <button class="btn btn--icono" data-accion="borrar" title="Eliminar" aria-label="Eliminar">🗑</button>
            </div></td>
        </tr>`;
}

/** Insignia de color según la cantidad en stock. */
function insigniaStock(stock) {
    const s = stock ?? 0; // Artículos viejos pueden tener stock null
    if (s === 0) return `<span class="insignia insignia--agotado">Sin stock</span>`;
    if (s <= UMBRAL_STOCK_BAJO) return `<span class="insignia insignia--bajo">${s} u. · bajo</span>`;
    return `<span class="insignia insignia--ok">${formatoNumero.format(s)} u.</span>`;
}

/**
 * Devuelve la imagen del artículo o, si no tiene, un recuadro de color con sus iniciales.
 * Si la URL de la imagen falla al cargar, el evento onerror la reemplaza por el placeholder.
 */
function imagenOPlaceholder(a) {
    const placeholder = placeholderHTML(a.nombre);
    if (!a.imagen) return placeholder;
    return `<img src="${escapar(a.imagen)}" alt="" loading="lazy"
                 onerror="this.outerHTML = decodeURIComponent('${encodeURIComponent(placeholder)}')">`;
}

/** Recuadro con degradé (el color sale del nombre, así cada artículo tiene siempre el mismo). */
function placeholderHTML(nombre = "") {
    let hash = 0;
    for (const c of nombre) hash = (hash * 31 + c.charCodeAt(0)) >>> 0;
    const tono = hash % 360;
    const iniciales = nombre.split(/\s+/).filter(Boolean).slice(0, 2).map((p) => p[0].toUpperCase()).join("") || "?";
    return `<div class="placeholder" style="background: linear-gradient(135deg, hsl(${tono} 65% 55%), hsl(${(tono + 40) % 360} 70% 42%))">${escapar(iniciales)}</div>`;
}

// =========================================================
// Alta y edición
// =========================================================

const form = $("formArticulo");

/** Abre el modal vacío (alta) o con los datos de un artículo (edición). */
function abrirFormulario(articulo = null) {
    form.reset();
    limpiarErrores();
    $("modalTitulo").textContent = articulo ? "Editar artículo" : "Nuevo artículo";
    form.elements.id.value = articulo?.id ?? "";
    form.elements.nombre.value = articulo?.nombre ?? "";
    form.elements.precio.value = articulo?.precio ?? "";
    form.elements.stock.value = articulo?.stock ?? 0;
    form.elements.categoria.value = articulo?.categoria ?? "";
    form.elements.imagen.value = articulo?.imagen ?? "";
    form.elements.descripcion.value = articulo?.descripcion ?? "";
    actualizarVistaPrevia();
    $("modalArticulo").showModal();
    form.elements.nombre.focus();
}

/** Muestra la imagen (o el placeholder) mientras se completa el formulario. */
function actualizarVistaPrevia() {
    $("vistaPrevia").innerHTML = imagenOPlaceholder({
        nombre: form.elements.nombre.value || "Nuevo",
        imagen: form.elements.imagen.value.trim(),
    });
}

form.addEventListener("submit", async (evento) => {
    evento.preventDefault();
    limpiarErrores();

    const id = form.elements.id.value;
    const datos = {
        nombre: form.elements.nombre.value,
        precio: form.elements.precio.value === "" ? null : Number(form.elements.precio.value),
        stock: form.elements.stock.value === "" ? 0 : Number(form.elements.stock.value),
        categoria: form.elements.categoria.value,
        imagen: form.elements.imagen.value,
        descripcion: form.elements.descripcion.value,
    };

    const boton = $("btnGuardar");
    boton.disabled = true;
    try {
        // Con id → PUT (edición); sin id → POST (alta)
        await pedir(id ? `${API}/${id}` : API, {
            method: id ? "PUT" : "POST",
            body: JSON.stringify(datos),
        });
        $("modalArticulo").close();
        notificar(id ? "Artículo actualizado" : "Artículo creado");
        await refrescarTodo();
    } catch (e) {
        mostrarErrores(e.campos);
        notificar(e.message, true);
    } finally {
        boton.disabled = false;
    }
});

/** Muestra debajo de cada input el mensaje de validación que mandó el backend. */
function mostrarErrores(campos = {}) {
    for (const [campo, mensaje] of Object.entries(campos)) {
        const destino = form.querySelector(`[data-error="${campo}"]`);
        if (destino) {
            destino.textContent = mensaje;
            destino.closest(".campo").classList.add("invalido");
        }
    }
}

function limpiarErrores() {
    form.querySelectorAll("[data-error]").forEach((e) => (e.textContent = ""));
    form.querySelectorAll(".invalido").forEach((e) => e.classList.remove("invalido"));
}

// =========================================================
// Borrado
// =========================================================

async function borrar(articulo) {
    $("borrarTexto").innerHTML = `Se va a eliminar <strong>${escapar(articulo.nombre)}</strong>. Esta acción no se puede deshacer.`;
    const modal = $("modalBorrar");
    modal.returnValue = "";
    modal.showModal();
    // Esperamos a que el usuario cierre el modal y miramos qué botón usó
    await new Promise((resolver) => modal.addEventListener("close", resolver, { once: true }));
    if (modal.returnValue !== "confirmar") return;
    try {
        await pedir(`${API}/${articulo.id}`, { method: "DELETE" });
        notificar("Artículo eliminado");
        await refrescarTodo();
    } catch (e) {
        notificar(e.message, true);
    }
}

// =========================================================
// Movimientos de stock
// =========================================================

const formStock = $("formStock");

function abrirStock(articulo) {
    estado.articuloStock = articulo;
    elegirTipoMovimiento("ingreso");
    formStock.elements.cantidad.value = 1;
    $("stockArticulo").innerHTML = `<strong>${escapar(articulo.nombre)}</strong> · stock actual: ${articulo.stock ?? 0} u.`;
    calcularStockResultante();
    $("modalStock").showModal();
    formStock.elements.cantidad.select();
}

function elegirTipoMovimiento(tipo) {
    estado.tipoMovimiento = tipo;
    formStock.querySelectorAll("[data-tipo]").forEach((b) => b.classList.toggle("activo", b.dataset.tipo === tipo));
    calcularStockResultante();
}

/** Muestra cómo quedaría el stock antes de confirmar. */
function calcularStockResultante() {
    const actual = estado.articuloStock?.stock ?? 0;
    const cantidad = Math.max(0, parseInt(formStock.elements.cantidad.value, 10) || 0);
    const nuevo = estado.tipoMovimiento === "ingreso" ? actual + cantidad : actual - cantidad;
    $("stockResultado").textContent = nuevo < 0
        ? `⚠ No alcanza: solo hay ${actual} unidades.`
        : `Stock resultante: ${nuevo} u.`;
}

formStock.querySelectorAll("[data-tipo]").forEach((b) =>
    b.addEventListener("click", () => elegirTipoMovimiento(b.dataset.tipo)));
formStock.elements.cantidad.addEventListener("input", calcularStockResultante);

formStock.addEventListener("submit", async (evento) => {
    evento.preventDefault();
    const cantidad = parseInt(formStock.elements.cantidad.value, 10);
    if (!cantidad || cantidad < 1) {
        notificar("Ingresá una cantidad mayor a cero", true);
        return;
    }
    const delta = estado.tipoMovimiento === "ingreso" ? cantidad : -cantidad;
    try {
        await pedir(`${API}/${estado.articuloStock.id}/stock?cantidad=${delta}`, { method: "PATCH" });
        $("modalStock").close();
        notificar(delta > 0 ? `Ingresaron ${cantidad} u.` : `Salieron ${cantidad} u.`);
        await refrescarTodo();
    } catch (e) {
        notificar(e.message, true); // Ej.: 409 stock insuficiente
    }
});

// =========================================================
// Avisos y notificaciones
// =========================================================

function notificar(mensaje, esError = false) {
    const toast = document.createElement("div");
    toast.className = "toast" + (esError ? " toast--error" : "");
    toast.textContent = mensaje;
    $("toasts").appendChild(toast);
    setTimeout(() => toast.remove(), 3500);
}

function mostrarAviso(mensaje) {
    $("avisoError").textContent = mensaje;
    $("avisoError").hidden = false;
}

function ocultarAviso() {
    $("avisoError").hidden = true;
}

// =========================================================
// Utilidades
// =========================================================

/** Escapa texto para insertarlo en HTML sin riesgo (evita inyección de código). */
function escapar(texto) {
    return String(texto ?? "").replace(/[&<>"']/g, (c) =>
        ({ "&": "&amp;", "<": "&lt;", ">": "&gt;", '"': "&quot;", "'": "&#39;" })[c]);
}

/** Espera a que el usuario deje de tipear antes de ejecutar la función. */
function conDemora(fn, ms = 300) {
    let temporizador;
    return (...args) => {
        clearTimeout(temporizador);
        temporizador = setTimeout(() => fn(...args), ms);
    };
}

// localStorage puede no estar disponible (modo privado, etc.): siempre con try/catch
function leerPreferencia(clave) {
    try { return localStorage.getItem(clave); } catch { return null; }
}
function guardarPreferencia(clave, valor) {
    try { localStorage.setItem(clave, valor); } catch { /* sin preferencia guardada */ }
}

// =========================================================
// Tema claro / oscuro
// =========================================================

function aplicarTema(tema) {
    if (tema) document.documentElement.dataset.tema = tema;
    const oscuro = tema ? tema === "oscuro" : matchMedia("(prefers-color-scheme: dark)").matches;
    $("btnTema").textContent = oscuro ? "☀️" : "🌙";
}

$("btnTema").addEventListener("click", () => {
    const actual = document.documentElement.dataset.tema
        || (matchMedia("(prefers-color-scheme: dark)").matches ? "oscuro" : "claro");
    const nuevo = actual === "oscuro" ? "claro" : "oscuro";
    guardarPreferencia("tema", nuevo);
    aplicarTema(nuevo);
});

// =========================================================
// Eventos generales
// =========================================================

// Filtros: el texto espera a que se termine de tipear, el resto aplica al instante
$("fNombre").addEventListener("input", conDemora(cargarArticulos));
$("fMin").addEventListener("input", conDemora(cargarArticulos, 450));
$("fMax").addEventListener("input", conDemora(cargarArticulos, 450));
["fCategoria", "fOrden", "fConStock"].forEach((id) => $(id).addEventListener("change", cargarArticulos));

function limpiarFiltros() {
    $("fNombre").value = "";
    $("fCategoria").value = "";
    $("fMin").value = "";
    $("fMax").value = "";
    $("fConStock").checked = false;
    $("fOrden").value = "nombre,asc";
    cargarArticulos();
}
$("btnLimpiar").addEventListener("click", limpiarFiltros);
document.querySelector('[data-accion="limpiar"]').addEventListener("click", limpiarFiltros);

// Cambio de vista grilla / tabla
function elegirVista(vista, redibujar = true) {
    estado.vista = vista;
    guardarPreferencia("vista", vista);
    $("vistaGrilla").classList.toggle("activo", vista === "grilla");
    $("vistaTabla").classList.toggle("activo", vista === "tabla");
    if (redibujar) dibujarListado();
}
$("vistaGrilla").addEventListener("click", () => elegirVista("grilla"));
$("vistaTabla").addEventListener("click", () => elegirVista("tabla"));

// Botones de cada artículo (un solo listener para todo el listado)
$("listado").addEventListener("click", (evento) => {
    const boton = evento.target.closest("[data-accion]");
    if (!boton) return;
    const id = Number(boton.closest("[data-id]").dataset.id);
    const articulo = estado.articulos.find((a) => a.id === id);
    if (!articulo) return;
    if (boton.dataset.accion === "editar") abrirFormulario(articulo);
    if (boton.dataset.accion === "borrar") borrar(articulo);
    if (boton.dataset.accion === "stock") abrirStock(articulo);
});

$("btnNuevo").addEventListener("click", () => abrirFormulario());
form.elements.imagen.addEventListener("input", conDemora(actualizarVistaPrevia, 400));
form.elements.nombre.addEventListener("input", conDemora(actualizarVistaPrevia, 400));

// Botones "Cancelar" y "✕" de los modales
document.querySelectorAll("[data-cerrar]").forEach((b) =>
    b.addEventListener("click", () => b.closest("dialog").close()));

// Atajo de teclado: "n" abre el formulario de alta
document.addEventListener("keydown", (e) => {
    if (e.key === "n" && !document.querySelector("dialog[open]") && !["INPUT", "TEXTAREA", "SELECT"].includes(e.target.tagName)) {
        e.preventDefault();
        abrirFormulario();
    }
});

// =========================================================
// Inicio
// =========================================================

aplicarTema(leerPreferencia("tema"));
elegirVista(estado.vista, false); // Todavía no hay datos: solo marcamos el botón
$("listado").innerHTML = '<div class="esqueleto"></div><div class="esqueleto"></div><div class="esqueleto"></div>';
refrescarTodo();
