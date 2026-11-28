package com.klef.ms.sdp.controller;

import java.util.List;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import com.klef.ms.sdp.dto.LoginRequest;
import com.klef.ms.sdp.dto.LoginResponse;
import com.klef.ms.sdp.dto.UserRequest;
import com.klef.ms.sdp.dto.UserResponse;
import com.klef.ms.sdp.enums.Roles;
import com.klef.ms.sdp.service.UserService;
import jakarta.validation.Valid;




@RestController
@RequestMapping("/user")
@Validated
public class UserController {
	private final UserService service;

	UserController(UserService service) {
		this.service = service;
	}
	

	@PostMapping("/home")
	public String homepage() {
		return "Home page";
	}
	

	@PostMapping("/createUser")
	public ResponseEntity<UserResponse> createUser(@Valid @RequestBody UserRequest request,
			org.springframework.security.core.Authentication auth) {
		// public sign-up creates students only; instructor accounts need an instructor's token
		boolean callerIsAdmin = auth != null && auth.getAuthorities().stream()
				.anyMatch(a -> "ROLE_Admin".equals(a.getAuthority()));
		if (request.getRole() == Roles.Admin && !callerIsAdmin) {
			throw new org.springframework.security.access.AccessDeniedException(
					"Only an instructor can create instructor accounts");
		}
		UserResponse response = service.createUser(request);
		return ResponseEntity.ok(response);
	}
	
	
	@PostMapping("/login")
	public ResponseEntity<LoginResponse> userLogin(@Valid @RequestBody LoginRequest request) {
		return ResponseEntity.ok(service.loginUser(request));
	}
	
	
	@PreAuthorize("hasRole('Admin')")
	@GetMapping("/getUserById/{id}")
	public ResponseEntity<UserResponse> getByUserId(@PathVariable long id) {
		UserResponse response = service.getUserById(id);
		return ResponseEntity.ok(response);
	}
	
	@PreAuthorize("hasRole('Admin')")
	@GetMapping("/getAllUsers")
	public ResponseEntity<List<UserResponse>> getUsersByRole(@RequestParam(required = false) Roles role) {
		if (role != null) {
			return ResponseEntity.ok(service.getUsersByRole(role));
		}
		return ResponseEntity.ok(service.getAllUsers());
		
	}
	
	@PreAuthorize("hasRole('Admin')")
	@PutMapping("/updateUserById/{id}")
	public ResponseEntity<?> updateUser(@PathVariable long id, @Valid @RequestBody UserRequest request) {
		UserResponse response = service.updateUserById(id, request);
		return ResponseEntity.ok(response);
	}
	
	@PreAuthorize("hasRole('Admin')")
	@DeleteMapping("deleteUserById/{id}")
	public ResponseEntity<String> deleteById(@PathVariable long id) {
		service.deleteUserById(id);
		return ResponseEntity.ok( "User with ID " + id + " deleted successfully" );
		
	}
	
	@PreAuthorize("hasRole('Admin')")
	@PutMapping("/updateStatusById/{id}")
	public ResponseEntity<UserResponse> updateStatus(@PathVariable Long id, @RequestParam boolean active) {
	     UserResponse response = service.updateStatusById(id, active);
	     return ResponseEntity.ok(response);
	}
	
	@PreAuthorize("hasRole('Admin')")
	@PutMapping("/updateRoleById/{id}")
	public ResponseEntity<UserResponse> updateRole(@PathVariable Long id, @RequestParam Roles role) {
		UserResponse response = service.updateRoleById(id, role);
		return ResponseEntity.ok(response);
	}
	
	
}
