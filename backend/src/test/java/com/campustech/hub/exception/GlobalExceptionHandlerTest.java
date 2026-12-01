package com.campustech.hub.exception;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.MediaType;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

// Standalone: prueba solo el manejador con un controlador de mentira, sin depender de SecurityConfig ni de la base
class GlobalExceptionHandlerTest {
    private MockMvc mockMvc;

    record DatosPrueba(@NotBlank(message = "El título es obligatorio") String title,
                       @Min(value = 1, message = "La capacidad debe ser al menos 1") Integer maxCapacity) {
    }

    @RestController
    static class ControladorDePrueba {
        @GetMapping("/prueba/no-encontrado")
        void noEncontrado() {
            throw new ResourceNotFoundException("No existe un taller con ID 7");
        }

        @GetMapping("/prueba/lleno")
        void lleno() {
            throw new WorkshopFullException();
        }

        @GetMapping("/prueba/integridad")
        void integridad() {
            throw new DataIntegrityViolationException("Duplicate entry for key 'uk_workshops_title'");
        }

        @PostMapping("/prueba/validar")
        void validar(@Valid @RequestBody DatosPrueba datos) {
        }

        @GetMapping("/prueba/tipo/{id}")
        void tipo(@PathVariable Long id) {
        }

        @GetMapping("/prueba/parametro")
        void parametro(@RequestParam String role) {
        }

        @GetMapping("/prueba/credenciales")
        void credenciales() {
            throw new BadCredentialsException("Correo o contraseña incorrectos");
        }

        @GetMapping("/prueba/prohibido")
        void prohibido() {
            throw new AccessDeniedException("Access Denied");
        }

        @GetMapping("/prueba/inesperado")
        void inesperado() {
            throw new IllegalStateException("detalle interno que no debe salir");
        }
    }

    @BeforeEach
    void configurar() {
        mockMvc = MockMvcBuilders.standaloneSetup(new ControladorDePrueba())
                .setControllerAdvice(new GlobalExceptionHandler())
                .build();
    }

    @Test
    void recursoNoEncontrado_responde404ConFormatoEstandar() throws Exception {
        mockMvc.perform(get("/prueba/no-encontrado"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value(404))
                .andExpect(jsonPath("$.error").value("Not Found"))
                .andExpect(jsonPath("$.message").value("No existe un taller con ID 7"))
                .andExpect(jsonPath("$.path").value("/prueba/no-encontrado"))
                .andExpect(jsonPath("$.timestamp").isNotEmpty())
                .andExpect(jsonPath("$.fieldErrors").doesNotExist());
    }

    @Test
    void excepcionHijaDeReglaDeNegocio_responde409() throws Exception {
        mockMvc.perform(get("/prueba/lleno"))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.message").value("El taller no tiene cupos disponibles"));
    }

    @Test
    void integridadDeDatos_responde409SinDetalleDeLaBase() throws Exception {
        mockMvc.perform(get("/prueba/integridad"))
                .andExpect(status().isConflict())
                .andExpect(content().string(not(containsString("uk_workshops_title"))));
    }

    @Test
    void validacion_responde400ConErroresPorCampo() throws Exception {
        mockMvc.perform(post("/prueba/validar")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"title\":\"  \",\"maxCapacity\":0}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("Hay datos inválidos en la solicitud"))
                .andExpect(jsonPath("$.fieldErrors.title").value("El título es obligatorio"))
                .andExpect(jsonPath("$.fieldErrors.maxCapacity").value("La capacidad debe ser al menos 1"));
    }

    @Test
    void jsonMalFormado_responde400() throws Exception {
        mockMvc.perform(post("/prueba/validar")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"title\":"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fieldErrors").doesNotExist());
    }

    @Test
    void tipoIncorrectoEnRuta_responde400ConNombreDelParametro() throws Exception {
        mockMvc.perform(get("/prueba/tipo/abc"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("El parámetro 'id' tiene un valor inválido"));
    }

    @Test
    void parametroFaltante_responde400ConNombreDelParametro() throws Exception {
        mockMvc.perform(get("/prueba/parametro"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("Falta el parámetro obligatorio 'role'"));
    }

    @Test
    void credencialesInvalidas_responde401ConSuPropioMensaje() throws Exception {
        mockMvc.perform(get("/prueba/credenciales"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.message").value("Correo o contraseña incorrectos"));
    }

    @Test
    void accesoDenegado_responde403EnEspanol() throws Exception {
        mockMvc.perform(get("/prueba/prohibido"))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.message").value("No tienes permisos para realizar esta acción"));
    }

    @Test
    void errorInesperado_responde500SinDetalleNiStackTrace() throws Exception {
        mockMvc.perform(get("/prueba/inesperado"))
                .andExpect(status().isInternalServerError())
                .andExpect(jsonPath("$.message").value("Ocurrió un error inesperado. Intenta de nuevo más tarde"))
                .andExpect(content().string(not(containsString("detalle interno"))))
                .andExpect(content().string(not(containsString("IllegalStateException"))));
    }

    @Test
    void metodoNoPermitido_respetaEl405EnVezDe500() throws Exception {
        mockMvc.perform(delete("/prueba/lleno"))
                .andExpect(status().isMethodNotAllowed())
                .andExpect(jsonPath("$.status").value(405));
    }

    @Test
    void tipoDeContenidoNoSoportado_respetaEl415() throws Exception {
        mockMvc.perform(post("/prueba/validar")
                        .contentType(MediaType.TEXT_PLAIN)
                        .content("hola"))
                .andExpect(status().isUnsupportedMediaType());
    }
}
