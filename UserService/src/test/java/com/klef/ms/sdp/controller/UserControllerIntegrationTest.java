package com.klef.ms.sdp.controller;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import static org.mockito.ArgumentMatchers.any;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import static org.mockito.Mockito.when;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.klef.ms.sdp.dto.LoginRequest;
import com.klef.ms.sdp.dto.LoginResponse;
import com.klef.ms.sdp.dto.UserRequest;
import com.klef.ms.sdp.dto.UserResponse;
import com.klef.ms.sdp.enums.Roles;
import com.klef.ms.sdp.service.UserService;

@ExtendWith(MockitoExtension.class)
class UserControllerIntegrationTest {

    private MockMvc mockMvc;

    @Mock
    private UserService userService;

    @InjectMocks
    private UserController userController;

    private ObjectMapper objectMapper;

    @BeforeEach
    void setUp() {
        mockMvc = MockMvcBuilders.standaloneSetup(userController).build();
        objectMapper = new ObjectMapper();
    }

    @Test
    @DisplayName("POST /user/login should authenticate user and return 200 with JWT and user ID")
    void login_shouldReturn200AndToken() throws Exception {
        LoginRequest request = new LoginRequest();
        request.setEmail("admin@klef.edu");
        request.setPassword("Secret123!");

        LoginResponse response = new LoginResponse(
                "mock.token.jwt",
                "admin@klef.edu",
                "Admin User",
                Roles.Admin,
                24L
        );

        when(userService.loginUser(any(LoginRequest.class))).thenReturn(response);

        mockMvc.perform(post("/user/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(24))
                .andExpect(jsonPath("$.email").value("admin@klef.edu"))
                .andExpect(jsonPath("$.token").value("mock.token.jwt"))
                .andExpect(jsonPath("$.role").value("Admin"));
    }

    @Test
    @DisplayName("POST /user/createUser should register new user and return 200")
    void createUser_shouldReturn200() throws Exception {
        UserRequest request = new UserRequest();
        request.setName("Bob");
        request.setEmail("bob@klef.edu");
        request.setPassword("Pass12345");
        request.setRole(Roles.Student);

        UserResponse response = UserResponse.builder()
                .id(50L)
                .name("Bob")
                .email("bob@klef.edu")
                .role(Roles.Student)
                .active(true)
                .build();

        when(userService.createUser(any(UserRequest.class))).thenReturn(response);

        mockMvc.perform(post("/user/createUser")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(50))
                .andExpect(jsonPath("$.name").value("Bob"))
                .andExpect(jsonPath("$.email").value("bob@klef.edu"))
                .andExpect(jsonPath("$.active").value(true));
    }

    @Test
    @DisplayName("GET /user/getUserById/{id} should return user details")
    void getUserById_shouldReturnUserDetails() throws Exception {
        UserResponse response = UserResponse.builder()
                .id(10L)
                .name("Charlie")
                .email("charlie@klef.edu")
                .role(Roles.Admin)
                .active(true)
                .build();

        when(userService.getUserById(10L)).thenReturn(response);

        mockMvc.perform(get("/user/getUserById/10"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(10))
                .andExpect(jsonPath("$.email").value("charlie@klef.edu"))
                .andExpect(jsonPath("$.role").value("Admin"));
    }
}
