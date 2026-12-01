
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

export function escaparHtml(texto) {
    return String(texto ?? '')
        .replaceAll('&', '&amp;')
        .replaceAll('<', '&lt;')
        .replaceAll('>', '&gt;')
        .replaceAll('"', '&quot;')
        .replaceAll("'", '&#39;');
}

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
