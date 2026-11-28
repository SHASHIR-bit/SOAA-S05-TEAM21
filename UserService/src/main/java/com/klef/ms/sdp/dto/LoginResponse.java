package com.klef.ms.sdp.dto;

import com.klef.ms.sdp.enums.Roles;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class LoginResponse {
    private String token;
    private String email;
    private String name;
    private Roles role;
    private Long id;

    public LoginResponse(String token, String email, Roles role) {
        this.token = token;
        this.email = email;
        this.role = role;
    }

    public LoginResponse(String token, String email, String name, Roles role, Long id) {
        this.token = token;
        this.email = email;
        this.name = name;
        this.role = role;
        this.id = id;
    }
}

