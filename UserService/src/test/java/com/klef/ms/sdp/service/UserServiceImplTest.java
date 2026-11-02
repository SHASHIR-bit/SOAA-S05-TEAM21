package com.klef.ms.sdp.service;

import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.security.crypto.password.PasswordEncoder;

import com.klef.ms.sdp.dto.LoginRequest;
import com.klef.ms.sdp.dto.UserRequest;
import com.klef.ms.sdp.dto.UserResponse;
import com.klef.ms.sdp.entity.User;
import com.klef.ms.sdp.enums.Roles;
import com.klef.ms.sdp.exception.EmailAlreadyExistsException;
import com.klef.ms.sdp.exception.UnauthorizedException;
import com.klef.ms.sdp.exception.UserNotFoundException;
import com.klef.ms.sdp.repository.UserRepository;
import com.klef.ms.sdp.security.JwtUtil;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class UserServiceImplTest {

    private UserRepository repo;
    private PasswordEncoder encoder;
    private UserServiceImpl service;

    @BeforeEach
    void setUp() {
        repo = mock(UserRepository.class);
        encoder = mock(PasswordEncoder.class);
        service = new UserServiceImpl(repo, encoder, mock(JwtUtil.class));
    }

    private UserRequest userRequest(String email) {
        UserRequest request = new UserRequest();
        request.setName("Ravi Kumar");
        request.setEmail(email);
        request.setPassword("secret123");
        request.setRole(Roles.Student);
        return request;
    }

    private User storedUser(long id, String email) {
        User user = new User();
        user.setId(id);
        user.setName("Ravi Kumar");
        user.setEmail(email);
        user.setPassword("encoded-secret");
        user.setRole(Roles.Student);
        user.setActive(true);
        return user;
    }

    @Test
    @DisplayName("createUser should encode the password and mark the user active")
    void testCreateUser() {
        when(repo.existsByEmail("ravi@klef.edu.in")).thenReturn(false);
        when(encoder.encode("secret123")).thenReturn("encoded-secret");
        when(repo.save(any(User.class))).thenAnswer(inv -> inv.getArgument(0));

        UserResponse response = service.createUser(userRequest("ravi@klef.edu.in"));

        assertEquals("ravi@klef.edu.in", response.getEmail());
        assertTrue(response.isActive());
    }

    @Test
    @DisplayName("createUser should reject an email that is already registered")
    void testCreateUserDuplicateEmail() {
        when(repo.existsByEmail("ravi@klef.edu.in")).thenReturn(true);

        assertThrows(EmailAlreadyExistsException.class,
                () -> service.createUser(userRequest("ravi@klef.edu.in")));
        verify(repo, never()).save(any(User.class));
    }

    @Test
    @DisplayName("getUserById should throw when the user does not exist")
    void testGetUserByIdNotFound() {
        when(repo.findById(99L)).thenReturn(Optional.empty());

        assertThrows(UserNotFoundException.class, () -> service.getUserById(99L));
    }

    @Test
    @DisplayName("loginUser should reject an unknown email")
    void testLoginUnknownEmail() {
        LoginRequest request = new LoginRequest();
        request.setEmail("nobody@klef.edu.in");
        request.setPassword("secret123");
        when(repo.findByEmail("nobody@klef.edu.in")).thenReturn(Optional.empty());

        assertThrows(UnauthorizedException.class, () -> service.loginUser(request));
    }

    @Test
    @DisplayName("loginUser should reject a wrong password")
    void testLoginWrongPassword() {
        LoginRequest request = new LoginRequest();
        request.setEmail("ravi@klef.edu.in");
        request.setPassword("wrongpass");
        when(repo.findByEmail("ravi@klef.edu.in")).thenReturn(Optional.of(storedUser(1L, "ravi@klef.edu.in")));
        when(encoder.matches("wrongpass", "encoded-secret")).thenReturn(false);

        assertThrows(UnauthorizedException.class, () -> service.loginUser(request));
    }

    @Test
    @DisplayName("updateUserById should reject changing to an email used by another user")
    void testUpdateUserEmailTaken() {
        when(repo.findById(1L)).thenReturn(Optional.of(storedUser(1L, "ravi@klef.edu.in")));
        when(repo.existsByEmail("taken@klef.edu.in")).thenReturn(true);

        assertThrows(EmailAlreadyExistsException.class,
                () -> service.updateUserById(1L, userRequest("taken@klef.edu.in")));
    }

    @Test
    @DisplayName("updateStatusById should deactivate a user")
    void testDeactivateUser() {
        when(repo.findById(1L)).thenReturn(Optional.of(storedUser(1L, "ravi@klef.edu.in")));
        when(repo.save(any(User.class))).thenAnswer(inv -> inv.getArgument(0));

        UserResponse response = service.updateStatusById(1L, false);

        assertFalse(response.isActive());
    }

    @Test
    @DisplayName("deleteUserById should throw when the user does not exist")
    void testDeleteUserNotFound() {
        when(repo.findById(42L)).thenReturn(Optional.empty());

        assertThrows(UserNotFoundException.class, () -> service.deleteUserById(42L));
        verify(repo, never()).deleteById(42L);
    }
}
