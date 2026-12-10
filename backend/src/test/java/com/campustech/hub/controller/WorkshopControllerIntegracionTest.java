package com.campustech.hub.controller;

import com.campustech.hub.model.Workshop;
import com.campustech.hub.repository.WorkshopRepository;
import com.jayway.jsonpath.JsonPath;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;

import java.time.LocalDateTime;
import java.util.UUID;
import java.util.List;
import java.util.concurrent.CyclicBarrier;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;

import static org.hamcrest.Matchers.contains;
import static org.hamcrest.Matchers.containsInAnyOrder;
import static org.hamcrest.Matchers.hasSize;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

// Prueba de punta a punta: SecurityConfig real, login real para el token y H2 en memoria
@SpringBootTest
@AutoConfigureMockMvc
class WorkshopControllerIntegracionTest {
    private static final String JSON_TALLER = """
            {"title":"%s","description":"Taller práctico","mentorName":"Ana Pérez",
             "category":"%s","dateTime":"%s","maxCapacity":%d}
            """;

    @Autowired
    private MockMvc mockMvc;
    @Autowired
    private WorkshopRepository workshopRepository;

    private String tokenAdmin;

    @BeforeEach
    void iniciarSesionComoAdmin() throws Exception {
        tokenAdmin = iniciarSesion("admin@pruebas.com", "ClavePruebas123");
    }

