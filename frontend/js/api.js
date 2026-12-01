// Cliente HTTP centralizado: todos los módulos usan SOLO estas funciones para llamar a la API.

export const URL_BASE = 'http://localhost:8080';
const CLAVE_TOKEN = 'token';

export function obtenerToken() {
    return localStorage.getItem(CLAVE_TOKEN);
}

export async function request(method, url, body) {
    const cabeceras = { 'Content-Type': 'application/json' };
    const token = obtenerToken();
    if (token) {
        cabeceras.Authorization = `Bearer ${token}`;
    }

    const respuesta = await fetch(URL_BASE + url, {
        method,
        headers: cabeceras,
        body: body !== undefined ? JSON.stringify(body) : undefined,
    });

    if (respuesta.status === 204) {
        return null;
    }
    return respuesta.json();
}

export const get = (url) => request('GET', url);
export const post = (url, body) => request('POST', url, body);
export const put = (url, body) => request('PUT', url, body);
export const patch = (url, body) => request('PATCH', url, body);
export const del = (url) => request('DELETE', url);
