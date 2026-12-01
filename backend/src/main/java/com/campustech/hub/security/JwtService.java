package com.campustech.hub.security;

import com.campustech.hub.model.Role;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.JwtException;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import javax.crypto.SecretKey;
import java.nio.charset.StandardCharsets;
import java.util.Date;
import java.util.Optional;

/**
 * Genera y valida tokens JWT firmados con HS256.
 */
@Service
public class JwtService {

    private static final String CLAIM_ROL = "role";

    private final SecretKey clave;
    private final long expiracionEnMilisegundos;

    public JwtService(@Value("${app.jwt.secret}") String secreto,
                      @Value("${app.jwt.expiration-ms}") long expiracionEnMilisegundos) {
        // Falla al arrancar si el secreto tiene menos de 32 caracteres
        this.clave = Keys.hmacShaKeyFor(secreto.getBytes(StandardCharsets.UTF_8));
        this.expiracionEnMilisegundos = expiracionEnMilisegundos;
    }

    public String generarToken(String email, Role role) {
        Date ahora = new Date();
        return Jwts.builder()
                .subject(email)
                .claim(CLAIM_ROL, role.name())
                .issuedAt(ahora)
                .expiration(new Date(ahora.getTime() + expiracionEnMilisegundos))
                .signWith(clave)
                .compact();
    }

    /**
     * Valida firma y expiración y devuelve el correo del token en una sola lectura.
     * Queda vacío si el token está mal formado, fue alterado o ya venció.
     */
    public Optional<String> extraerEmailSiEsValido(String token) {
        try {
            return Optional.ofNullable(leerClaims(token).getSubject());
        } catch (JwtException | IllegalArgumentException excepcion) {
            return Optional.empty();
        }
    }

    private Claims leerClaims(String token) {
        return Jwts.parser()
                .verifyWith(clave)
                .build()
                .parseSignedClaims(token)
                .getPayload();
    }
}
