package com.klef.ms.sdp.dto;

import com.klef.ms.sdp.enums.Roles;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public class UserRequest {
	
	
	@NotBlank(message = "Name is required")
	private String name;
	
	@NotBlank(message = "Email is required")
	@Email(message = "Email format is wrong")
	private String email;
	
	@NotBlank(message = "Password is required")
	@Size(min = 6, message = "Password should be atleast 6 characters long")
	private String password;
	
	@NotNull(message = "Role is required")
	private Roles role;
	
	
	
	
	/*
	 * The userRequest only have (name, email, password, role)
	 * It does'nt contain (id, active)
	 */

	public String getName() {
		return name;
	}

	public void setName(String name) {
		this.name = name;
	}

	public String getEmail() {
		return email;
	}

	public void setEmail(String email) {
		this.email = email;
	}

	public String getPassword() {
		return password;
	}

	public void setPassword(String password) {
		this.password = password;
	}

	public Roles getRole() {
		return role;
	}

	public void setRole(Roles role) {
		this.role = role;
	}
	
	
	
	
}
