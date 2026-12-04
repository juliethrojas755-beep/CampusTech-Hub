import { get, patch, post, put } from './api.js';
import { botonActualizar, cambiarInscripcion, listarInscripciones, mostrarFecha } from './enrollments.js';
import { obtenerToken, obtenerUsuario } from './session.js';
import { escaparHtml, mostrarAlerta } from './ui.js';

const seccion = document.getElementById('seccion-workshops');
const dialogo = document.createElement('dialog');
dialogo.className = 'modal dialogo-asistentes';
dialogo.setAttribute('aria-labelledby', 'titulo-asistentes');
document.body.append(dialogo);

const dialogoTaller = document.createElement('dialog');
dialogoTaller.className = 'modal dialogo-asistentes';
dialogoTaller.setAttribute('aria-labelledby', 'titulo-formulario-taller');
document.body.append(dialogoTaller);

let carga = 0;

const ESTADOS = ['PROGRAMADO', 'EN_CURSO', 'FINALIZADO', 'CANCELADO'];
const FILTROS_INICIALES = { status: '', category: '', search: '' };
let filtros = { ...FILTROS_INICIALES };
let paginaActual = 0;
let esperaFiltros;
const talleresVisibles = new Map();

// Mismos límites que WorkshopRequest en el backend; el servidor vuelve a validar de todas formas
const CAMPOS_TALLER = [
    { nombre: 'title', etiqueta: 'Título', tipo: 'text', limites: 'maxlength="150"' },
    { nombre: 'description', etiqueta: 'Descripción', tipo: 'textarea', limites: 'maxlength="2000" rows="4"' },
    { nombre: 'mentorName', etiqueta: 'Mentor', tipo: 'text', limites: 'maxlength="100"' },
    { nombre: 'category', etiqueta: 'Categoría', tipo: 'text', limites: 'maxlength="80"' },
    { nombre: 'dateTime', etiqueta: 'Fecha y hora', tipo: 'datetime-local', limites: '' },
    { nombre: 'maxCapacity', etiqueta: 'Capacidad máxima', tipo: 'number', limites: 'min="1" max="500" step="1"' },
];
const ESTADOS_SIN_EDICION = new Set(['FINALIZADO', 'CANCELADO']);
// Copia de WorkshopStatus.canTransitionTo: solo se ofrecen los cambios que el backend acepta
const TRANSICIONES = {
    PROGRAMADO: ['EN_CURSO', 'CANCELADO'],
    EN_CURSO: ['FINALIZADO', 'CANCELADO'],
    FINALIZADO: [],
    CANCELADO: [],
};
const estadosPendientes = new Set();

// El backend responde 409 si se edita un taller FINALIZADO o CANCELADO; aquí ni siquiera se ofrece el botón
function accionesAdmin(taller) {
    const id = Number(taller.id);
    const editar = ESTADOS_SIN_EDICION.has(taller.status) ? ''
        : `<button type="button" class="boton boton--secundario" data-editar="${id}">Editar</button>`;
    const destinos = TRANSICIONES[taller.status] ?? [];
    const cambiarEstado = destinos.length === 0 ? '' : `
        <select class="selector-estado" data-cambiar-estado="${id}" aria-label="Cambiar estado del taller">
            <option value="">Cambiar estado…</option>
            ${destinos.map((destino) => `<option value="${destino}">${destino.replaceAll('_', ' ')}</option>`).join('')}
        </select>`;
    return editar + cambiarEstado;
}

function tarjetaTaller(taller, rol, inscrito) {
    const id = Number(taller.id);
    const estado = escaparHtml(taller.status.replaceAll('_', ' '));
    const programado = taller.status === 'PROGRAMADO';
    const puedeInscribirse = programado && taller.availableSlots > 0;
    const accion = rol === 'ADMIN'
        ? `<button type="button" class="boton boton--secundario" data-asistentes="${id}">Ver asistentes</button>`
        : `<button type="button" class="boton" data-inscribir="${id}" ${puedeInscribirse && !inscrito ? '' : 'disabled'}>
            ${inscrito ? 'Ya estás inscrito' : !programado ? 'Inscripción cerrada' : puedeInscribirse ? 'Inscribirme' : 'Taller lleno'}
        </button>`;

    return `
        <article class="tarjeta tarjeta-inscripcion">
            <div class="barra-acciones">
                <span class="texto-suave">${escaparHtml(taller.category)}</span>
                <span class="insignia insignia--${escaparHtml(taller.status.toLowerCase())}">${estado}</span>
            </div>
            <h2>${escaparHtml(taller.title)}</h2>
            <p class="texto-suave">${escaparHtml(taller.description)}</p>
            <p>${mostrarFecha(taller.dateTime)} · ${escaparHtml(taller.mentorName)}</p>
            <dl class="cupos-taller">
                <div><dt>Cupos</dt><dd>${Number(taller.maxCapacity)}</dd></div>
                <div><dt>Ocupados</dt><dd>${Number(taller.occupiedSlots)}</dd></div>
                <div><dt>Disponibles</dt><dd>${Number(taller.availableSlots)}</dd></div>
            </dl>
            <div class="acciones-taller">${accion}${rol === 'ADMIN' ? accionesAdmin(taller) : ''}</div>
        </article>`;
}