    @Test
    void materialesDeApoyo_validanPermisosDatosYEstadoDelTaller() throws Exception {
        long programado = idDe(crearTaller(tokenAdmin, "Taller con material", categoriaUnica(), 5, 10));
        long cancelado = idDe(crearTaller(tokenAdmin, "Taller cancelado", categoriaUnica(), 5, 10));
        cambiarEstado(cancelado, "CANCELADO").andExpect(status().isOk());

        String ruta = "/api/workshops/{workshopId}/resources";
        String admin = "Bearer " + tokenAdmin;
        String usuario = "Bearer " + tokenDeUsuarioNuevo();
        String enlace = "https://example.com/guia.pdf";
        String recurso = """
                {"title":"Guía","resourceUrl":"%s"}
                """.formatted(enlace);

        mockMvc.perform(get(ruta, programado)).andExpect(status().isUnauthorized());
        mockMvc.perform(get(ruta, programado).header("Authorization", admin))
                .andExpect(status().isOk()).andExpect(jsonPath("$", hasSize(0)));
        mockMvc.perform(get(ruta, Long.MAX_VALUE).header("Authorization", usuario))
                .andExpect(status().isNotFound());

        mockMvc.perform(post(ruta, programado).header("Authorization", admin)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"title":"","resourceUrl":""}
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fieldErrors.title").value("El título es obligatorio"))
                .andExpect(jsonPath("$.fieldErrors.resourceUrl").value("La URL es obligatoria"));
        mockMvc.perform(post(ruta, Long.MAX_VALUE).header("Authorization", admin)
                        .contentType(MediaType.APPLICATION_JSON).content(recurso))
                .andExpect(status().isNotFound());
        mockMvc.perform(post(ruta, cancelado).header("Authorization", admin)
                        .contentType(MediaType.APPLICATION_JSON).content(recurso))
                .andExpect(status().isConflict());
        mockMvc.perform(post(ruta, programado).header("Authorization", usuario)
                        .contentType(MediaType.APPLICATION_JSON).content(recurso))
                .andExpect(status().isForbidden());

        mockMvc.perform(post(ruta, programado).header("Authorization", admin)
                        .contentType(MediaType.APPLICATION_JSON).content(recurso))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").isNumber())
                .andExpect(jsonPath("$.workshopId").value(programado))
                .andExpect(jsonPath("$.resourceUrl").value(enlace));
        mockMvc.perform(get(ruta, programado).header("Authorization", usuario))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].title").value("Guía"));
        mockMvc.perform(get(ruta, cancelado).header("Authorization", usuario))
                .andExpect(status().isOk()).andExpect(jsonPath("$", hasSize(0)));
    }

    @Test
    void swaggerPublicaLasOperacionesDeMaterialDeApoyo() throws Exception {
        String ruta = "$.paths['/api/workshops/{workshopId}/resources']";
        mockMvc.perform(get("/swagger-ui.html")).andExpect(status().is3xxRedirection());
        mockMvc.perform(get("/v3/api-docs"))
                .andExpect(status().isOk())
                .andExpect(jsonPath(ruta + ".post.summary").value("Agregar material de apoyo a un taller"))
                .andExpect(jsonPath(ruta + ".get.summary").value("Listar materiales de un taller"));
    }


    @Test
    void adminCreaTaller_responde201ProgramadoYConTodosLosCuposLibres() throws Exception {
        crearTaller(tokenAdmin, "Spring Boot", categoriaUnica(), 5, 30)
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").isNumber())
                .andExpect(jsonPath("$.title").value("Spring Boot"))
                .andExpect(jsonPath("$.status").value("PROGRAMADO"))
                .andExpect(jsonPath("$.occupiedSlots").value(0))
                .andExpect(jsonPath("$.availableSlots").value(30));
    }

    @Test
    void usuarioConRolUser_noPuedeCrearTalleres_responde403() throws Exception {
        crearTaller(tokenDeUsuarioNuevo(), "Intento", categoriaUnica(), 5, 10)
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.status").value(403));
    }

    @Test
    void sinToken_responde401() throws Exception {
        mockMvc.perform(get("/api/workshops"))
                .andExpect(status().isUnauthorized());
        mockMvc.perform(post("/api/workshops")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(JSON_TALLER.formatted("Sin token", "x", fechaFutura(5), 10)))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void tallerInexistente_responde404ConErrorResponse() throws Exception {
        mockMvc.perform(get("/api/workshops/999999").header("Authorization", "Bearer " + tokenAdmin))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value(404))
                .andExpect(jsonPath("$.error").value("Not Found"))
                .andExpect(jsonPath("$.message").value("No existe un taller con ID 999999"))
                .andExpect(jsonPath("$.path").value("/api/workshops/999999"))
                .andExpect(jsonPath("$.timestamp").isNotEmpty());
    }

    @Test
    void datosInvalidos_responde400ConErroresPorCampo() throws Exception {
        String invalido = """
                {"title":"","description":"Taller","mentorName":"Ana","category":"Backend",
                 "dateTime":"2020-01-01T10:00:00","maxCapacity":0}
                """;

        mockMvc.perform(post("/api/workshops")
                        .header("Authorization", "Bearer " + tokenAdmin)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(invalido))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fieldErrors.title").value("El título es obligatorio"))
                .andExpect(jsonPath("$.fieldErrors.dateTime").value("La fecha del taller debe ser futura"))
                .andExpect(jsonPath("$.fieldErrors.maxCapacity").value("La capacidad máxima debe ser al menos 1"));
    }

    @Test
    void filtrosPorEstadoYCategoria_devuelvenSoloLosQueCoincidenOrdenadosPorFecha() throws Exception {
        String categoria = categoriaUnica();
        crearTaller(tokenAdmin, "Tercero", categoria, 30, 10);
        crearTaller(tokenAdmin, "Primero", categoria, 10, 10);
        long enCurso = idDe(crearTaller(tokenAdmin, "Segundo", categoria, 20, 10));
        cambiarEstado(enCurso, "EN_CURSO").andExpect(status().isOk());

        String tokenUsuario = tokenDeUsuarioNuevo();
        mockMvc.perform(get("/api/workshops")
                        .param("category", categoria.toUpperCase())
                        .header("Authorization", "Bearer " + tokenUsuario))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[*].title", contains("Primero", "Segundo", "Tercero")));

        mockMvc.perform(get("/api/workshops")
                        .param("status", "EN_CURSO")
                        .param("category", categoria)
                        .header("Authorization", "Bearer " + tokenUsuario))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content", hasSize(1)))
                .andExpect(jsonPath("$.content[0].title").value("Segundo"));

        // Categoría en blanco = sin filtro de categoría: solo aplica el de estado
        mockMvc.perform(get("/api/workshops")
                        .param("status", "PROGRAMADO")
                        .param("category", "  ")
                        .param("size", "50")
                        .header("Authorization", "Bearer " + tokenUsuario))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[?(@.category == '" + categoria + "')].title",
                        containsInAnyOrder("Primero", "Tercero")));
    }

    @Test
    void adminEditaTaller_responde200ConLosDatosNuevos() throws Exception {
        long id = idDe(crearTaller(tokenAdmin, "Título viejo", categoriaUnica(), 5, 20));

        mockMvc.perform(put("/api/workshops/" + id)
                        .header("Authorization", "Bearer " + tokenAdmin)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(JSON_TALLER.formatted("  Título nuevo ", "Datos", fechaFutura(8), 40)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.title").value("Título nuevo"))
                .andExpect(jsonPath("$.maxCapacity").value(40))
                .andExpect(jsonPath("$.availableSlots").value(40));
    }

    @Test
    void adminCambiaEstado_responde200() throws Exception {
        long id = idDe(crearTaller(tokenAdmin, "Por iniciar", categoriaUnica(), 5, 20));

        cambiarEstado(id, "EN_CURSO")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("EN_CURSO"));
    }

    @Test
    void transicionPermitida_responde200YProhibida_responde409() throws Exception {
        long id = idDe(crearTaller(tokenAdmin, "Ciclo completo", categoriaUnica(), 5, 20));

        cambiarEstado(id, "FINALIZADO")
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.message").value("No se puede cambiar un taller de PROGRAMADO a FINALIZADO"));
        cambiarEstado(id, "EN_CURSO").andExpect(status().isOk());
        cambiarEstado(id, "FINALIZADO")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("FINALIZADO"));
        cambiarEstado(id, "PROGRAMADO")
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.message").value("No se puede cambiar un taller de FINALIZADO a PROGRAMADO"));
    }

    @Test
    void cambiarAlMismoEstado_responde409() throws Exception {
        long id = idDe(crearTaller(tokenAdmin, "Sin cambios", categoriaUnica(), 5, 20));

        cambiarEstado(id, "PROGRAMADO").andExpect(status().isConflict());
    }

    @Test
    void editarTallerFinalizadoOCancelado_responde409() throws Exception {
        long finalizado = idDe(crearTaller(tokenAdmin, "Ya terminó", categoriaUnica(), 5, 20));
        cambiarEstado(finalizado, "EN_CURSO");
        cambiarEstado(finalizado, "FINALIZADO");
        long cancelado = idDe(crearTaller(tokenAdmin, "No se dictó", categoriaUnica(), 5, 20));
        cambiarEstado(cancelado, "CANCELADO");

        editarTaller(finalizado, 20)
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.message").value("No se puede editar un taller FINALIZADO"));
        editarTaller(cancelado, 20)
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.message").value("No se puede editar un taller CANCELADO"));
    }

    @Test
    void capacidadMenorQueLosCuposOcupados_responde409YNo500() throws Exception {
        long id = idDe(crearTaller(tokenAdmin, "Con inscritos", categoriaUnica(), 5, 10));
        // Aún no existe el endpoint de inscripciones: se ocupan cupos directamente con la entidad
        Workshop taller = workshopRepository.findById(id).orElseThrow();
        taller.ocuparCupo();
        taller.ocuparCupo();
        taller.ocuparCupo();
        workshopRepository.save(taller);

        editarTaller(id, 2)
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.message")
                        .value("La capacidad máxima no puede ser menor que los 3 cupos ocupados"));
        editarTaller(id, 3)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.occupiedSlots").value(3))
                .andExpect(jsonPath("$.availableSlots").value(0));
    }

    @Test
    void choqueDeHorarioYExportacionDeAsistentes() throws Exception {
        LocalDateTime hora = LocalDateTime.now().plusDays(7).withNano(0);
        long primero = workshopRepository.save(new Workshop("Java", "QA", "Ana", "QA", hora, 1)).getId();
        long segundo = workshopRepository.save(new Workshop("SQL", "QA", "Ana", "QA", hora, 1)).getId();
        String usuario = "Bearer " + tokenDeUsuarioNuevo();
        String exportar = "/api/workshops/" + primero + "/enrollments/export";
        mockMvc.perform(post("/api/workshops/{id}/enroll", primero).header("Authorization", usuario))
                .andExpect(status().isCreated());
        mockMvc.perform(post("/api/workshops/{id}/enroll", segundo).header("Authorization", usuario))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.message").value("Ya tienes otro taller programado en ese horario"));
        mockMvc.perform(get(exportar)).andExpect(status().isUnauthorized());
        mockMvc.perform(get(exportar).header("Authorization", usuario)).andExpect(status().isForbidden());
        var csv = mockMvc.perform(get(exportar).header("Authorization", "Bearer " + tokenAdmin))
                .andExpect(status().isOk()).andReturn().getResponse();
        org.junit.jupiter.api.Assertions.assertEquals("attachment; filename=\"asistentes-" + primero + ".csv\"",
                csv.getHeader("Content-Disposition"));
        org.junit.jupiter.api.Assertions.assertTrue(csv.getContentAsString().startsWith(
                "nombre,email,fecha de inscripción\r\n\"Estudiante\","));
        cambiarEstado(primero, "EN_CURSO").andExpect(status().isOk());
        mockMvc.perform(post("/api/workshops/{id}/enroll", segundo).header("Authorization", usuario))
                .andExpect(status().isCreated());
    }

    @ParameterizedTest
    @ValueSource(strings = {"EN_CURSO", "FINALIZADO", "CANCELADO"})
    void cancelarFueraDeProgramado_responde409YConservaReservaYCupo(String estado) throws Exception {
        long id = idDe(crearTaller(tokenAdmin, "Reserva vigente", categoriaUnica(), 5, 2)
                .andExpect(status().isCreated()));
        String usuario = "Bearer " + tokenDeUsuarioNuevo();
        String ruta = "/api/workshops/{id}/enroll";
        long inscripcion = idDe(mockMvc.perform(post(ruta, id).header("Authorization", usuario))
                .andExpect(status().isCreated()));

        if ("FINALIZADO".equals(estado)) {
            cambiarEstado(id, "EN_CURSO").andExpect(status().isOk());
        }
        cambiarEstado(id, estado).andExpect(status().isOk())
                .andExpect(jsonPath("$.occupiedSlots").value(1))
                .andExpect(jsonPath("$.availableSlots").value(1));

        mockMvc.perform(delete(ruta, id).header("Authorization", usuario))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.message").value("El taller debe estar en estado PROGRAMADO"));
        mockMvc.perform(get("/api/workshops/{id}", id).header("Authorization", usuario))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value(estado))
                .andExpect(jsonPath("$.occupiedSlots").value(1))
                .andExpect(jsonPath("$.availableSlots").value(1));
        mockMvc.perform(get("/api/enrollments/my").header("Authorization", usuario))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].id").value(inscripcion));
    }

    @Test
    void dosUsuariosCompitenPorElUltimoCupo() throws Exception {
        long id = idDe(crearTaller(tokenAdmin, "Último cupo", categoriaUnica(), 8, 1));
        comprobarReservasSimultaneas(id, tokenDeUsuarioNuevo(), id, tokenDeUsuarioNuevo());
        org.junit.jupiter.api.Assertions.assertEquals(0, workshopRepository.findById(id).orElseThrow().getAvailableSlots());
    }

    @Test
    void mismoUsuarioSolicitaDosTalleresSimultaneos() throws Exception {
        LocalDateTime hora = LocalDateTime.now().plusDays(9).withNano(0);
        long a = workshopRepository.save(new Workshop("A", "QA", "Ana", "QA", hora, 1)).getId();
        long b = workshopRepository.save(new Workshop("B", "QA", "Ana", "QA", hora, 1)).getId();
        String token = tokenDeUsuarioNuevo();
        comprobarReservasSimultaneas(a, token, b, token);
        int disponibles = workshopRepository.findById(a).orElseThrow().getAvailableSlots()
                + workshopRepository.findById(b).orElseThrow().getAvailableSlots();
        org.junit.jupiter.api.Assertions.assertEquals(1, disponibles);
    }

    private void comprobarReservasSimultaneas(long a, String tokenA, long b, String tokenB) throws Exception {
        var inicio = new CyclicBarrier(2);
        try (var executor = Executors.newFixedThreadPool(2)) {
            var primera = executor.submit(() -> reservarAlMismoTiempo(inicio, a, tokenA));
            var segunda = executor.submit(() -> reservarAlMismoTiempo(inicio, b, tokenB));
            var estados = List.of(primera.get(15, TimeUnit.SECONDS), segunda.get(15, TimeUnit.SECONDS));
            org.junit.jupiter.api.Assertions.assertEquals(List.of(201, 409), estados.stream().sorted().toList());
        }
    }

    private int reservarAlMismoTiempo(CyclicBarrier inicio, long id, String token) throws Exception {
        inicio.await(10, TimeUnit.SECONDS);
        return mockMvc.perform(post("/api/workshops/{id}/enroll", id).header("Authorization", "Bearer " + token))
                .andReturn().getResponse().getStatus();
    }

    private ResultActions editarTaller(long id, int capacidad) throws Exception {
        return mockMvc.perform(put("/api/workshops/" + id)
                .header("Authorization", "Bearer " + tokenAdmin)
                .contentType(MediaType.APPLICATION_JSON)
                .content(JSON_TALLER.formatted("Editado", "Backend", fechaFutura(9), capacidad)));
    }

    @Test
    void paginacion_devuelveLaPaginaPedidaConLosTotales() throws Exception {
        String categoria = categoriaUnica();
        for (int dia = 1; dia <= 5; dia++) {
            crearTaller(tokenAdmin, "Sesión " + dia, categoria, dia, 10);
        }

        mockMvc.perform(get("/api/workshops")
                        .param("category", categoria)
                        .param("page", "1")
                        .param("size", "2")
                        .header("Authorization", "Bearer " + tokenAdmin))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[*].title", contains("Sesión 3", "Sesión 4")))
                .andExpect(jsonPath("$.page").value(1))
                .andExpect(jsonPath("$.size").value(2))
                .andExpect(jsonPath("$.totalElements").value(5))
                .andExpect(jsonPath("$.totalPages").value(3))
                .andExpect(jsonPath("$.pageable").doesNotExist());

        mockMvc.perform(get("/api/workshops")
                        .param("category", categoria)
                        .param("sort", "title,desc")
                        .param("size", "2")
                        .header("Authorization", "Bearer " + tokenAdmin))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[*].title", contains("Sesión 5", "Sesión 4")));
    }

    @Test
    void busqueda_encuentraPorTituloOMentorSinDistinguirMayusculas() throws Exception {
        String categoria = categoriaUnica();
        crearTaller(tokenAdmin, "Introducción a Docker", categoria, 3, 10);
        crearTaller(tokenAdmin, "Bases de datos", categoria, 4, 10);
        crearTaller(tokenAdmin, "100% práctico", categoria, 5, 10);

        mockMvc.perform(get("/api/workshops")
                        .param("category", categoria)
                        .param("search", "DOCKER")
                        .header("Authorization", "Bearer " + tokenAdmin))
                .andExpect(jsonPath("$.content[*].title", contains("Introducción a Docker")));

        // Todos tienen la mentora "Ana Pérez": buscar por mentor los devuelve todos
        mockMvc.perform(get("/api/workshops")
                        .param("category", categoria)
                        .param("search", "ana pér")
                        .header("Authorization", "Bearer " + tokenAdmin))
                .andExpect(jsonPath("$.totalElements").value(3));

        // El % se busca como texto literal, no como comodín de LIKE
        mockMvc.perform(get("/api/workshops")
                        .param("category", categoria)
                        .param("search", "%")
                        .header("Authorization", "Bearer " + tokenAdmin))
                .andExpect(jsonPath("$.content[*].title", contains("100% práctico")));
    }

    @Test
    void parametrosDePaginacionInvalidos_responden400ConMensajeClaro() throws Exception {
        mockMvc.perform(get("/api/workshops").param("sort", "password,asc")
                        .header("Authorization", "Bearer " + tokenAdmin))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value(
                        "Orden inválido: usa dateTime, title o category, seguido de asc o desc (por ejemplo dateTime,asc)"));
        mockMvc.perform(get("/api/workshops").param("sort", "title,arriba")
                        .header("Authorization", "Bearer " + tokenAdmin))
                .andExpect(status().isBadRequest());
        mockMvc.perform(get("/api/workshops").param("size", "51")
                        .header("Authorization", "Bearer " + tokenAdmin))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("El tamaño de página debe estar entre 1 y 50"));
        mockMvc.perform(get("/api/workshops").param("page", "-1")
                        .header("Authorization", "Bearer " + tokenAdmin))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("El número de página no puede ser negativo"));
    }

    private ResultActions crearTaller(String token, String titulo, String categoria, int diasDesdeHoy,
                                      int capacidad) throws Exception {
        return mockMvc.perform(post("/api/workshops")
                .header("Authorization", "Bearer " + token)
                .contentType(MediaType.APPLICATION_JSON)
                .content(JSON_TALLER.formatted(titulo, categoria, fechaFutura(diasDesdeHoy), capacidad)));
    }

    private ResultActions cambiarEstado(long id, String estado) throws Exception {
        return mockMvc.perform(patch("/api/workshops/" + id + "/status")
                .header("Authorization", "Bearer " + tokenAdmin)
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"status\":\"" + estado + "\"}"));
    }

    private long idDe(ResultActions creacion) throws Exception {
        Number id = JsonPath.read(creacion.andReturn().getResponse().getContentAsString(), "$.id");
        return id.longValue();
    }

    private String iniciarSesion(String email, String password) throws Exception {
        String respuesta = mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"" + email + "\",\"password\":\"" + password + "\"}"))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        return JsonPath.read(respuesta, "$.token");
    }

    // El ADMIN crea la cuenta por la API y luego esa cuenta inicia sesión: el mismo camino que en producción
    private String tokenDeUsuarioNuevo() throws Exception {
        String email = UUID.randomUUID() + "@pruebas.com";
        mockMvc.perform(post("/api/users")
                        .header("Authorization", "Bearer " + tokenAdmin)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"name":"Estudiante","email":"%s","password":"Clave12345","role":"USER"}
                                """.formatted(email)))
                .andExpect(status().isCreated());
        return iniciarSesion(email, "Clave12345");
    }

    // Categoría distinta en cada prueba: la base H2 se comparte entre pruebas y así los filtros no se cruzan
    private String categoriaUnica() {
        return "cat-" + UUID.randomUUID().toString().substring(0, 8);
    }

    private String fechaFutura(int dias) {
        return LocalDateTime.now().plusDays(dias).withNano(0).toString();
    }
}
