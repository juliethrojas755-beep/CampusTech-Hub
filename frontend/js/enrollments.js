import { del, get, post } from './api.js';
import { obtenerToken } from './session.js';
import { escaparHtml, mostrarAlerta } from './ui.js';

const seccion = document.getElementById('seccion-enrollments');
const confirmacion = document.createElement('dialog');
confirmacion.className = 'modal dialogo-asistentes';
confirmacion.setAttribute('aria-labelledby', 'titulo-cancelar-inscripcion');
confirmacion.innerHTML = `
    <h2 id="titulo-cancelar-inscripcion">¿Cancelar inscripción?</h2>
    <p class="texto-suave">Si cancelas, el cupo quedará disponible para otra persona.</p>
    <form method="dialog" class="barra-acciones">
        <button type="submit" class="boton boton--secundario" value="conservar" autofocus>Conservar inscripción</button>
        <button type="submit" class="boton" value="cancelar">Confirmar cancelación</button>
    </form>`;
seccion.append(confirmacion);
const pendientes = new Set();
const fecha = new Intl.DateTimeFormat('es-CO', { dateStyle: 'medium', timeStyle: 'short' });
let carga = 0;

export function mostrarFecha(valor) {
    const momento = new Date(valor);
    return valor && Number.isFinite(momento.getTime()) ? fecha.format(momento) : 'Fecha sin definir';
}

export function listarInscripciones() {
    return get('/api/enrollments/my');
}

export async function cambiarInscripcion(id, cancelar, boton) {
    const token = obtenerToken();
    if (!token || pendientes.has(id)) return;
    pendientes.add(id);
    boton.disabled = true;

    try {
        const ruta = `/api/workshops/${id}/enroll`;
        await (cancelar ? del(ruta) : post(ruta));
        if (obtenerToken() === token) {
            mostrarAlerta(cancelar ? 'Inscripción cancelada. El cupo quedó libre.' : 'Inscripción confirmada.', 'exito');
        }
    } catch {
        // El cliente HTTP muestra el motivo del rechazo.
    } finally {
        pendientes.delete(id);
        boton.disabled = false;
    }

    // Actualizar también tras un conflicto con el estado del servidor.
    if (obtenerToken() === token) {
        window.dispatchEvent(new Event('inscripciones-actualizadas'));
    }
}

export function botonActualizar() {
    return '<button type="button" class="boton boton--secundario boton--pequeno" data-actualizar>Actualizar</button>';
}

async function cargarInscripciones() {
    const turno = ++carga;
    seccion.innerHTML = `
        <header class="barra-acciones espaciado"><h1>Mis inscripciones</h1>${botonActualizar()}</header>
        <div data-resultados aria-live="polite" aria-busy="true"><p class="estado-vacio">Cargando inscripciones…</p></div>`;
    seccion.append(confirmacion);
    const resultados = seccion.querySelector('[data-resultados]');

    try {
        const inscripciones = await listarInscripciones();
        if (turno !== carga) return;
        resultados.innerHTML = inscripciones.length ? `
            <div class="tarjetas">${inscripciones.map((inscripcion) => `
                <article class="tarjeta tarjeta-inscripcion">
                    <h2>${escaparHtml(inscripcion.workshopTitle)}</h2>
                    <p>${mostrarFecha(inscripcion.workshopDateTime)}</p>
                    <p class="texto-suave">${escaparHtml(inscripcion.workshopStatus.replaceAll('_', ' '))}</p>
                    ${inscripcion.workshopStatus === 'PROGRAMADO' ? `
                        <button type="button" class="boton boton--secundario" data-cancelar="${Number(inscripcion.workshopId)}">
                            Cancelar inscripción
                        </button>` : ''}
                </article>`).join('')}</div>` :
            '<p class="estado-vacio">Aún no tienes inscripciones. Puedes reservar un cupo en Talleres.</p>';
    } catch {
        if (turno === carga) resultados.innerHTML = '<p class="estado-vacio">No se pudieron cargar las inscripciones. Intenta actualizar.</p>';
    } finally {
        resultados.removeAttribute('aria-busy');
    }
}

function confirmarCancelacion() {
    confirmacion.returnValue = '';
    return new Promise((resolver) => {
        confirmacion.addEventListener('close', () => {
            resolver(confirmacion.returnValue === 'cancelar');
        }, { once: true });
        confirmacion.showModal();
    });
}

seccion.addEventListener('click', async (evento) => {
    const boton = evento.target.closest('button');
    if (!boton) return;
    if (boton.hasAttribute('data-actualizar')) {
        await cargarInscripciones();
    } else if (boton.hasAttribute('data-cancelar') && !confirmacion.open && await confirmarCancelacion()) {
        await cambiarInscripcion(Number(boton.dataset.cancelar), true, boton);
    }
});

window.addEventListener('inscripciones-actualizadas', () => {
    if (!seccion.hidden) cargarInscripciones();
});

window.addEventListener('seccion-activada', ({ detail }) => {
    if (detail.id === seccion.id && detail.usuario?.role === 'USER') cargarInscripciones();
});

window.addEventListener('sesion-cerrada', () => {
    carga++;
    if (confirmacion.open) confirmacion.close('conservar');
    seccion.replaceChildren();
});
