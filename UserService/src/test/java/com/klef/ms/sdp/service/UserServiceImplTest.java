package com.klef.ms.sdp.service;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import static org.mockito.ArgumentMatchers.any;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.password.PasswordEncoder;

import com.klef.ms.sdp.dto.LoginRequest;
import com.klef.ms.sdp.dto.LoginResponse;
import com.klef.ms.sdp.dto.UserRequest;
import com.klef.ms.sdp.dto.UserResponse;
import com.klef.ms.sdp.entity.User;
import com.klef.ms.sdp.enums.Roles;
import com.klef.ms.sdp.exception.EmailAlreadyExistsException;
import com.klef.ms.sdp.exception.UnauthorizedException;
import com.klef.ms.sdp.exception.UserNotFoundException;
import com.klef.ms.sdp.repository.UserRepository;
import com.klef.ms.sdp.security.JwtUtil;

@ExtendWith(MockitoExtension.class)
class UserServiceImplTest {

    @Mock
    private UserRepository repo;

    @Mock
    private PasswordEncoder encoder;

    @Mock
    private JwtUtil jwtUtil;

    @InjectMocks
    private UserServiceImpl userService;

    private User createSampleUser(long id, String email, Roles role, boolean active) {
        User user = new User();
        user.setId(id);
        user.setName("Test User");
        user.setEmail(email);
        user.setPassword("encodedPassword");
        user.setRole(role);
        user.setActive(active);
        return user;
    }

    @Test
    @DisplayName("createUser should encode password, set active to true, and return UserResponse")
    void createUser_shouldEncodePasswordAndSave() {
        UserRequest request = new UserRequest();
        request.setName("Alice");
        request.setEmail("alice@klef.edu");
        request.setPassword("plainPass123");
        request.setRole(Roles.Student);

        when(repo.existsByEmail("alice@klef.edu")).thenReturn(false);
        when(encoder.encode("plainPass123")).thenReturn("hashedPass123");

        User savedUser = createSampleUser(1L, "alice@klef.edu", Roles.Student, true);
        savedUser.setName("Alice");
        when(repo.save(any(User.class))).thenReturn(savedUser);

        UserResponse response = userService.createUser(request);

        assertThat(response).isNotNull();
        assertThat(response.getId()).isEqualTo(1L);
        assertThat(response.getEmail()).isEqualTo("alice@klef.edu");
        assertThat(response.getName()).isEqualTo("Alice");
        assertThat(response.getRole()).isEqualTo(Roles.Student);
        assertThat(response.isActive()).isTrue();
        verify(encoder).encode("plainPass123");
        verify(repo).save(any(User.class));
    }

    @Test
    @DisplayName("createUser should throw EmailAlreadyExistsException if email exists")
    void createUser_whenEmailExists_shouldThrowException() {
        UserRequest request = new UserRequest();
        request.setEmail("duplicate@klef.edu");

        when(repo.existsByEmail("duplicate@klef.edu")).thenReturn(true);

        assertThatThrownBy(() -> userService.createUser(request))
                .isInstanceOf(EmailAlreadyExistsException.class)
                .hasMessageContaining("duplicate@klef.edu");
    }

    @Test
    @DisplayName("loginUser should validate password, generate JWT, and return LoginResponse with ID")
    void loginUser_whenValidCredentials_shouldReturnLoginResponse() {
        LoginRequest request = new LoginRequest();
        request.setEmail("admin@klef.edu");
        request.setPassword("SecretPass");

        User user = createSampleUser(24L, "admin@klef.edu", Roles.Admin, true);
        when(repo.findByEmail("admin@klef.edu")).thenReturn(Optional.of(user));
        when(encoder.matches("SecretPass", "encodedPassword")).thenReturn(true);
        // the token carries the role and the user id ("uid")
        when(jwtUtil.generateToken(java.util.Map.of("role", "ROLE_Admin", "uid", 24L), "admin@klef.edu"))
                .thenReturn("mock.jwt.token");

        LoginResponse response = userService.loginUser(request);

        assertThat(response).isNotNull();
        assertThat(response.getId()).isEqualTo(24L);
        assertThat(response.getEmail()).isEqualTo("admin@klef.edu");
        assertThat(response.getRole()).isEqualTo(Roles.Admin);
        assertThat(response.getToken()).isEqualTo("mock.jwt.token");
    }

    @Test
    @DisplayName("loginUser should throw UnauthorizedException on invalid password")
    void loginUser_whenInvalidPassword_shouldThrowUnauthorizedException() {
        LoginRequest request = new LoginRequest();
        request.setEmail("user@klef.edu");
        request.setPassword("WrongPass");

        User user = createSampleUser(10L, "user@klef.edu", Roles.Student, true);
        when(repo.findByEmail("user@klef.edu")).thenReturn(Optional.of(user));
        when(encoder.matches("WrongPass", "encodedPassword")).thenReturn(false);

        assertThatThrownBy(() -> userService.loginUser(request))
                .isInstanceOf(UnauthorizedException.class)
                .hasMessageContaining("Invalid Email or Password");
    }

    @Test
    @DisplayName("loginUser should throw UnauthorizedException when account is deactivated")
    void loginUser_whenInactive_shouldThrowUnauthorizedException() {
        LoginRequest request = new LoginRequest();
        request.setEmail("deactivated@klef.edu");
        request.setPassword("Pass123");

        User inactiveUser = createSampleUser(11L, "deactivated@klef.edu", Roles.Student, false);
        when(repo.findByEmail("deactivated@klef.edu")).thenReturn(Optional.of(inactiveUser));
        when(encoder.matches("Pass123", "encodedPassword")).thenReturn(true);

        assertThatThrownBy(() -> userService.loginUser(request))
                .isInstanceOf(UnauthorizedException.class)
                .hasMessageContaining("deactivated");
    }

    @Test
    @DisplayName("getUserById should return UserResponse when user exists")
    void getUserById_whenExists_shouldReturnResponse() {
        User user = createSampleUser(5L, "student@klef.edu", Roles.Student, true);
        when(repo.findById(5L)).thenReturn(Optional.of(user));

        UserResponse response = userService.getUserById(5L);

        assertThat(response).isNotNull();
        assertThat(response.getId()).isEqualTo(5L);
        assertThat(response.getEmail()).isEqualTo("student@klef.edu");
    }

    @Test
    @DisplayName("getUserById should throw UserNotFoundException when missing")
    void getUserById_whenNotFound_shouldThrowException() {
        when(repo.findById(999L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> userService.getUserById(999L))
                .isInstanceOf(UserNotFoundException.class)
                .hasMessageContaining("999");
    }

    @Test
    @DisplayName("updateStatusById should update active field and save")
    void updateStatusById_shouldUpdateAndSave() {
        User user = createSampleUser(3L, "user@klef.edu", Roles.Student, true);
        when(repo.findById(3L)).thenReturn(Optional.of(user));
        when(repo.save(any(User.class))).thenAnswer(invocation -> invocation.getArgument(0));

        UserResponse response = userService.updateStatusById(3L, false);

        assertThat(response).isNotNull();
        assertThat(response.isActive()).isFalse();
        verify(repo).save(user);
    }
}