// Estructura fija (encabezado y filtros) que se dibuja una vez; cada recarga solo cambia los resultados,
// así lo que la persona escribió en los filtros no se borra
function prepararSeccion() {
    const existente = seccion.querySelector('[data-resultados]');
    if (existente) return existente;

    seccion.innerHTML = `
        <header class="barra-acciones espaciado">
            <h1>Talleres</h1>
            <div class="acciones-encabezado">
                ${obtenerUsuario()?.role === 'ADMIN' ? '<button type="button" class="boton boton--pequeno" data-nuevo-taller>Nuevo taller</button>' : ''}
                ${botonActualizar()}
            </div>
        </header>
        <form class="formulario filtros-talleres" data-filtros role="search" aria-label="Filtrar talleres">
            <div class="campo">
                <label for="filtro-estado-talleres">Estado</label>
                <select id="filtro-estado-talleres" name="status">
                    <option value="">Todos</option>
                    ${ESTADOS.map((estado) => `<option value="${estado}">${estado.replaceAll('_', ' ')}</option>`).join('')}
                </select>
            </div>
            <div class="campo">
                <label for="filtro-categoria-talleres">Categoría</label>
                <input type="search" id="filtro-categoria-talleres" name="category" maxlength="80" placeholder="Ej. Backend">
            </div>
            <div class="campo">
                <label for="filtro-busqueda-talleres">Buscar</label>
                <input type="search" id="filtro-busqueda-talleres" name="search" maxlength="100" placeholder="Título o mentor">
            </div>
        </form>
        <div data-resultados aria-live="polite"></div>
        <nav class="paginacion" data-paginacion aria-label="Páginas del catálogo" hidden>
            <button type="button" class="boton boton--secundario boton--pequeno" data-pagina-anterior>Anterior</button>
            <span data-texto-pagina></span>
            <button type="button" class="boton boton--secundario boton--pequeno" data-pagina-siguiente>Siguiente</button>
        </nav>`;

    const formulario = seccion.querySelector('[data-filtros]');
    for (const [nombre, valor] of Object.entries(filtros)) {
        if (formulario.elements[nombre]) formulario.elements[nombre].value = valor;
    }
    return seccion.querySelector('[data-resultados]');
}

// Solo se envían los filtros con valor: un parámetro vacío no debe llegar al servidor
function rutaCatalogo() {
    const parametros = new URLSearchParams();
    for (const [nombre, valor] of Object.entries(filtros)) {
        if (String(valor).trim() !== '') parametros.set(nombre, String(valor).trim());
    }
    parametros.set('page', String(paginaActual));
    return `/api/workshops?${parametros}`;
}

function actualizarPaginacion(pagina) {
    const navegacion = seccion.querySelector('[data-paginacion]');
    if (!navegacion) return;
    const totalPaginas = Math.max(Number(pagina?.totalPages) || 0, 1);
    const actual = Number(pagina?.page) || 0;

    navegacion.hidden = !pagina || Number(pagina.totalElements) === 0;
    navegacion.querySelector('[data-texto-pagina]').textContent = `Página ${actual + 1} de ${totalPaginas}`;
    navegacion.querySelector('[data-pagina-anterior]').disabled = actual === 0;
    navegacion.querySelector('[data-pagina-siguiente]').disabled = actual + 1 >= totalPaginas;
}

function irAPagina(numero) {
    if (numero < 0) return;
    paginaActual = numero;
    for (const boton of seccion.querySelectorAll('[data-paginacion] button')) boton.disabled = true;
    cargarTalleres();
}

