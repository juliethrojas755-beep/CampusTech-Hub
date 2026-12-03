import { get } from './api.js';
import { botonActualizar, cambiarInscripcion, listarInscripciones, mostrarFecha } from './enrollments.js';
import { obtenerToken, obtenerUsuario } from './session.js';
import { escaparHtml } from './ui.js';

const seccion = document.getElementById('seccion-workshops');
const dialogo = document.createElement('dialog');
dialogo.className = 'modal dialogo-asistentes';
dialogo.setAttribute('aria-labelledby', 'titulo-asistentes');
document.body.append(dialogo);

let carga = 0;

const ESTADOS = ['PROGRAMADO', 'EN_CURSO', 'FINALIZADO', 'CANCELADO'];
const FILTROS_INICIALES = { status: '', category: '' };
let filtros = { ...FILTROS_INICIALES };
let esperaFiltros;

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
            <div class="acciones-taller">${accion}</div>
        </article>`;
}

// Estructura fija (encabezado y filtros) que se dibuja una vez; cada recarga solo cambia los resultados,
// así lo que la persona escribió en los filtros no se borra
function prepararSeccion() {
    const existente = seccion.querySelector('[data-resultados]');
    if (existente) return existente;

    seccion.innerHTML = `
        <header class="barra-acciones espaciado"><h1>Talleres</h1>${botonActualizar()}</header>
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
        </form>
        <div data-resultados aria-live="polite"></div>`;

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
    const consulta = parametros.toString();
    return consulta ? `/api/workshops?${consulta}` : '/api/workshops';
}

async function cargarTalleres() {
    const rol = obtenerUsuario()?.role;
    if (!rol) return;

    const turno = ++carga;
    const resultados = prepararSeccion();
    resultados.setAttribute('aria-busy', 'true');
    if (!resultados.hasChildNodes()) resultados.innerHTML = '<p class="estado-vacio">Cargando talleres…</p>';

    try {
        const [talleres, inscripciones] = await Promise.all([
            get(rutaCatalogo()),
            rol === 'USER' ? listarInscripciones() : [],
        ]);
        if (turno !== carga) return;

        const inscritos = new Set(inscripciones.map(({ workshopId }) => workshopId));
        const hayFiltros = Object.values(filtros).some((valor) => String(valor).trim() !== '');
        resultados.innerHTML = talleres.length ? `
            <div class="tarjetas">${talleres.map((taller) => tarjetaTaller(taller, rol, inscritos.has(taller.id))).join('')}</div>` :
            `<p class="estado-vacio">${hayFiltros ? 'Ningún taller coincide con los filtros.' : 'Todavía no hay talleres publicados.'}</p>`;
    } catch {
        if (turno === carga) resultados.innerHTML = '<p class="estado-vacio">No se pudieron cargar los talleres. Intenta actualizar.</p>';
    } finally {
        // Solo la consulta más reciente quita el aviso de carga; una respuesta vieja no debe hacerlo
        if (turno === carga) resultados.removeAttribute('aria-busy');
    }
}

function aplicarFiltros(inmediato) {
    const formulario = seccion.querySelector('[data-filtros]');
    if (!formulario) return;
    filtros = { ...filtros, status: formulario.elements.status.value, category: formulario.elements.category.value };

    clearTimeout(esperaFiltros);
    // Al escribir se espera una pausa breve para no consultar al servidor en cada tecla
    esperaFiltros = setTimeout(cargarTalleres, inmediato ? 0 : 350);
}

async function verAsistentes(id, titulo) {
    if (obtenerUsuario()?.role !== 'ADMIN' || dialogo.open) return;

    dialogo.innerHTML = `
        <header class="barra-acciones">
            <h2 id="titulo-asistentes">Asistentes de ${escaparHtml(titulo)}</h2>
            <form method="dialog"><button class="boton boton--secundario boton--pequeno" autofocus>Cerrar</button></form>
        </header>
        <div data-asistentes-lista aria-live="polite" aria-busy="true"><p>Cargando asistentes…</p></div>`;
    const lista = dialogo.querySelector('[data-asistentes-lista]');
    const token = obtenerToken();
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
    } else if (boton.hasAttribute('data-asistentes')) {
        await verAsistentes(Number(boton.dataset.asistentes), boton.closest('article').querySelector('h2').textContent);
    }
});

seccion.addEventListener('submit', (evento) => {
    if (!evento.target.matches('[data-filtros]')) return;
    evento.preventDefault();
    aplicarFiltros(true);
});

seccion.addEventListener('input', (evento) => {
    if (evento.target.closest('[data-filtros]') && evento.target.type === 'search') aplicarFiltros(false);
});

seccion.addEventListener('change', (evento) => {
    if (evento.target.closest('[data-filtros]') && evento.target.tagName === 'SELECT') aplicarFiltros(true);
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
    seccion.replaceChildren();
    if (dialogo.open) dialogo.close();
    dialogo.replaceChildren();
});
