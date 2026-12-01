
const CLAVE_TOKEN = 'token';
const CLAVE_USUARIO = 'usuario';

export function obtenerToken() {
    return localStorage.getItem(CLAVE_TOKEN);
}

export function obtenerUsuario() {
    const texto = localStorage.getItem(CLAVE_USUARIO);
    if (!texto) {
        return null;
    }
    try {
        return JSON.parse(texto);
    } catch {
        return null;
    }
}

export function guardarSesion(respuestaLogin) {
    const { token, email, name, role } = respuestaLogin;
    localStorage.setItem(CLAVE_TOKEN, token);
    localStorage.setItem(CLAVE_USUARIO, JSON.stringify({ email, name, role }));
}

export function limpiarSesion() {
    localStorage.removeItem(CLAVE_TOKEN);
    localStorage.removeItem(CLAVE_USUARIO);
}

export function decodificarToken(token) {
    try {
        const base64 = token.split('.')[1].replaceAll('-', '+').replaceAll('_', '/');
        const json = decodeURIComponent(
            atob(base64)
                .split('')
                .map((caracter) => '%' + caracter.charCodeAt(0).toString(16).padStart(2, '0'))
                .join(''));
        return JSON.parse(json);
    } catch {
        return null;
    }
}

export function milisegundosRestantes(token = obtenerToken()) {
    const payload = token ? decodificarToken(token) : null;
    if (!payload?.exp) {
        return 0;
    }
    return Math.max(0, payload.exp * 1000 - Date.now());
}

export function tokenVencido(token = obtenerToken()) {
    return milisegundosRestantes(token) === 0;
}
