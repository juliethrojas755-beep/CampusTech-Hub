package com.campustech.hub.security;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.security.web.authentication.WebAuthenticationDetailsSource;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.util.Optional;

/**
 * Lee el encabezado Authorization, valida el JWT y deja al usuario autenticado
 * en el SecurityContext. Si el token falta o es inválido, no autentica y la
 * cadena de seguridad responde 401.
 */
@Component
public class JwtAuthenticationFilter extends OncePerRequestFilter {

    private static final String PREFIJO_BEARER = "Bearer ";

    private final JwtService jwtService;
    private final UserDetailsService userDetailsService;

    public JwtAuthenticationFilter(JwtService jwtService, UserDetailsService userDetailsService) {
        this.jwtService = jwtService;
        this.userDetailsService = userDetailsService;
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request,
                                    HttpServletResponse response,
                                    FilterChain cadenaFiltros) throws ServletException, IOException {
        String encabezado = request.getHeader("Authorization");

        if (encabezado != null && encabezado.startsWith(PREFIJO_BEARER)
                && SecurityContextHolder.getContext().getAuthentication() == null) {
            String token = encabezado.substring(PREFIJO_BEARER.length());
            autenticar(token, request);
        }

        cadenaFiltros.doFilter(request, response);
    }

    private void autenticar(String token, HttpServletRequest request) {
        // El token se lee una sola vez: si no es válido, el Optional viene vacío
        Optional<String> email = jwtService.extraerEmailSiEsValido(token);
        if (email.isEmpty()) {
            return;
        }

        try {
            UserDetails usuario = userDetailsService.loadUserByUsername(email.get());
            // Una cuenta desactivada pierde el acceso aunque su token no haya vencido
            if (!usuario.isEnabled()) {
                return;
            }

            UsernamePasswordAuthenticationToken autenticacion = new UsernamePasswordAuthenticationToken(
                    usuario, null, usuario.getAuthorities());
            autenticacion.setDetails(new WebAuthenticationDetailsSource().buildDetails(request));
            SecurityContextHolder.getContext().setAuthentication(autenticacion);
        } catch (UsernameNotFoundException excepcion) {
            // El usuario del token ya no existe: se deja sin autenticar
        }
    }
}
