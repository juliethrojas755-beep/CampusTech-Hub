package com.campustech.hub.security;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.authentication.AuthenticationProvider;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;

/**
 * Reglas de acceso de TODA la API (usuarios, talleres e inscripciones).
 * Solo Sebastián edita este archivo; los demás piden cambios por PR.
 */
@Configuration
@EnableWebSecurity
public class SecurityConfig {

    private final JwtAuthenticationFilter jwtAuthenticationFilter;
    private final AuthenticationProvider authenticationProvider;
    private final ManejadorErroresSeguridad manejadorErroresSeguridad;

    public SecurityConfig(JwtAuthenticationFilter jwtAuthenticationFilter,
                          AuthenticationProvider authenticationProvider,
                          ManejadorErroresSeguridad manejadorErroresSeguridad) {
        this.jwtAuthenticationFilter = jwtAuthenticationFilter;
        this.authenticationProvider = authenticationProvider;
        this.manejadorErroresSeguridad = manejadorErroresSeguridad;
    }

    @Bean
    public SecurityFilterChain securityFilterChain(HttpSecurity http) throws Exception {
        http
                // API sin estado: no hay sesión ni cookies, así que CSRF no aplica
                .csrf(AbstractHttpConfigurer::disable)
                .cors(Customizer.withDefaults())
                .sessionManagement(sesion -> sesion.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .exceptionHandling(errores -> errores
                        .authenticationEntryPoint(manejadorErroresSeguridad)
                        .accessDeniedHandler(manejadorErroresSeguridad))
                .authorizeHttpRequests(rutas -> rutas
                        // --- Públicas: solo login y documentación ---
                        .requestMatchers(HttpMethod.OPTIONS, "/**").permitAll()
                        .requestMatchers(HttpMethod.POST, "/api/auth/login").permitAll()
                        .requestMatchers("/v3/api-docs/**", "/swagger-ui/**", "/swagger-ui.html").permitAll()
                        .requestMatchers("/error").permitAll()

                        // --- Usuarios ---
                        .requestMatchers(HttpMethod.GET, "/api/users/me").authenticated()
                        .requestMatchers(HttpMethod.PATCH, "/api/users/me/password").authenticated()
                        .requestMatchers(HttpMethod.POST, "/api/users").hasRole("ADMIN")
                        .requestMatchers(HttpMethod.GET, "/api/users").hasRole("ADMIN")
                        .requestMatchers(HttpMethod.PATCH, "/api/users/{id}/active").hasRole("ADMIN")

                        // --- Talleres ---
                        .requestMatchers(HttpMethod.GET, "/api/workshops", "/api/workshops/{id}")
                                .hasAnyRole("USER", "ADMIN")
                        .requestMatchers(HttpMethod.POST, "/api/workshops").hasRole("ADMIN")
                        .requestMatchers(HttpMethod.PUT, "/api/workshops/{id}").hasRole("ADMIN")
                        .requestMatchers(HttpMethod.PATCH, "/api/workshops/{id}/status").hasRole("ADMIN")

                        // --- Inscripciones ---
                        .requestMatchers(HttpMethod.POST, "/api/workshops/{workshopId}/enroll").hasRole("USER")
                        .requestMatchers(HttpMethod.DELETE, "/api/workshops/{workshopId}/enroll").hasRole("USER")
                        .requestMatchers(HttpMethod.GET, "/api/enrollments/my").hasRole("USER")
                        .requestMatchers(HttpMethod.GET, "/api/workshops/{workshopId}/enrollments").hasRole("ADMIN")
                        .requestMatchers(HttpMethod.GET, "/api/workshops/{workshopId}/enrollments/export")
                                .hasRole("ADMIN")

                        // Todo lo que no esté listado arriba queda prohibido
                        .anyRequest().denyAll())
                .authenticationProvider(authenticationProvider)
                .addFilterBefore(jwtAuthenticationFilter, UsernamePasswordAuthenticationFilter.class);

        return http.build();
    }
}