async function cargarTalleres() {
    const rol = obtenerUsuario()?.role;
    if (!rol) return;

    const turno = ++carga;
    const resultados = prepararSeccion();
    resultados.setAttribute('aria-busy', 'true');
    if (!resultados.hasChildNodes()) resultados.innerHTML = '<p class="estado-vacio">Cargando talleres…</p>';

    try {
        const [pagina, inscripciones] = await Promise.all([
            get(rutaCatalogo()),
            rol === 'USER' ? listarInscripciones() : [],
        ]);
        if (turno !== carga) return;

        // El backend responde una página ({ content, page, totalPages... }), ya no una lista
        const talleres = pagina.content;
        // Si la página quedó vacía (por ejemplo, se cambió el estado del último taller de la página), se retrocede
        if (talleres.length === 0 && pagina.totalPages > 0 && paginaActual >= pagina.totalPages) {
            irAPagina(pagina.totalPages - 1);
            return;
        }
        actualizarPaginacion(pagina);
        talleresVisibles.clear();
        for (const taller of talleres) talleresVisibles.set(taller.id, taller);
        const inscritos = new Set(inscripciones.map(({ workshopId }) => workshopId));
        const hayFiltros = Object.values(filtros).some((valor) => String(valor).trim() !== '');
        resultados.innerHTML = talleres.length ? `
            <div class="tarjetas">${talleres.map((taller) => tarjetaTaller(taller, rol, inscritos.has(taller.id))).join('')}</div>` :
            `<p class="estado-vacio">${hayFiltros ? 'Ningún taller coincide con los filtros.' : 'Todavía no hay talleres publicados.'}</p>`;
    } catch {
        if (turno === carga) {
            resultados.innerHTML = '<p class="estado-vacio">No se pudieron cargar los talleres. Intenta actualizar.</p>';
            actualizarPaginacion(null);
        }
    } finally {
        // Solo la consulta más reciente quita el aviso de carga; una respuesta vieja no debe hacerlo
        if (turno === carga) resultados.removeAttribute('aria-busy');
    }
}

function aplicarFiltros(inmediato) {
    const formulario = seccion.querySelector('[data-filtros]');
    if (!formulario) return;
    filtros = {
        status: formulario.elements.status.value,
        category: formulario.elements.category.value,
        search: formulario.elements.search.value,
    };
    // Con otros filtros cambia el total de páginas: siempre se vuelve a la primera
    paginaActual = 0;

    clearTimeout(esperaFiltros);
    // Al escribir se espera una pausa breve para no consultar al servidor en cada tecla
    esperaFiltros = setTimeout(cargarTalleres, inmediato ? 0 : 350);
}

// datetime-local trabaja con hora local y sin segundos: "2027-01-15T10:00"
function fechaParaCampo(fecha) {
    const local = new Date(fecha.getTime() - fecha.getTimezoneOffset() * 60000);
    return local.toISOString().slice(0, 16);
}

function abrirFormularioTaller(taller = null) {
    if (obtenerUsuario()?.role !== 'ADMIN' || dialogoTaller.open) return;

    dialogoTaller.innerHTML = `
        <header class="barra-acciones">
            <h2 id="titulo-formulario-taller">${taller ? 'Editar taller' : 'Nuevo taller'}</h2>
            <button type="button" class="boton boton--secundario boton--pequeno" data-cerrar-formulario>Cerrar</button>
        </header>
        <form class="formulario formulario-taller" data-formulario-taller novalidate>
            ${CAMPOS_TALLER.map(({ nombre, etiqueta, tipo, limites }) => `
                <div class="campo${tipo === 'textarea' ? ' campo--ancho' : ''}">
                    <label for="taller-${nombre}">${etiqueta}</label>
                    ${tipo === 'textarea'
                        ? `<textarea id="taller-${nombre}" name="${nombre}" ${limites} required aria-describedby="error-taller-${nombre}"></textarea>`
                        : `<input type="${tipo}" id="taller-${nombre}" name="${nombre}" ${limites} required aria-describedby="error-taller-${nombre}">`}
                    <p class="error-campo" id="error-taller-${nombre}" data-error-campo="${nombre}" hidden></p>
                </div>`).join('')}
            <button type="submit" class="boton">${taller ? 'Guardar cambios' : 'Crear taller'}</button>
        </form>`;

    const formulario = dialogoTaller.querySelector('[data-formulario-taller]');
    // El backend exige fecha futura (@Future); el mínimo evita elegir una pasada desde el calendario
    formulario.elements.dateTime.min = fechaParaCampo(new Date());
    if (taller) {
        formulario.dataset.id = String(Number(taller.id));
        // Se asigna con .value (no dentro del HTML): así el texto del servidor nunca se interpreta como HTML
        for (const { nombre } of CAMPOS_TALLER) {
            formulario.elements[nombre].value = nombre === 'dateTime' ? String(taller.dateTime).slice(0, 16) : taller[nombre];
        }
    }
    dialogoTaller.showModal();
}

