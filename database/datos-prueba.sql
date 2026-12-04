-- MySQL 8. Ejecutar después de schema.sql, con campustech_hub seleccionado.
-- Para demostrar el 409 por taller lleno, dos usuarios deben intentar
-- inscribirse en «Demo: Introducción a Git», que empieza con un único cupo.
-- Una segunda carga conserva los talleres existentes y sus cupos ocupados.
INSERT INTO workshops (
    title, description, mentor_name, category, date_time,
    max_capacity, occupied_slots, status, created_at, updated_at
)
WITH demo (titulo, descripcion, mentor, categoria, dias, capacidad, estado) AS (
    SELECT 'Demo: Introducción a Git', 'Practica commits y ramas en un repositorio local.',
           'Ana Ríos', 'Herramientas', 1, 1, 'PROGRAMADO'
    UNION ALL SELECT 'Demo: Consultas con MySQL', 'Combina tablas y agrupa resultados.',
           'Luis Mora', 'Bases de datos', 2, 12, 'PROGRAMADO'
    UNION ALL SELECT 'Demo: API con Spring Boot', 'Construye un controlador REST.',
           'Sara León', 'Backend', 3, 15, 'EN_CURSO'
    UNION ALL SELECT 'Demo: Formularios accesibles', 'Diseña formularios con etiquetas y mensajes de error.',
           'Pablo Vega', 'Frontend', 4, 10, 'EN_CURSO'
    UNION ALL SELECT 'Demo: Pruebas con JUnit', 'Escribe pruebas unitarias para un servicio.',
           'Ana Ríos', 'Pruebas', 5, 16, 'FINALIZADO'
    UNION ALL SELECT 'Demo: Modelado relacional', 'Relaciona entidades mediante claves foráneas.',
           'Luis Mora', 'Bases de datos', 6, 14, 'FINALIZADO'
    UNION ALL SELECT 'Demo: Catálogo con JavaScript', 'Filtra y pagina un catálogo de talleres.',
           'Pablo Vega', 'Frontend', 7, 18, 'CANCELADO'
    UNION ALL SELECT 'Demo: Documentación con OpenAPI', 'Describe los recursos y respuestas de una API.',
           'Sara León', 'Backend', 8, 12, 'CANCELADO'
)
SELECT titulo, descripcion, mentor, categoria,
       TIMESTAMP(CURRENT_DATE + INTERVAL dias DAY, '10:00:00'),
       capacidad, 0, estado, NOW(6), NOW(6)
FROM demo
WHERE NOT EXISTS (SELECT 1 FROM workshops w WHERE w.title = demo.titulo);
