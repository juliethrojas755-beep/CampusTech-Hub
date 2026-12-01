package com.campustech.hub.security;

import com.campustech.hub.model.Role;
import io.jsonwebtoken.security.WeakKeyException;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class JwtServiceTest {

    private static final String SECRETO = "secreto-de-pruebas-con-mas-de-32-caracteres-ok";
    private static final long UNA_HORA = 3_600_000L;

    private final JwtService jwtService = new JwtService(SECRETO, UNA_HORA);

    @Test
    void tokenValido_sePuedeValidarYDevuelveElCorreo() {
        String token = jwtService.generarToken("ana@campustech.com", Role.USER);

        assertThat(jwtService.esTokenValido(token)).isTrue();
        assertThat(jwtService.extraerEmail(token)).isEqualTo("ana@campustech.com");
        assertThat(jwtService.extraerRol(token)).isEqualTo(Role.USER);
    }

    @Test
    void tokenAlterado_noEsValido() {
        String tokenUser = jwtService.generarToken("ana@campustech.com", Role.USER);
        String tokenAdmin = jwtService.generarToken("ana@campustech.com", Role.ADMIN);

        // Se cambia el contenido (rol) conservando la firma original: la firma ya no coincide
        String[] partesUser = tokenUser.split("[.]");
        String[] partesAdmin = tokenAdmin.split("[.]");
        String falsificado = partesUser[0] + "." + partesAdmin[1] + "." + partesUser[2];

        assertThat(jwtService.esTokenValido(falsificado)).isFalse();
    }

    @Test
    void tokenFirmadoConOtroSecreto_noEsValido() {
        JwtService otroServicio = new JwtService("otro-secreto-distinto-con-mas-de-32-caracteres", UNA_HORA);
        String tokenAjeno = otroServicio.generarToken("ana@campustech.com", Role.ADMIN);

        assertThat(jwtService.esTokenValido(tokenAjeno)).isFalse();
    }

    @Test
    void tokenVencido_noEsValido() {
        // Expiración negativa: el token nace ya vencido
        JwtService servicioConTokensVencidos = new JwtService(SECRETO, -1_000L);
        String tokenVencido = servicioConTokensVencidos.generarToken("ana@campustech.com", Role.USER);

        assertThat(jwtService.esTokenValido(tokenVencido)).isFalse();
    }

    @Test
    void tokenMalFormadoOVacio_noEsValido() {
        assertThat(jwtService.esTokenValido("esto-no-es-un-jwt")).isFalse();
        assertThat(jwtService.esTokenValido("")).isFalse();
        assertThat(jwtService.esTokenValido(null)).isFalse();
    }

    @Test
    void secretoConMenosDe32Caracteres_haceFallarElArranque() {
        assertThatThrownBy(() -> new JwtService("secreto-corto", UNA_HORA))
                .isInstanceOf(WeakKeyException.class);
    }
}
