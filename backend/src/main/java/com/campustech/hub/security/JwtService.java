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
     * Valida firma y expiración. Devuelve false si el token está mal formado,
     * fue alterado o ya venció.
     */
    public boolean esTokenValido(String token) {
        try {
            leerClaims(token);
            return true;
        } catch (JwtException | IllegalArgumentException excepcion) {
            return false;
        }
    }

    public String extraerEmail(String token) {
        return leerClaims(token).getSubject();
    }

    public Role extraerRol(String token) {
        return Role.valueOf(leerClaims(token).get(CLAIM_ROL, String.class));
    }

    private Claims leerClaims(String token) {
        return Jwts.parser()
                .verifyWith(clave)
                .build()
                .parseSignedClaims(token)
                .getPayload();
    }
}
