package com.campustech.hub.service;

import com.campustech.hub.dto.ChangePasswordRequest;
import com.campustech.hub.dto.UserRequest;
import com.campustech.hub.dto.UserResponse;
import com.campustech.hub.exception.BusinessRuleException;
import com.campustech.hub.exception.ResourceNotFoundException;
import com.campustech.hub.model.Role;
import com.campustech.hub.model.User;
import com.campustech.hub.repository.UserRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.domain.Sort;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class UserServiceTest {

    @Mock
    private UserRepository userRepository;
    @Mock
    private PasswordEncoder passwordEncoder;

    @InjectMocks
    private UserService userService;

    // ---------- crear ----------

    @Test
    void crear_conCorreoNuevo_guardaElUsuarioConLaContrasenaCifrada() {
        when(userRepository.existsByEmail("laura@campustech.com")).thenReturn(false);
        when(passwordEncoder.encode("Clave12345")).thenReturn("hash-bcrypt");
        when(userRepository.saveAndFlush(any(User.class))).thenAnswer(invocacion -> invocacion.getArgument(0));

        UserResponse respuesta = userService.crear(
                new UserRequest(" Laura Gómez ", " Laura@Campustech.com ", "Clave12345", Role.USER));

        ArgumentCaptor<User> captor = ArgumentCaptor.forClass(User.class);
        verify(userRepository).saveAndFlush(captor.capture());
        assertThat(captor.getValue().getPassword()).isEqualTo("hash-bcrypt");
        assertThat(captor.getValue().getEmail()).isEqualTo("laura@campustech.com");
        assertThat(respuesta.name()).isEqualTo("Laura Gómez");
        assertThat(respuesta.active()).isTrue();
    }

    @Test
    void crear_conCorreoDuplicado_lanzaBusinessRuleExceptionYNoGuarda() {
        when(userRepository.existsByEmail("laura@campustech.com")).thenReturn(true);

        assertThatThrownBy(() -> userService.crear(
                new UserRequest("Laura", "laura@campustech.com", "Clave12345", Role.USER)))
                .isInstanceOf(BusinessRuleException.class)
                .hasMessageContaining("laura@campustech.com");

        verify(userRepository, never()).saveAndFlush(any());
    }

    @Test
    void crear_cuandoLaRestriccionUnicaFallaPorCarrera_lanzaBusinessRuleException() {
        // existsByEmail dice que está libre, pero otra petición insertó el mismo correo justo antes
        when(userRepository.existsByEmail("laura@campustech.com")).thenReturn(false);
        when(passwordEncoder.encode("Clave12345")).thenReturn("hash-bcrypt");
        when(userRepository.saveAndFlush(any(User.class)))
                .thenThrow(new DataIntegrityViolationException("Duplicate entry"));

        assertThatThrownBy(() -> userService.crear(
                new UserRequest("Laura", "laura@campustech.com", "Clave12345", Role.USER)))
                .isInstanceOf(BusinessRuleException.class)
                .hasMessageContaining("laura@campustech.com");
    }

    // ---------- listar ----------

    @Test
    void listar_conRol_consultaSoloEseRol() {
        User usuario = new User("Laura", "laura@campustech.com", "hash", Role.USER);
        when(userRepository.findByRole(Role.USER, Sort.by("id"))).thenReturn(List.of(usuario));

        List<UserResponse> respuesta = userService.listar(Role.USER);

        assertThat(respuesta).hasSize(1);
        assertThat(respuesta.get(0).role()).isEqualTo(Role.USER);
        verify(userRepository, never()).findAll(any(Sort.class));
    }

    // ---------- activar / desactivar ----------

    @Test
    void cambiarEstadoActivo_desactivarOtroUsuario_dejaLaCuentaInactiva() {
        User usuario = new User("Laura", "laura@campustech.com", "hash", Role.USER);
        when(userRepository.findById(2L)).thenReturn(Optional.of(usuario));

        UserResponse respuesta = userService.cambiarEstadoActivo(2L, false, "admin@campustech.com");

        assertThat(respuesta.active()).isFalse();
        assertThat(usuario.isActive()).isFalse();
    }

    @Test
    void cambiarEstadoActivo_desactivarLaPropiaCuenta_lanzaBusinessRuleException() {
        User admin = new User("Admin", "admin@campustech.com", "hash", Role.ADMIN);
        when(userRepository.findById(1L)).thenReturn(Optional.of(admin));

        assertThatThrownBy(() -> userService.cambiarEstadoActivo(1L, false, "admin@campustech.com"))
                .isInstanceOf(BusinessRuleException.class)
                .hasMessageContaining("propia cuenta");

        assertThat(admin.isActive()).isTrue();
    }

    @Test
    void cambiarEstadoActivo_conUsuarioInexistente_lanzaResourceNotFoundException() {
        when(userRepository.findById(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> userService.cambiarEstadoActivo(99L, true, "admin@campustech.com"))
                .isInstanceOf(ResourceNotFoundException.class);
    }

    // ---------- cambio de contraseña ----------

    @Test
    void cambiarPassword_conContrasenaActualCorrecta_guardaElNuevoHash() {
        User usuario = new User("Laura", "laura@campustech.com", "hash-actual", Role.USER);
        when(userRepository.findByEmail("laura@campustech.com")).thenReturn(Optional.of(usuario));
        when(passwordEncoder.matches("ClaveActual1", "hash-actual")).thenReturn(true);
        when(passwordEncoder.matches("ClaveNueva12", "hash-actual")).thenReturn(false);
        when(passwordEncoder.encode("ClaveNueva12")).thenReturn("hash-nuevo");

        userService.cambiarPassword("laura@campustech.com", new ChangePasswordRequest("ClaveActual1", "ClaveNueva12"));

        assertThat(usuario.getPassword()).isEqualTo("hash-nuevo");
    }

    @Test
    void cambiarPassword_conContrasenaActualIncorrecta_lanzaBusinessRuleExceptionYNoCambia() {
        User usuario = new User("Laura", "laura@campustech.com", "hash-actual", Role.USER);
        when(userRepository.findByEmail("laura@campustech.com")).thenReturn(Optional.of(usuario));
        when(passwordEncoder.matches("incorrecta", "hash-actual")).thenReturn(false);

        assertThatThrownBy(() -> userService.cambiarPassword(
                "laura@campustech.com", new ChangePasswordRequest("incorrecta", "ClaveNueva12")))
                .isInstanceOf(BusinessRuleException.class)
                .hasMessageContaining("contraseña actual");

        assertThat(usuario.getPassword()).isEqualTo("hash-actual");
    }

    @Test
    void cambiarPassword_conNuevaIgualALaActual_lanzaBusinessRuleException() {
        User usuario = new User("Laura", "laura@campustech.com", "hash-actual", Role.USER);
        when(userRepository.findByEmail("laura@campustech.com")).thenReturn(Optional.of(usuario));
        when(passwordEncoder.matches("ClaveActual1", "hash-actual")).thenReturn(true);

        assertThatThrownBy(() -> userService.cambiarPassword(
                "laura@campustech.com", new ChangePasswordRequest("ClaveActual1", "ClaveActual1")))
                .isInstanceOf(BusinessRuleException.class)
                .hasMessageContaining("diferente");
    }
}
