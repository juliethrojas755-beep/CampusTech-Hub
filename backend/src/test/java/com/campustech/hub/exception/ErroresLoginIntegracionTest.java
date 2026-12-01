package com.campustech.hub.exception;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

// Con la aplicación completa: confirma que el manejador global atiende al login real de AuthController
@SpringBootTest
@AutoConfigureMockMvc
class ErroresLoginIntegracionTest {
    @Autowired
    private MockMvc mockMvc;

    @Test
    void loginConClaveIncorrecta_responde401ConElMensajeDeAuthService() throws Exception {
        mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"admin@pruebas.com\",\"password\":\"ClaveEquivocada1\"}"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.message").value("Correo o contraseña incorrectos"))
                .andExpect(jsonPath("$.path").value("/api/auth/login"));
    }

    @Test
    void loginSinCorreo_responde400ConErrorDelCampo() throws Exception {
        mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"\",\"password\":\"Clave12345\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("Hay datos inválidos en la solicitud"))
                .andExpect(jsonPath("$.fieldErrors.email").exists());
    }

    @Test
    void loginConJsonMalFormado_responde400() throws Exception {
        mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400));
    }
}
