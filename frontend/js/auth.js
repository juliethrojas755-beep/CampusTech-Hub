// Inicio y cierre de sesión, barra superior y pestañas según el rol.
//
// Eventos que emite (los demás módulos los escuchan para llenar su sección):
//  - "seccion-activada"  detail: { id, usuario }   cuando se muestra una pestaña
//  - "sesion-cerrada"                              cuando se cierra la sesión

import { post } from './api.js';
import { guardarSesion, limpiarSesion, milisegundosRestantes, obtenerUsuario, tokenVencido } from './session.js';
import { mostrarAlerta } from './ui.js';

const formularioLogin = document.getElementById('formulario-login');
const seccionLogin = document.getElementById('seccion-login');
const barraSuperior = document.getElementById('barra-superior');
const pestanas = document.querySelectorAll('.pestana');
const secciones = document.querySelectorAll('.seccion');

async function iniciarSesion(evento) {
    evento.preventDefault();

    const email = document.getElementById('login-email').value.trim();
    const password = document.getElementById('login-password').value;

    try {
        const respuesta = await post('/api/auth/login', { email, password });
        guardarSesion(respuesta);
        formularioLogin.reset();
        mostrarAplicacion();
    } catch {
    }
}

function usarCredencialesDePrueba() {
    document.getElementById('login-email').value = 'admin@campustech.com';
    document.getElementById('login-password').value = 'Admin12345*';
    document.getElementById('login-password').focus();
}

function mostrarLogin() {
    barraSuperior.hidden = true;
    secciones.forEach((seccion) => { seccion.hidden = true; });
    seccionLogin.hidden = false;
}

function mostrarAplicacion() {
    const usuario = obtenerUsuario();
    if (!usuario) {
        limpiarSesion();
        mostrarLogin();
        return;
    }

    if (tokenVencido()) {
        limpiarSesion();
        mostrarLogin();
        mostrarAlerta('Tu sesión expiró. Inicia sesión de nuevo', 'aviso');
        return;
    }
    programarCierrePorExpiracion();

    seccionLogin.hidden = true;
    barraSuperior.hidden = false;

    document.getElementById('usuario-nombre').textContent = usuario.name;
    document.getElementById('usuario-avatar').textContent = usuario.name.trim().charAt(0).toUpperCase();
    const insigniaRol = document.getElementById('usuario-rol');
    insigniaRol.textContent = usuario.role;
    insigniaRol.className = `insignia insignia--${usuario.role.toLowerCase()}`;

    const pestanasPermitidas = [...pestanas].filter(
        (pestana) => pestana.dataset.roles.split(',').includes(usuario.role));
    pestanas.forEach((pestana) => { pestana.hidden = !pestanasPermitidas.includes(pestana); });

    if (pestanasPermitidas.length > 0) {
        activarSeccion(pestanasPermitidas[0].dataset.seccion);
    }
}

function activarSeccion(idSeccion) {
    secciones.forEach((seccion) => {
        seccion.hidden = seccion.id !== idSeccion;
    });
    pestanas.forEach((pestana) => {
        pestana.classList.toggle('pestana--activa', pestana.dataset.seccion === idSeccion);
    });

    window.dispatchEvent(new CustomEvent('seccion-activada', {
        detail: { id: idSeccion, usuario: obtenerUsuario() },
    }));
}

let temporizadorExpiracion = null;

function programarCierrePorExpiracion() {
    clearTimeout(temporizadorExpiracion);
    const espera = Math.min(milisegundosRestantes(), 2_000_000_000);
    temporizadorExpiracion = setTimeout(() => {
        limpiarSesion();
        window.dispatchEvent(new CustomEvent('sesion-expirada'));
    }, espera);
}

function cerrarSesion() {
    clearTimeout(temporizadorExpiracion);
    limpiarSesion();
    window.dispatchEvent(new CustomEvent('sesion-cerrada'));
    mostrarLogin();
}

formularioLogin.addEventListener('submit', iniciarSesion);
document.getElementById('boton-credenciales-prueba').addEventListener('click', usarCredencialesDePrueba);
document.getElementById('boton-cerrar-sesion').addEventListener('click', cerrarSesion);
pestanas.forEach((pestana) => {
    pestana.addEventListener('click', () => activarSeccion(pestana.dataset.seccion));
});

window.addEventListener('sesion-expirada', () => {
    window.dispatchEvent(new CustomEvent('sesion-cerrada'));
    mostrarLogin();
    mostrarAlerta('Tu sesión expiró. Inicia sesión de nuevo', 'aviso');
});

document.addEventListener('DOMContentLoaded', mostrarAplicacion);
