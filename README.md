# CampusTech Hub

Plataforma web para publicar talleres y mentorías técnicas e inscribirse en ellos.
API REST con Spring Boot y cliente web en HTML, CSS y JavaScript puro.

> Para reservar un cupo, consultar asistentes o exportar el CSV, ve a [Inscripciones a talleres](#inscripciones-a-talleres).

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

## Inscripciones a talleres

**Responsable del módulo:** Juliana. El módulo permite reservar y liberar cupos, consultar inscripciones y descargar la lista de asistentes de un taller.

### Uso desde el navegador

- **USER.** En **Talleres**, elige un taller programado con cupos y pulsa **Inscribirme**. La reserva aparece en **Mis inscripciones**. Para liberar el cupo, pulsa **Cancelar inscripción** y confirma mientras el taller siga programado.
- **ADMIN.** En **Talleres**, pulsa **Ver asistentes**. El listado muestra el nombre, el correo y la fecha de inscripción. **Descargar CSV** guarda esos mismos campos en un archivo UTF-8 llamado `asistentes-{id}.csv`.

**Vista de un taller de prueba como ADMIN**

![Tarjeta del taller con los cupos disponibles y el botón Ver asistentes](docs/inscripciones/taller.png)

**Lista de asistentes del mismo taller**

![Lista de dos asistentes de prueba y botón Descargar CSV](docs/inscripciones/asistentes.png)

### API de inscripciones

Las cinco operaciones requieren el token JWT del rol indicado. Se pueden probar desde [Swagger local](http://localhost:8080/swagger-ui/index.html).

| Método y ruta | Rol | Resultado |
|---|---|---|
| `POST /api/workshops/{workshopId}/enroll` | USER | `201` con la inscripción. Ocupa un cupo. |
| `DELETE /api/workshops/{workshopId}/enroll` | USER | `204` sin cuerpo. Libera un cupo. |
| `GET /api/enrollments/my` | USER | `200` con las inscripciones propias. |
| `GET /api/workshops/{workshopId}/enrollments` | ADMIN | `200` con los asistentes del taller. |
| `GET /api/workshops/{workshopId}/enrollments/export` | ADMIN | `200` con el archivo CSV. |

La API devuelve `401` si falta la autenticación y `403` si el rol carece de permiso. Reservar devuelve `409` si el taller está lleno, si ya existe la inscripción, si el taller no está programado o si la persona ya tiene otro taller programado con la misma fecha y hora de inicio. Cancelar también requiere que el taller esté programado. Un taller inexistente o una inscripción inexistente al cancelar devuelven `404`.

### Pruebas del módulo

Desde `backend/`, ejecuta `mvn test` para correr la suite automatizada. La validación de la fase 4 registró 82 pruebas aprobadas. En las pruebas con MySQL 8.0.46, dos solicitudes simultáneas por el último cupo devolvieron un `201` y un `409`. Ocurrió lo mismo cuando una persona intentó reservar dos talleres a la misma hora. En ambos casos se comprobó que solo se guardó la inscripción aceptada.

En Chrome se descargó el CSV como ADMIN. Los nombres y correos coincidieron con los de la tabla y las fechas coincidieron con las devueltas por la API. El [registro de uso de IA](AI_USAGE.md) recoge los resultados de estas pruebas.
