package com.campustech.hub.service;

import com.campustech.hub.dto.LoginRequest;
import com.campustech.hub.dto.LoginResponse;
import com.campustech.hub.model.Role;
import com.campustech.hub.model.User;
import com.campustech.hub.repository.UserRepository;
import com.campustech.hub.security.JwtService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.DisabledException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class AuthServiceTest {

    @Mock
    private AuthenticationManager authenticationManager;
    @Mock
    private UserRepository userRepository;
    @Mock
    private JwtService jwtService;
    @Mock
    private PasswordEncoder passwordEncoder;

    @InjectMocks
    private AuthService authService;

    @Test
    void iniciarSesion_conCredencialesValidas_devuelveTokenYDatosDelUsuario() {
        User admin = new User("Admin", "admin@campustech.com", "hash", Role.ADMIN);
        when(authenticationManager.authenticate(any())).thenReturn(org.mockito.Mockito.mock(Authentication.class));
        when(userRepository.findByEmail("admin@campustech.com")).thenReturn(Optional.of(admin));
        when(jwtService.generarToken("admin@campustech.com", Role.ADMIN)).thenReturn("token-falso");

        LoginResponse respuesta = authService.iniciarSesion(new LoginRequest("admin@campustech.com", "Admin12345"));

        assertThat(respuesta.token()).isEqualTo("token-falso");
        assertThat(respuesta.type()).isEqualTo("Bearer");
        assertThat(respuesta.email()).isEqualTo("admin@campustech.com");
        assertThat(respuesta.name()).isEqualTo("Admin");
        assertThat(respuesta.role()).isEqualTo(Role.ADMIN);
    }

    @Test
    void iniciarSesion_conPasswordIncorrecta_lanzaBadCredentialsEnEspanol() {
        when(authenticationManager.authenticate(any())).thenThrow(new BadCredentialsException("Bad credentials"));

        assertThatThrownBy(() -> authService.iniciarSesion(new LoginRequest("ana@campustech.com", "incorrecta")))
                .isInstanceOf(BadCredentialsException.class)
                .hasMessage("Correo o contraseña incorrectos");

        verify(jwtService, never()).generarToken(any(), any());
    }

    @Test
    void iniciarSesion_conUsuarioInactivoYClaveCorrecta_avisaQueLaCuentaEstaDesactivada() {
        User inactivo = new User("Ana", "ana@campustech.com", "hash", Role.USER);
        inactivo.desactivar();
        when(authenticationManager.authenticate(any())).thenThrow(new DisabledException("User is disabled"));
        when(userRepository.findByEmail("ana@campustech.com")).thenReturn(Optional.of(inactivo));
        when(passwordEncoder.matches("Clave12345", "hash")).thenReturn(true);

        assertThatThrownBy(() -> authService.iniciarSesion(new LoginRequest("ana@campustech.com", "Clave12345")))
                .isInstanceOf(BadCredentialsException.class)
                .hasMessageContaining("desactivada");

        verify(jwtService, never()).generarToken(any(), any());
    }

    @Test
    void iniciarSesion_conUsuarioInactivoYClaveIncorrecta_noRevelaQueLaCuentaEstaDesactivada() {
        User inactivo = new User("Ana", "ana@campustech.com", "hash", Role.USER);
        inactivo.desactivar();
        when(authenticationManager.authenticate(any())).thenThrow(new DisabledException("User is disabled"));
        when(userRepository.findByEmail("ana@campustech.com")).thenReturn(Optional.of(inactivo));
        when(passwordEncoder.matches("adivinada", "hash")).thenReturn(false);

        assertThatThrownBy(() -> authService.iniciarSesion(new LoginRequest("ana@campustech.com", "adivinada")))
                .isInstanceOf(BadCredentialsException.class)
                .hasMessage("Correo o contraseña incorrectos");
    }

    @Test
    void iniciarSesion_conCorreoEnMayusculasYEspacios_loNormalizaAntesDeAutenticar() {
        User usuario = new User("Ana", "ana@campustech.com", "hash", Role.USER);
        when(authenticationManager.authenticate(any())).thenReturn(org.mockito.Mockito.mock(Authentication.class));
        when(userRepository.findByEmail("ana@campustech.com")).thenReturn(Optional.of(usuario));
        when(jwtService.generarToken("ana@campustech.com", Role.USER)).thenReturn("token-falso");

        authService.iniciarSesion(new LoginRequest("  ANA@Campustech.com ", "Clave12345"));

        ArgumentCaptor<UsernamePasswordAuthenticationToken> captor =
                ArgumentCaptor.forClass(UsernamePasswordAuthenticationToken.class);
        verify(authenticationManager).authenticate(captor.capture());
        assertThat(captor.getValue().getName()).isEqualTo("ana@campustech.com");
    }
}