function limpiarErroresDeCampo(formulario) {
    for (const parrafo of formulario.querySelectorAll('[data-error-campo]')) {
        parrafo.hidden = true;
        parrafo.textContent = '';
    }
    for (const control of formulario.querySelectorAll('[aria-invalid]')) control.removeAttribute('aria-invalid');
}

function mostrarErroresDeCampo(formulario, errores) {
    for (const [campo, mensaje] of Object.entries(errores ?? {})) {
        const parrafo = formulario.querySelector(`[data-error-campo="${CSS.escape(campo)}"]`);
        if (!parrafo) continue;
        parrafo.textContent = mensaje;
        parrafo.hidden = false;
        formulario.elements[campo]?.setAttribute('aria-invalid', 'true');
    }
}

async function guardarTaller(formulario) {
    limpiarErroresDeCampo(formulario);
    if (!formulario.reportValidity()) return;

    const datos = new FormData(formulario);
    const capacidad = String(datos.get('maxCapacity')).trim();
    const cuerpo = {
        title: datos.get('title'),
        description: datos.get('description'),
        mentorName: datos.get('mentorName'),
        category: datos.get('category'),
        dateTime: datos.get('dateTime'),
        maxCapacity: capacidad === '' ? null : Number(capacidad),
    };
    const id = formulario.dataset.id;
    const boton = formulario.querySelector('[type="submit"]');
    const token = obtenerToken();
    boton.disabled = true;

    try {
        await (id ? put(`/api/workshops/${id}`, cuerpo) : post('/api/workshops', cuerpo));
        if (obtenerToken() !== token) return;
        dialogoTaller.close();
        mostrarAlerta(id ? 'Taller actualizado.' : 'Taller creado.', 'exito');
        await cargarTalleres();
    } catch (error) {
        // api.js ya mostró con mostrarAlerta el message del servidor; aquí se marca cada campo rechazado
        mostrarErroresDeCampo(formulario, error.erroresPorCampo);
    } finally {
        boton.disabled = false;
    }
}

async function cambiarEstado(selector) {
    const id = Number(selector.dataset.cambiarEstado);
    const destino = selector.value;
    const token = obtenerToken();
    if (!destino || estadosPendientes.has(id) || obtenerUsuario()?.role !== 'ADMIN') return;

    estadosPendientes.add(id);
    selector.disabled = true;
    try {
        await patch(`/api/workshops/${id}/status`, { status: destino });
        if (obtenerToken() === token) mostrarAlerta(`Estado cambiado a ${destino.replaceAll('_', ' ')}.`, 'exito');
    } catch {
        // api.js ya mostró el message del servidor (por ejemplo, el 409 de una transición no permitida)
    } finally {
        estadosPendientes.delete(id);
        selector.disabled = false;
        selector.value = '';
    }
    // Se recarga también tras un 409: el taller pudo cambiar de estado en otra pestaña
    if (obtenerToken() === token) await cargarTalleres();
}

