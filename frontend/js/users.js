// Módulo de Gestión de Usuarios (solo ADMIN): registro de usuarios y tabla con activar/desactivar.

import { get, patch, post } from './api.js';
import { escaparHtml, mostrarAlerta } from './ui.js';

const seccionUsuarios = document.getElementById('seccion-users');

function dibujarVista() {
    seccionUsuarios.innerHTML = `
        <h2>Gestión de usuarios</h2>
        <form id="formulario-usuario" class="tarjeta formulario formulario--rejilla espaciado">
            <h3>Registrar usuario</h3>

            <div class="campo">
                <label for="usuario-nombre-nuevo">Nombre</label>
                <input type="text" id="usuario-nombre-nuevo" maxlength="100" required>
            </div>

            <div class="campo">
                <label for="usuario-email-nuevo">Correo electrónico</label>
                <input type="email" id="usuario-email-nuevo" maxlength="150" required>
            </div>

            <div class="campo">
                <label for="usuario-password-nuevo">Contraseña (entre 8 y 72 caracteres)</label>
                <input type="password" id="usuario-password-nuevo" minlength="8" maxlength="72"
                       autocomplete="new-password" required>
            </div>

            <div class="campo">
                <label for="usuario-rol-nuevo">Rol</label>
                <select id="usuario-rol-nuevo" required>
                    <option value="USER">USER (participante)</option>
                    <option value="ADMIN">ADMIN (administrador)</option>
                </select>
            </div>

            <button type="submit" class="boton">Registrar usuario</button>
        </form>

        <div class="barra-acciones">
            <h3>Usuarios registrados</h3>
            <select id="filtro-rol-usuarios" aria-label="Filtrar por rol">
                <option value="">Todos los roles</option>
                <option value="USER">USER</option>
                <option value="ADMIN">ADMIN</option>
            </select>
        </div>
        <div id="tabla-usuarios"></div>
    `;

    document.getElementById('formulario-usuario').addEventListener('submit', registrarUsuario);
    document.getElementById('filtro-rol-usuarios').addEventListener('change', cargarUsuarios);
    cargarUsuarios();
}

async function registrarUsuario(evento) {
    evento.preventDefault();
    const formulario = evento.currentTarget;

    const datos = {
        name: document.getElementById('usuario-nombre-nuevo').value.trim(),
        email: document.getElementById('usuario-email-nuevo').value.trim(),
        password: document.getElementById('usuario-password-nuevo').value,
        role: document.getElementById('usuario-rol-nuevo').value,
    };

    try {
        const creado = await post('/api/users', datos);
        mostrarAlerta(`Usuario ${creado.email} registrado correctamente`, 'exito');
        formulario.reset();
        cargarUsuarios();
    } catch {
        // api.js ya mostró el mensaje del servidor (por ejemplo, correo duplicado)
    }
}

// Número de la última consulta lanzada: sirve para descartar respuestas viejas
let ultimaConsulta = 0;

async function cargarUsuarios() {
    const rol = document.getElementById('filtro-rol-usuarios').value;
    const url = rol ? `/api/users?role=${encodeURIComponent(rol)}` : '/api/users';
    const numeroConsulta = ++ultimaConsulta;

    try {
        const usuarios = await get(url);
        // Si el usuario cambió el filtro mientras esperaba, esta respuesta ya no es la actual
        if (numeroConsulta === ultimaConsulta) {
            dibujarTabla(usuarios);
        }
    } catch {
        // api.js ya mostró el error
    }
}

function dibujarTabla(usuarios) {
    const contenedor = document.getElementById('tabla-usuarios');

    if (usuarios.length === 0) {
        contenedor.innerHTML = '<p class="texto-suave">No hay usuarios para mostrar.</p>';
        return;
    }

    const filas = usuarios.map((usuario) => `
        <tr>
            <td data-label="Nombre">${escaparHtml(usuario.name)}</td>
            <td data-label="Correo">${escaparHtml(usuario.email)}</td>
            <td data-label="Rol"><span class="insignia insignia--${escaparHtml(usuario.role.toLowerCase())}">${escaparHtml(usuario.role)}</span></td>
            <td data-label="Estado">
                <span class="insignia insignia--${usuario.active ? 'activo' : 'inactivo'}">
                    ${usuario.active ? 'Activo' : 'Inactivo'}
                </span>
            </td>
            <td data-label="Acción">
                <button type="button"
                        class="boton boton--pequeno ${usuario.active ? 'boton--peligro' : ''}"
                        data-id="${escaparHtml(usuario.id)}"
                        data-activar="${!usuario.active}">
                    ${usuario.active ? 'Desactivar' : 'Activar'}
                </button>
            </td>
        </tr>
    `).join('');

    contenedor.innerHTML = `
        <table class="tabla">
            <thead>
                <tr><th>Nombre</th><th>Correo</th><th>Rol</th><th>Estado</th><th>Acción</th></tr>
            </thead>
            <tbody>${filas}</tbody>
        </table>
    `;

    contenedor.querySelectorAll('button[data-id]').forEach((boton) => {
        boton.addEventListener('click', () => cambiarEstado(boton.dataset.id, boton.dataset.activar === 'true'));
    });
}

async function cambiarEstado(idUsuario, activar) {
    try {
        const actualizado = await patch(`/api/users/${idUsuario}/active`, { active: activar });
        mostrarAlerta(
            `Cuenta de ${actualizado.email} ${actualizado.active ? 'activada' : 'desactivada'}`,
            'exito');
        cargarUsuarios();
    } catch {
        // api.js ya mostró el mensaje (por ejemplo, no puedes desactivar tu propia cuenta)
    }
}

window.addEventListener('seccion-activada', (evento) => {
    if (evento.detail.id === 'seccion-users') {
        dibujarVista();
    }
});

window.addEventListener('sesion-cerrada', () => {
    ultimaConsulta++; // descarta cualquier consulta que siga en vuelo
    seccionUsuarios.innerHTML = '';
});
