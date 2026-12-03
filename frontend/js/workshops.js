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
            <p><strong>${Number(taller.availableSlots)}</strong> de ${Number(taller.maxCapacity)} cupos disponibles</p>
            <div class="acciones-taller">${accion}</div>
        </article>`;
}

async function cargarTalleres() {
    const rol = obtenerUsuario()?.role;
    if (!rol) return;

    const turno = ++carga;
    seccion.innerHTML = `
        <header class="barra-acciones espaciado"><h1>Talleres</h1>${botonActualizar()}</header>
        <div data-resultados aria-live="polite" aria-busy="true"><p class="estado-vacio">Cargando talleres…</p></div>`;
    const resultados = seccion.querySelector('[data-resultados]');

    try {
        const [talleres, inscripciones] = await Promise.all([
            get('/api/workshops'),
            rol === 'USER' ? listarInscripciones() : [],
        ]);
        if (turno !== carga) return;

        const inscritos = new Set(inscripciones.map(({ workshopId }) => workshopId));
        resultados.innerHTML = talleres.length ? `
            <div class="tarjetas">${talleres.map((taller) => tarjetaTaller(taller, rol, inscritos.has(taller.id))).join('')}</div>` :
            '<p class="estado-vacio">Todavía no hay talleres publicados.</p>';
    } catch {
        if (turno === carga) resultados.innerHTML = '<p class="estado-vacio">No se pudieron cargar los talleres. Intenta actualizar.</p>';
    } finally {
        resultados.removeAttribute('aria-busy');
    }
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
    } else if (boton.hasAttribute('data-asistentes')) {
        await verAsistentes(Number(boton.dataset.asistentes), boton.closest('article').querySelector('h2').textContent);
    }
});

window.addEventListener('inscripciones-actualizadas', () => {
    if (!seccion.hidden) cargarTalleres();
});

window.addEventListener('seccion-activada', ({ detail }) => {
    if (detail.id === seccion.id) cargarTalleres();
});

window.addEventListener('sesion-cerrada', () => {
    carga++;
    seccion.replaceChildren();
    if (dialogo.open) dialogo.close();
    dialogo.replaceChildren();
});
