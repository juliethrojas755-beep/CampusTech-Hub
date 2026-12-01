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

## Cómo abrir el frontend

Abrir `frontend/index.html` con la extensión Live Server de VS Code (`http://127.0.0.1:5500`).
