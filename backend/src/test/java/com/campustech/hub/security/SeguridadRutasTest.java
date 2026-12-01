package com.campustech.hub.security;

import com.campustech.hub.model.Role;
import com.campustech.hub.model.User;
import com.campustech.hub.repository.UserRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.web.servlet.MockMvc;

import java.util.UUID;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Prueba la cadena de seguridad completa (filtro JWT + reglas por rol) contra una base H2 en memoria.
 */
@SpringBootTest
@AutoConfigureMockMvc
class SeguridadRutasTest {

    private static final String JSON_USUARIO_NUEVO = """
            {"name":"Nuevo","email":"%s","password":"Clave12345","role":"USER"}
            """;

    @Autowired
    private MockMvc mockMvc;
    @Autowired
    private JwtService jwtService;
    @Autowired
    private UserRepository userRepository;
    @Autowired
    private PasswordEncoder passwordEncoder;

    @Test
    void loginConCredencialesDelAdminInicial_devuelveTokenBearer() throws Exception {
        mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"admin@pruebas.com\",\"password\":\"ClavePruebas123\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.type").value("Bearer"))
                .andExpect(jsonPath("$.role").value("ADMIN"))
                .andExpect(jsonPath("$.token").isNotEmpty());
    }

    @Test
    void peticionSinToken_responde401ConFormatoDeError() throws Exception {
        mockMvc.perform(get("/api/users"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.status").value(401))
                .andExpect(jsonPath("$.error").value("Unauthorized"))
                .andExpect(jsonPath("$.path").value("/api/users"))
                .andExpect(jsonPath("$.timestamp").isNotEmpty());
    }

    @Test
    void tokenInvalido_responde401() throws Exception {
        mockMvc.perform(get("/api/users/me").header("Authorization", "Bearer token.falso.invalido"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void usuarioConRolUser_noPuedeCrearUsuarios_responde403() throws Exception {
        String token = tokenDeUsuarioNuevo(Role.USER, true);

        mockMvc.perform(post("/api/users")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(JSON_USUARIO_NUEVO.formatted(correoUnico())))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.status").value(403))
                .andExpect(jsonPath("$.message").value("No tienes permisos para realizar esta acción"));
    }

    @Test
    void adminCreaUsuario_responde201SinExponerLaContrasena() throws Exception {
        String token = tokenDeUsuarioNuevo(Role.ADMIN, true);

        mockMvc.perform(post("/api/users")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(JSON_USUARIO_NUEVO.formatted(correoUnico())))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.role").value("USER"))
                .andExpect(jsonPath("$.active").value(true))
                .andExpect(jsonPath("$.password").doesNotExist());
    }

    @Test
    void cuentaDesactivada_pierdeElAccesoAunqueSuTokenSigaVigente() throws Exception {
        String token = tokenDeUsuarioNuevo(Role.USER, false);

        mockMvc.perform(get("/api/users/me").header("Authorization", "Bearer " + token))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void usuarioAutenticado_puedeVerSuPerfil() throws Exception {
        String token = tokenDeUsuarioNuevo(Role.USER, true);

        mockMvc.perform(get("/api/users/me").header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.role").value("USER"));
    }

    @Test
    void usuarioConRolUser_noPuedeCambiarEstadoDeCuentas_responde403() throws Exception {
        String token = tokenDeUsuarioNuevo(Role.USER, true);

        mockMvc.perform(patch("/api/users/1/active")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"active\":false}"))
                .andExpect(status().isForbidden());
    }

    @Test
    void rutaNoListada_quedaProhibidaAunParaElAdmin() throws Exception {
        String token = tokenDeUsuarioNuevo(Role.ADMIN, true);

        mockMvc.perform(get("/api/ruta-que-no-existe").header("Authorization", "Bearer " + token))
                .andExpect(status().isForbidden());
    }

    // ---------- Apoyo ----------

    private String tokenDeUsuarioNuevo(Role rol, boolean activo) {
        User usuario = new User("Usuario de prueba", correoUnico(), passwordEncoder.encode("Clave12345"), rol);
        if (!activo) {
            usuario.desactivar();
        }
        userRepository.save(usuario);
        return jwtService.generarToken(usuario.getEmail(), rol);
    }

    private String correoUnico() {
        return UUID.randomUUID() + "@pruebas.com";
    }
}