async function verAsistentes(id, titulo) {
    if (obtenerUsuario()?.role !== 'ADMIN' || dialogo.open) return;

    dialogo.innerHTML = `
        <header class="barra-acciones">
            <h2 id="titulo-asistentes">Asistentes de ${escaparHtml(titulo)}</h2>
            <form method="dialog"><button class="boton boton--secundario boton--pequeno" autofocus>Cerrar</button></form>
        </header>
        <button type="button" class="boton boton--secundario" data-exportar>Descargar CSV</button>
        <div data-asistentes-lista aria-live="polite" aria-busy="true"><p>Cargando asistentes…</p></div>`;
    const lista = dialogo.querySelector('[data-asistentes-lista]');
    const token = obtenerToken();
    const descargar = dialogo.querySelector('[data-exportar]');
    descargar.addEventListener('click', async () => {
        descargar.disabled = true;
        try {
            const csv = await get(`/api/workshops/${id}/enrollments/export`);
            if (obtenerToken() !== token || !descargar.isConnected || !dialogo.open) return;
            const enlace = document.createElement('a');
            enlace.href = URL.createObjectURL(csv);
            enlace.download = `asistentes-${id}.csv`;
            enlace.click();
            setTimeout(() => URL.revokeObjectURL(enlace.href), 1000);
        } catch {
            // El cliente HTTP muestra el motivo del error.
        } finally {
            descargar.disabled = false;
        }
    });
    dialogo.showModal();

    try {
        const asistentes = await get(`/api/workshops/${id}/enrollments`);
        if (obtenerToken() !== token) return;

        lista.innerHTML = asistentes.length ? `
            <div class="tabla-asistentes">
                <table class="tabla" aria-label="Asistentes inscritos">
                    <thead><tr><th scope="col">Nombre</th><th scope="col">Correo</th><th scope="col">Fecha de inscripción</th></tr></thead>
                    <tbody>${asistentes.map((persona) => `
                        <tr><td>${escaparHtml(persona.userName)}</td><td>${escaparHtml(persona.userEmail)}</td>
                            <td>${mostrarFecha(persona.enrolledAt)}</td></tr>`).join('')}</tbody>
                </table>
            </div>` : '<p class="estado-vacio">Aún no hay asistentes inscritos.</p>';
    } catch {
        lista.innerHTML = '<p class="estado-vacio">No se pudieron cargar los asistentes. Cierra e intenta de nuevo.</p>';
    } finally {
        lista.removeAttribute('aria-busy');
    }
}

seccion.addEventListener('click', async (evento) => {
    const boton = evento.target.closest('button');
    if (!boton) return;
    if (boton.hasAttribute('data-actualizar')) {
        await cargarTalleres();
    } else if (boton.hasAttribute('data-inscribir') && obtenerUsuario()?.role === 'USER') {
        await cambiarInscripcion(Number(boton.dataset.inscribir), false, boton);
    } else if (boton.hasAttribute('data-pagina-anterior')) {
        irAPagina(paginaActual - 1);
    } else if (boton.hasAttribute('data-pagina-siguiente')) {
        irAPagina(paginaActual + 1);
    } else if (boton.hasAttribute('data-nuevo-taller')) {
        abrirFormularioTaller();
    } else if (boton.hasAttribute('data-editar')) {
        const taller = talleresVisibles.get(Number(boton.dataset.editar));
        if (taller) abrirFormularioTaller(taller);
    } else if (boton.hasAttribute('data-asistentes')) {
        await verAsistentes(Number(boton.dataset.asistentes), boton.closest('article').querySelector('h2').textContent);
    }
});

dialogoTaller.addEventListener('click', (evento) => {
    if (evento.target.closest('[data-cerrar-formulario]')) dialogoTaller.close();
});

dialogoTaller.addEventListener('submit', async (evento) => {
    evento.preventDefault();
    await guardarTaller(evento.target);
});

seccion.addEventListener('submit', (evento) => {
    if (!evento.target.matches('[data-filtros]')) return;
    evento.preventDefault();
    aplicarFiltros(true);
});

seccion.addEventListener('input', (evento) => {
    if (evento.target.closest('[data-filtros]') && evento.target.type === 'search') aplicarFiltros(false);
});

seccion.addEventListener('change', async (evento) => {
    if (evento.target.closest('[data-filtros]') && evento.target.tagName === 'SELECT') aplicarFiltros(true);
    if (evento.target.matches('[data-cambiar-estado]')) await cambiarEstado(evento.target);
});

window.addEventListener('inscripciones-actualizadas', () => {
    if (!seccion.hidden) cargarTalleres();
});

window.addEventListener('seccion-activada', ({ detail }) => {
    if (detail.id === seccion.id) cargarTalleres();
});

window.addEventListener('sesion-cerrada', () => {
    carga++;
    clearTimeout(esperaFiltros);
    filtros = { ...FILTROS_INICIALES };
    paginaActual = 0;
    seccion.replaceChildren();
    if (dialogo.open) dialogo.close();
    dialogo.replaceChildren();
    if (dialogoTaller.open) dialogoTaller.close();
    dialogoTaller.replaceChildren();
    talleresVisibles.clear();
});
