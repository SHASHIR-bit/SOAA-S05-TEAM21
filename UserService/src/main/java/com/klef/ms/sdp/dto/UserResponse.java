package com.klef.ms.sdp.dto;

import com.klef.ms.sdp.enums.Roles;

public class UserResponse {
	private String name;
	private String email;
	private Roles role;
	private boolean active;
	private long id;
	
	
	
	/*
	 * contains only (name, email, role, active, id)
	 * does'nt contain (password)
	*/
	
	
	public String getName() {
		return name;
	}
	public UserResponse(String name, String email, Roles role, boolean active, long id) {
		super();
		this.name = name;
		this.email = email;
		this.role = role;
		this.active = active;
		this.id = id;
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
	public Roles getRole() {
		return role;
	}
	public void setRole(Roles role) {
		this.role = role;
	}
	public boolean isActive() {
		return active;
	}
	public void setActive(boolean active) {
		this.active = active;
	}
	public long getId() {
		return id;
	}
	public void setId(long id) {
		this.id = id;
	}
	
	
	
}
