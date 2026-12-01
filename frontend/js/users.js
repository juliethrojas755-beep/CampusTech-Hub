// Módulo de Gestión de Usuarios (solo ADMIN): registro de nuevos usuarios.

import { post } from './api.js';
import { mostrarAlerta } from './ui.js';

const seccionUsuarios = document.getElementById('seccion-users');

function dibujarFormulario() {
    seccionUsuarios.innerHTML = `
        <h2>Gestión de usuarios</h2>
        <form id="formulario-usuario" class="tarjeta formulario espaciado">
            <h3>Registrar usuario</h3>

            <label for="usuario-nombre-nuevo">Nombre</label>
            <input type="text" id="usuario-nombre-nuevo" maxlength="100" required>

            <label for="usuario-email-nuevo">Correo electrónico</label>
            <input type="email" id="usuario-email-nuevo" maxlength="150" required>

            <label for="usuario-password-nuevo">Contraseña (mínimo 8 caracteres)</label>
            <input type="password" id="usuario-password-nuevo" minlength="8" maxlength="100"
                   autocomplete="new-password" required>

            <label for="usuario-rol-nuevo">Rol</label>
            <select id="usuario-rol-nuevo" required>
                <option value="USER">USER (participante)</option>
                <option value="ADMIN">ADMIN (administrador)</option>
            </select>

            <button type="submit" class="boton">Registrar usuario</button>
        </form>
    `;

    document.getElementById('formulario-usuario').addEventListener('submit', registrarUsuario);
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
    } catch {
        // api.js ya mostró el mensaje del servidor (por ejemplo, correo duplicado)
    }
}

window.addEventListener('seccion-activada', (evento) => {
    if (evento.detail.id === 'seccion-users') {
        dibujarFormulario();
    }
});

window.addEventListener('sesion-cerrada', () => {
    seccionUsuarios.innerHTML = '';
});
