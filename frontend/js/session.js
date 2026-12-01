// Manejo de la sesión guardada en localStorage (token y datos del usuario).

const CLAVE_TOKEN = 'token';
const CLAVE_USUARIO = 'usuario';

export function obtenerToken() {
    return localStorage.getItem(CLAVE_TOKEN);
}

/** Devuelve { email, name, role } o null si no hay sesión. */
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

/** Guarda la respuesta de POST /api/auth/login. */
export function guardarSesion(respuestaLogin) {
    const { token, email, name, role } = respuestaLogin;
    localStorage.setItem(CLAVE_TOKEN, token);
    localStorage.setItem(CLAVE_USUARIO, JSON.stringify({ email, name, role }));
}

export function limpiarSesion() {
    localStorage.removeItem(CLAVE_TOKEN);
    localStorage.removeItem(CLAVE_USUARIO);
}

/** Lee el payload del JWT (la parte del medio). Devuelve null si el token está mal formado. */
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

/** Milisegundos que le quedan al token. Devuelve 0 si ya venció o es ilegible. */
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
