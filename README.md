# CampusTech Hub

Plataforma web para publicar talleres y mentorías técnicas e inscribirse en ellos.
API REST con Spring Boot y cliente web en HTML, CSS y JavaScript puro.

> README mínimo de la Fase 0. La versión completa (integrantes, endpoints, capturas) se agrega en la Fase 5.

## Estructura

```
campustech-hub/
├── backend/    proyecto Maven (Spring Boot 3, Java 21)
├── frontend/   cliente web estático (se abre con Live Server en el puerto 5500)
├── database/   schema.sql y diagrama ER
├── README.md
└── AI_USAGE.md
```

## Cómo arrancar el backend

1. Instalar Java 21, Maven y MySQL 8.
2. Copiar `backend/.env.example` a `backend/.env` y poner tus valores (el archivo no se sube a git).
3. Desde `backend/`:

```bash
mvn spring-boot:run
```

La API queda en `http://localhost:8080`.

### Con IntelliJ IDEA

1. `File > Open` y elegir `backend/pom.xml` (o la carpeta `backend`) → *Open as Project*. Maven descarga las dependencias.
2. Instalar/activar el plugin **Lombok** y marcar `Settings > Build > Compiler > Annotation Processors > Enable annotation processing`.
3. Usar **JDK 21** (`File > Project Structure > Project SDK`).
4. Crear `backend/.env` a partir de `backend/.env.example` (la aplicación lo encuentra tanto si IntelliJ ejecuta desde la raíz como desde `backend/`).
5. Ejecutar la clase `CampusTechHubApplication`.

## Seguridad y credenciales

- **Autenticación:** JWT firmado (HS256) que se obtiene en `POST /api/auth/login` y se envía en el
  encabezado `Authorization: Bearer <token>`. La API no guarda sesión (STATELESS).
- **No hay registro público.** Solo un `ADMIN` autenticado puede crear cuentas con `POST /api/users`.
  Un `USER` que lo intente recibe `403`.
- **Contraseñas** guardadas con BCrypt. Una cuenta desactivada recibe `401` al iniciar sesión y pierde
  el acceso aunque su token no haya vencido.
- **Credenciales fuera del código:** `application.properties` lee variables de entorno
  (`DB_URL`, `DB_USER`, `DB_PASSWORD`, `JWT_SECRET`, `JWT_EXPIRATION_MS`, `ADMIN_EMAIL`, `ADMIN_PASSWORD`)
  desde el sistema o desde `backend/.env` (ignorado por git). La plantilla está en
  `backend/.env.example` y `backend/src/main/resources/application-example.properties`.
- **Errores 401 y 403** usan el mismo JSON que el resto de la API (`timestamp, status, error, message, path`).

### Administrador inicial

Al arrancar con la base vacía se crea automáticamente un `ADMIN` con los valores de `ADMIN_EMAIL` y
`ADMIN_PASSWORD`. Con la plantilla de ejemplo son:

| Correo | Contraseña |
|---|---|
| `admin@campustech.com` | `Admin12345*` |

Cámbiala en tu `.env` y no uses estos valores fuera de pruebas.

## Cómo abrir el frontend

Abrir `frontend/index.html` con la extensión Live Server de VS Code (`http://127.0.0.1:5500`).
