# CampusTech Hub

Plataforma web para publicar talleres y mentorías técnicas e inscribirse en ellos.
API REST con Spring Boot y cliente web en HTML, CSS y JavaScript puro.

> Para reservar un cupo, consultar asistentes o exportar el CSV, ve a [Inscripciones a talleres](#inscripciones-a-talleres).

## Arquitectura

El sistema usa una **arquitectura cliente-servidor desacoplada**: el backend y el frontend son dos
aplicaciones independientes que se comunican por HTTP con mensajes JSON.

```
┌─────────────────────────┐         HTTP + JSON          ┌──────────────────────────┐
│  Frontend (estático)    │  ──────────────────────────► │  Backend (API REST)      │
│  HTML5 · CSS3 · JS ES6  │  ◄────────────────────────── │  Spring Boot 3 · Java 21 │
│  Live Server :5500      │   Authorization: Bearer JWT  │  :8080                   │
└─────────────────────────┘                              └────────────┬─────────────┘
                                                                      │ JPA / Hibernate
                                                         ┌────────────▼─────────────┐
                                                         │  MySQL 8                 │
                                                         │  users · workshops ·     │
                                                         │  enrollments             │
                                                         └──────────────────────────┘
```

El backend no guarda sesión (**STATELESS**): cada petición se autentica con un JWT que viaja en el
encabezado `Authorization`. El frontend guarda ese token en `localStorage` y lo adjunta en cada
llamada `fetch`. Las peticiones entre ambos puertos funcionan gracias a la configuración **CORS**.

El código del backend sigue una separación estricta de responsabilidades por paquetes:

| Paquete | Responsabilidad |
|---|---|
| `config` | Beans de la aplicación: BCrypt, `AuthenticationProvider`, CORS, OpenAPI y el `DataInitializer` |
| `controller` | Endpoints REST. Reciben y devuelven solo DTO |
| `dto` | Objetos de entrada y salida como `record` de Java 21 |
| `exception` | Excepciones de negocio y `GlobalExceptionHandler` con `@RestControllerAdvice` |
| `model` | Entidades JPA (`User`, `Workshop`, `Enrollment`) y sus enums |
| `repository` | Interfaces `JpaRepository` con consultas derivadas y JPQL |
| `security` | Filtro JWT, `SecurityConfig` y el manejador de errores 401/403 |
| `service` | Reglas de negocio y control transaccional |

## Tecnologías

| Capa | Tecnología |
|---|---|
| Lenguaje | Java 21 |
| Framework | Spring Boot 3.5.7 (Web, Data JPA, Security, Validation) |
| Seguridad | Spring Security + JWT (jjwt 0.12.6, HS256) y BCrypt |
| Base de datos | MySQL 8 con Hibernate / JPA |
| Documentación | SpringDoc OpenAPI 2.8.13 (Swagger UI) |
| Build | Maven |
| Pruebas | JUnit 5, Mockito, Spring MockMvc y H2 en memoria |
| Frontend | HTML5, CSS3 y JavaScript ES6 (módulos, `fetch`), sin frameworks |
| Control de versiones | Git y GitHub |

## Estructura

```
campustech-hub/
├── backend/    proyecto Maven (Spring Boot 3, Java 21)
├── frontend/   cliente web estático (se abre con Live Server en el puerto 5500)
├── database/   schema.sql y diagrama ER
├── docs/       capturas de las vistas del sistema
├── README.md
└── AI_USAGE.md
```

## Cómo arrancar el backend

1. Instalar Java 21, Maven y MySQL 8.
2. Copiar `backend/.env.example` a `backend/.env` y poner tus valores (el archivo no se sube a git).
   Cada integrante usa su propia base de datos local con sus propias credenciales.
3. Desde `backend/`:

```bash
mvn spring-boot:run
```

La API queda en `http://localhost:8080`. Al arrancar, Hibernate crea la base `campustech_hub` y sus
tablas automáticamente; el esquema equivalente está versionado en [`database/schema.sql`](database/schema.sql)
junto al [diagrama entidad-relación](database/diagrama-er.png).

### Con IntelliJ IDEA

1. `File > Open` y elegir `backend/pom.xml` (o la carpeta `backend`) → *Open as Project*. Maven descarga las dependencias.
2. Instalar/activar el plugin **Lombok** y marcar `Settings > Build > Compiler > Annotation Processors > Enable annotation processing`.
3. Usar **JDK 21** (`File > Project Structure > Project SDK`).
4. Crear `backend/.env` a partir de `backend/.env.example` (la aplicación lo encuentra tanto si IntelliJ ejecuta desde la raíz como desde `backend/`).
5. Ejecutar la clase `CampusTechHubApplication`.

## Cómo cargar los talleres de prueba

Con el esquema de `campustech_hub` creado y el cliente `mysql` instalado, abre una terminal en la raíz del repositorio. Sustituye `mi_usuario` por tu usuario local de MySQL. El cliente te pedirá la contraseña.

En Bash o en el símbolo del sistema de Windows (CMD):

```sh
mysql --default-character-set=utf8mb4 -u mi_usuario -p campustech_hub < database/datos-prueba.sql
```

En PowerShell, abre el cliente con `mysql --default-character-set=utf8mb4 -u mi_usuario -p campustech_hub` y ejecuta esta instrucción en el indicador `mysql>`:

```sql
SOURCE database/datos-prueba.sql;
```

El script carga ocho talleres, dos por estado, y conserva los registros existentes al repetir la carga. Para demostrar el error 409 por taller lleno, usa **Demo: Introducción a Git**, que comienza con un cupo libre. Los usuarios y las inscripciones se crean durante la demostración.

## Cómo abrir el frontend

Abrir `frontend/index.html` con la extensión Live Server de VS Code (`http://127.0.0.1:5500`).
El backend debe estar encendido.

## Documentación de la API (Swagger)

Con el backend en marcha, la documentación interactiva queda en:

**http://localhost:8080/swagger-ui/index.html**

Desde ahí se pueden probar todos los endpoints sin herramientas externas. Para los que exigen
autenticación: ejecutar primero `POST /api/auth/login`, copiar el `token` de la respuesta y pegarlo
en el botón **Authorize** (esquema *Bearer JWT*).

### Endpoints principales

**Autenticación**

| Método y ruta | Acceso | Resultado |
|---|---|---|
| `POST /api/auth/login` | Público | `200` con el token JWT, el tipo `Bearer`, el correo, el nombre y el rol |

**Usuarios**

| Método y ruta | Rol | Resultado |
|---|---|---|
| `POST /api/users` | ADMIN | `201` con el usuario creado. No existe registro público |
| `GET /api/users?role=` | ADMIN | `200` con los usuarios, con filtro opcional por rol |
| `GET /api/users/me` | Autenticado | `200` con el perfil propio |
| `PATCH /api/users/me/password` | Autenticado | `204` sin cuerpo. Cambia la contraseña propia |
| `PATCH /api/users/{id}/active` | ADMIN | `200` con el usuario. Activa o desactiva la cuenta |

**Talleres**

| Método y ruta | Rol | Resultado |
|---|---|---|
| `POST /api/workshops` | ADMIN | `201` con el taller en estado `PROGRAMADO` |
| `GET /api/workshops?status=&category=&search=&page=&size=&sort=` | ADMIN y USER | `200` con un `PageResponse`: `content` (los talleres de la página con sus cupos), `page`, `size`, `totalElements` y `totalPages`. Todos los parámetros son opcionales |
| `GET /api/workshops/{id}` | ADMIN y USER | `200` con el detalle del taller |
| `PUT /api/workshops/{id}` | ADMIN | `200` con el taller actualizado |
| `PATCH /api/workshops/{id}/status` | ADMIN | `200` con el nuevo estado |

**Inscripciones**

| Método y ruta | Rol | Resultado |
|---|---|---|
| `POST /api/workshops/{workshopId}/enroll` | USER | `201` con la inscripción. Ocupa un cupo |
| `DELETE /api/workshops/{workshopId}/enroll` | USER | `204` sin cuerpo. Libera un cupo |
| `GET /api/enrollments/my` | USER | `200` con las inscripciones propias |
| `GET /api/workshops/{workshopId}/enrollments` | ADMIN | `200` con los asistentes del taller |
| `GET /api/workshops/{workshopId}/enrollments/export` | ADMIN | `200` con el archivo CSV |

### Códigos de respuesta

Todos los errores devuelven el mismo JSON (`timestamp`, `status`, `error`, `message`, `path`); los
de validación añaden `fieldErrors` con el detalle por campo.

| Código | Cuándo |
|---|---|
| `200` / `201` / `204` | Consulta o actualización correcta / recurso creado / operación sin contenido |
| `400` | Datos inválidos (Bean Validation) o JSON mal formado |
| `401` | Falta el token, está vencido o las credenciales del login son incorrectas |
| `403` | El rol no tiene permiso sobre esa ruta |
| `404` | El recurso no existe |
| `409` | Regla de negocio violada: correo duplicado, taller lleno, inscripción duplicada o transición de estado no permitida |
| `500` | Error inesperado, sin exponer la traza interna |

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

## Talleres

**Responsable del módulo:** Julieth. El módulo permite crear, editar y cambiar el estado de los talleres, y consultar el catálogo con filtros, búsqueda y paginación. También incluye el manejo global de errores de la API.

### Uso desde el navegador

- **ADMIN.** En **Talleres**, pulsa **Nuevo taller** para crear uno; nace en estado `PROGRAMADO` y sin cupos ocupados. **Editar** abre el mismo formulario con los datos cargados; si el servidor rechaza un campo, el mensaje aparece junto a ese campo. El selector **Cambiar estado…** solo ofrece las transiciones permitidas. Los talleres `FINALIZADO` o `CANCELADO` no muestran **Editar** ni el selector.
- **ADMIN y USER.** El catálogo muestra la categoría, el título, la descripción, la fecha, el mentor, los cupos totales, ocupados y disponibles, y el estado con su color. Arriba se filtra por estado y categoría, y se busca por título o mentor. Los botones **Anterior** y **Siguiente** muestran "Página X de Y", y al cambiar un filtro se vuelve a la primera página.

### Reglas de negocio

- **Estados.** `WorkshopStatus.canTransitionTo` solo permite `PROGRAMADO → EN_CURSO → FINALIZADO`, y pasar a `CANCELADO` desde `PROGRAMADO` o `EN_CURSO`. Cualquier otro cambio, incluido pasar al mismo estado, devuelve `409`. `FINALIZADO` y `CANCELADO` son estados finales.
- **Edición.** No se puede editar un taller `FINALIZADO` o `CANCELADO`, ni bajar `maxCapacity` por debajo de los cupos ya ocupados. Ambos casos devuelven `409`. La fecha debe ser futura (`@Future`); si no lo es, la respuesta es `400` con el detalle en `fieldErrors`.
- **Concurrencia.** Editar y cambiar el estado cargan el taller con `findByIdForUpdate` (bloqueo `PESSIMISTIC_WRITE`), el mismo método que usan las inscripciones. Así, una edición y una reserva sobre el mismo taller se ejecutan en orden. Las consultas no bloquean.
- **Base de datos.** La tabla `workshops` tiene un `CHECK` que exige `occupied_slots >= 0` y `occupied_slots <= max_capacity`, como segunda barrera además de las validaciones en Java.

### Paginación y búsqueda

Por defecto, `GET /api/workshops` devuelve la página `0` con `10` talleres, ordenados por `dateTime,asc`; el `id` desempata para que el orden sea estable.

| Parámetro | Valores válidos |
|---|---|
| `status` | `PROGRAMADO`, `EN_CURSO`, `FINALIZADO` o `CANCELADO` |
| `category` | Categoría exacta, sin distinguir mayúsculas. Vacía o con solo espacios equivale a no filtrar |
| `search` | Texto contenido en el título o en el nombre del mentor, sin distinguir mayúsculas. `%` y `_` se buscan como texto literal |
| `page` | `0` o mayor |
| `size` | De `1` a `50` |
| `sort` | `dateTime`, `title` o `category`, seguido de `,asc` o `,desc`; sin dirección se usa `asc` |

Un `page`, `size` o `sort` fuera de estos valores devuelve `400` con un mensaje que explica el valor aceptado, nunca `500`.

### Pruebas del módulo

- **`WorkshopServiceTest`** (JUnit 5 y Mockito, sin levantar Spring): crear deja el taller `PROGRAMADO` y sin cupos ocupados; un ID inexistente lanza `ResourceNotFoundException`; una transición prohibida y una capacidad menor que los cupos ocupados lanzan `BusinessRuleException` sin guardar nada; editar y cambiar el estado usan `findByIdForUpdate`; un orden no permitido se rechaza sin consultar la base.
- **`WorkshopControllerIntegracionTest`** (`@SpringBootTest` con MockMvc y H2, usando el login real): crear como ADMIN (`201`) y como USER (`403`), sin token (`401`), taller inexistente (`404`), datos inválidos (`400` con `fieldErrors`), filtros, edición y cambio de estado, transiciones permitidas y prohibidas, reglas de edición, paginación, búsqueda y parámetros de paginación inválidos (`400`). El mismo archivo incluye las pruebas de inscripciones de Juliana.
- **`WorkshopStatusTest`**: revisa las 16 combinaciones de origen y destino de la máquina de estados.
- **`GlobalExceptionHandlerTest`** (MockMvc standalone): el formato estándar de error y cada código del manejador global (`400`, `401`, `403`, `404`, `409` y `500` sin traza interna), y que respeta el `405` y el `415` de Spring.

Para correr solo estas pruebas, desde `backend/`:

```bash
mvn test -Dtest='WorkshopServiceTest,WorkshopControllerIntegracionTest,WorkshopStatusTest,GlobalExceptionHandlerTest'
```

## Inscripciones a talleres

**Responsable del módulo:** Juliana. El módulo permite reservar y liberar cupos, consultar inscripciones y descargar la lista de asistentes de un taller.

### Uso desde el navegador

- **USER.** En **Talleres**, elige un taller programado con cupos y pulsa **Inscribirme**. La reserva aparece en **Mis inscripciones**. Para liberar el cupo, pulsa **Cancelar inscripción** y confirma mientras el taller siga programado.
- **ADMIN.** En **Talleres**, pulsa **Ver asistentes**. El listado muestra el nombre, el correo y la fecha de inscripción. **Descargar CSV** guarda esos mismos campos en un archivo UTF-8 llamado `asistentes-{id}.csv`.

**Vista de un taller de prueba como ADMIN**

![Tarjeta del taller con los cupos disponibles y el botón Ver asistentes](docs/inscripciones/taller.png)

**Lista de asistentes del mismo taller**

![Lista de dos asistentes de prueba y botón Descargar CSV](docs/inscripciones/asistentes.png)

### Reglas de negocio

Reservar devuelve `409` si el taller está lleno, si ya existe la inscripción, si el taller no está
programado o si la persona ya tiene otro taller programado con la misma fecha y hora de inicio.
Cancelar también requiere que el taller esté programado. Un taller inexistente, o una inscripción
inexistente al cancelar, devuelven `404`.

### Pruebas del módulo

Desde `backend/`, ejecuta `mvn test` para correr la suite automatizada. La validación de la fase 4 registró 82 pruebas aprobadas. En las pruebas con MySQL 8.0.46, dos solicitudes simultáneas por el último cupo devolvieron un `201` y un `409`. Ocurrió lo mismo cuando una persona intentó reservar dos talleres a la misma hora. En ambos casos se comprobó que solo se guardó la inscripción aceptada.

En Chrome se descargó el CSV como ADMIN. Los nombres y correos coincidieron con los de la tabla y las fechas coincidieron con las devueltas por la API. El [registro de uso de IA](AI_USAGE.md) recoge los resultados de estas pruebas.

## Pruebas del proyecto

Desde `backend/`:

```bash
mvn clean test
```

La suite completa son **95 pruebas** (JUnit 5, Mockito, MockMvc y pruebas de integración con
`@SpringBootTest` sobre H2), sin fallos ni errores.

## Integrantes del equipo

| Integrante | Rama | Módulo |
|---|---|---|
| Jhoan Sebastián Buitrago Sandoval | `feat/sebastian` | Base del proyecto, configuración, seguridad con JWT y módulo de usuarios |
| Julieth Rojas | `feat/julieth` | Manejo global de excepciones y módulo de talleres |
| Juliana Cañizares | `feat/juliana` | Módulo de inscripciones y cupos, esquema de base de datos y diagrama ER |

Cada integrante trabajó en su propia rama e integró sus avances a `develop` mediante Pull Requests
revisados por otro miembro del equipo. La rama `main` contiene la versión estable e integrada.

## Uso de inteligencia artificial

El archivo [`AI_USAGE.md`](AI_USAGE.md) registra cronológicamente cada asistencia de IA empleada
durante el proyecto: la fecha, el integrante, el modelo o agente, un resumen del prompt, los archivos
intervenidos y la validación técnica que el equipo aplicó sobre ese código.


## commits del examen

![img.png](img.png)