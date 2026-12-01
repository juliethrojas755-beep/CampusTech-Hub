// Utilidades de interfaz compartidas por todos los módulos.

/**
 * Muestra una alerta visual temporal. Tipos: 'exito', 'error' o 'aviso'.
 * Hacer clic sobre la alerta la cierra.
 */
export function mostrarAlerta(mensaje, tipo = 'error', duracionEnMilisegundos = 5000) {
    const contenedor = document.getElementById('contenedor-alertas');
    if (!contenedor) {
        return;
    }

    const alerta = document.createElement('div');
    alerta.className = `alerta alerta--${tipo}`;
    alerta.setAttribute('role', 'alert');
    alerta.textContent = mensaje;
    alerta.addEventListener('click', () => alerta.remove());

    contenedor.appendChild(alerta);
    setTimeout(() => alerta.remove(), duracionEnMilisegundos);
}

/**
 * Escapa texto antes de meterlo en innerHTML. Siempre úsala con datos que vienen
 * del servidor (nombres, títulos, correos) para evitar inyección de HTML.
 */
export function escaparHtml(texto) {
    return String(texto ?? '')
        .replaceAll('&', '&amp;')
        .replaceAll('<', '&lt;')
        .replaceAll('>', '&gt;')
        .replaceAll('"', '&quot;')
        .replaceAll("'", '&#39;');
}

/**
 * Abre un modal con el título y el contenido (un nodo del DOM) indicados.
 * Devuelve la función para cerrarlo. También se cierra con Escape o al hacer clic fuera.
 */
export function abrirModal(titulo, contenido) {
    const fondo = document.createElement('div');
    fondo.className = 'modal-fondo';

    const modal = document.createElement('div');
    modal.className = 'modal';

    const encabezado = document.createElement('div');
    encabezado.className = 'barra-acciones';

    const tituloModal = document.createElement('h2');
    tituloModal.textContent = titulo;

    const botonCerrar = document.createElement('button');
    botonCerrar.type = 'button';
    botonCerrar.className = 'boton boton--secundario boton--pequeno';
    botonCerrar.textContent = 'Cerrar';

    encabezado.append(tituloModal, botonCerrar);
    modal.append(encabezado, contenido);
    fondo.appendChild(modal);
    document.body.appendChild(fondo);

    const cerrar = () => {
        document.removeEventListener('keydown', alPresionarTecla);
        fondo.remove();
    };
    const alPresionarTecla = (evento) => {
        if (evento.key === 'Escape') {
            cerrar();
        }
    };

    botonCerrar.addEventListener('click', cerrar);
    fondo.addEventListener('click', (evento) => {
        if (evento.target === fondo) {
            cerrar();
        }
    });
    document.addEventListener('keydown', alPresionarTecla);

    return cerrar;
}
