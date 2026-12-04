// Cliente HTTP centralizado: todos los módulos usan SOLO estas funciones para llamar a la API.
//
// Importante para quien use este archivo:
//  - request() ya muestra una alerta visual con el mensaje del servidor cuando algo falla,
//    así que en los módulos basta con un try/catch que detenga el flujo (no repetir la alerta).
//  - Ante un 401 con sesión iniciada, limpia la sesión y avisa con el evento "sesion-expirada".

import { obtenerToken, limpiarSesion, tokenVencido } from './session.js';
import { mostrarAlerta } from './ui.js';

export const URL_BASE = 'http://localhost:8080';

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
        if (respuesta.headers.get('Content-Type')?.split(';')[0] === 'text/csv') {
            return respuesta.blob();
        }
        return respuesta.status === 204 ? null : respuesta.json();
    }

    throw await manejarError(respuesta, Boolean(token));
}

async function manejarError(respuesta, habiaSesion) {
    const datos = await respuesta.json().catch(() => null);
    const mensaje = construirMensaje(datos, respuesta.status);

    if (respuesta.status === 401 && habiaSesion) {
        limpiarSesion();
        window.dispatchEvent(new CustomEvent('sesion-expirada'));
        return new ErrorApi(401, mensaje);
    }

    mostrarAlerta(mensaje, 'error');
    return new ErrorApi(respuesta.status, mensaje, datos?.fieldErrors ?? null);
}

function construirMensaje(datos, estado) {
    if (!datos?.message) {
        return `Error inesperado del servidor (${estado})`;
    }
    const detalles = datos.fieldErrors ? Object.values(datos.fieldErrors) : [];
    return detalles.length > 0 ? `${datos.message}: ${detalles.join('. ')}` : datos.message;
}

export const get = (url) => request('GET', url);
export const post = (url, body) => request('POST', url, body);
export const put = (url, body) => request('PUT', url, body);
export const patch = (url, body) => request('PATCH', url, body);
export const del = (url) => request('DELETE', url);
