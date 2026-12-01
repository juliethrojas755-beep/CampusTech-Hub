// Cliente HTTP centralizado: todos los módulos usan SOLO estas funciones para llamar a la API.
//
// Importante para quien use este archivo:
//  - request() ya muestra una alerta visual con el mensaje del servidor cuando algo falla,
//    así que en los módulos basta con un try/catch que detenga el flujo (no repetir la alerta).
//  - Ante un 401 con sesión iniciada, limpia la sesión y avisa con el evento "sesion-expirada".

import { obtenerToken, limpiarSesion, tokenVencido } from './session.js';
import { mostrarAlerta } from './ui.js';

export const URL_BASE = 'http://localhost:8080';

/** Error que lanza request() cuando el servidor responde con un código de error. */
export class ErrorApi extends Error {
    constructor(estado, mensaje, erroresPorCampo = null) {
        super(mensaje);
        this.estado = estado;
        this.erroresPorCampo = erroresPorCampo;
    }
}

export async function request(method, url, body) {
    const cabeceras = { 'Content-Type': 'application/json' };
    const token = obtenerToken();

    // Si el token ya venció ni siquiera se llama a la API: se cierra la sesión directamente
    if (token && tokenVencido(token)) {
        limpiarSesion();
        window.dispatchEvent(new CustomEvent('sesion-expirada'));
        throw new ErrorApi(401, 'Tu sesión expiró. Inicia sesión de nuevo');
    }

    if (token) {
        cabeceras.Authorization = `Bearer ${token}`;
    }

    let respuesta;
    try {
        respuesta = await fetch(URL_BASE + url, {
            method,
            headers: cabeceras,
            body: body !== undefined ? JSON.stringify(body) : undefined,
        });
    } catch {
        const mensaje = 'No se pudo conectar con el servidor. Verifica que el backend esté encendido';
        mostrarAlerta(mensaje, 'error');
        throw new ErrorApi(0, mensaje);
    }

    if (respuesta.ok) {
        return respuesta.status === 204 ? null : respuesta.json();
    }

    throw await manejarError(respuesta, Boolean(token));
}

async function manejarError(respuesta, habiaSesion) {
    const datos = await respuesta.json().catch(() => null);
    const mensaje = construirMensaje(datos, respuesta.status);

    // 401 con sesión: el token venció o fue revocado, hay que volver al login
    if (respuesta.status === 401 && habiaSesion) {
        limpiarSesion();
        window.dispatchEvent(new CustomEvent('sesion-expirada'));
        return new ErrorApi(401, mensaje);
    }

    // 401 sin sesión es un login fallido; 403, 400, 404, 409 y 500 muestran el mensaje del servidor
    mostrarAlerta(mensaje, 'error');
    return new ErrorApi(respuesta.status, mensaje, datos?.fieldErrors ?? null);
}

function construirMensaje(datos, estado) {
    if (!datos?.message) {
        return `Error inesperado del servidor (${estado})`;
    }
    // En errores 400 de validación el servidor manda el detalle por campo
    const detalles = datos.fieldErrors ? Object.values(datos.fieldErrors) : [];
    return detalles.length > 0 ? `${datos.message}: ${detalles.join('. ')}` : datos.message;
}

export const get = (url) => request('GET', url);
export const post = (url, body) => request('POST', url, body);
export const put = (url, body) => request('PUT', url, body);
export const patch = (url, body) => request('PATCH', url, body);
export const del = (url) => request('DELETE', url);
