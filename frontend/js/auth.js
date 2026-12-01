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

// ---------- Inicio de sesión ----------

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
        // api.js ya mostró el mensaje exacto que envió el backend
    }
}

// Rellena el formulario con la cuenta de prueba del README (ayuda para quien evalúa)
function usarCredencialesDePrueba() {
    document.getElementById('login-email').value = 'admin@campustech.com';
    document.getElementById('login-password').value = 'Admin12345*';
    document.getElementById('login-password').focus();
}

// ---------- Vistas ----------

function mostrarLogin() {
    barraSuperior.hidden = true;
    secciones.forEach((seccion) => { seccion.hidden = true; });
    seccionLogin.hidden = false;
}

function mostrarAplicacion() {
    const usuario = obtenerUsuario();
    if (!usuario) {
        // Puede quedar un token suelto si los datos del usuario se perdieron: se descarta
        limpiarSesion();
        mostrarLogin();
        return;
    }

    // Una sesión guardada puede haber vencido mientras el navegador estaba cerrado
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

    // Cada pestaña declara en data-roles quién la puede ver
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

// ---------- Expiración de la sesión ----------

let temporizadorExpiracion = null;

// Cierra la sesión sola cuando el token venza, aunque el usuario no haga nada
function programarCierrePorExpiracion() {
    clearTimeout(temporizadorExpiracion);
    // setTimeout falla con valores mayores a ~24,8 días, por eso se limita
    const espera = Math.min(milisegundosRestantes(), 2_000_000_000);
    temporizadorExpiracion = setTimeout(() => {
        limpiarSesion();
        window.dispatchEvent(new CustomEvent('sesion-expirada'));
    }, espera);
}

// ---------- Cierre de sesión ----------

function cerrarSesion() {
    clearTimeout(temporizadorExpiracion);
    limpiarSesion();
    window.dispatchEvent(new CustomEvent('sesion-cerrada'));
    mostrarLogin();
}

// ---------- Arranque ----------

formularioLogin.addEventListener('submit', iniciarSesion);
document.getElementById('boton-credenciales-prueba').addEventListener('click', usarCredencialesDePrueba);
document.getElementById('boton-cerrar-sesion').addEventListener('click', cerrarSesion);
pestanas.forEach((pestana) => {
    pestana.addEventListener('click', () => activarSeccion(pestana.dataset.seccion));
});

// api.js emite este evento cuando el servidor responde 401 con una sesión activa
window.addEventListener('sesion-expirada', () => {
    window.dispatchEvent(new CustomEvent('sesion-cerrada'));
    mostrarLogin();
    mostrarAlerta('Tu sesión expiró. Inicia sesión de nuevo', 'aviso');
});

// Se espera a DOMContentLoaded para que los demás módulos ya estén escuchando los eventos
document.addEventListener('DOMContentLoaded', mostrarAplicacion);
