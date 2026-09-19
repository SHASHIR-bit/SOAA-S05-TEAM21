package com.klef.ms.sdp.service;

import java.util.List;

import com.klef.ms.sdp.dto.LoginRequest;
import com.klef.ms.sdp.dto.UserRequest;
import com.klef.ms.sdp.dto.UserResponse;
import com.klef.ms.sdp.entity.User;
import com.klef.ms.sdp.enums.Roles;

public interface UserService{
	UserResponse createUser (UserRequest request);
	UserResponse loginUser (LoginRequest request);
	UserResponse getUserById (Long id);
	List<UserResponse> getAllUsers();
	List<UserResponse> getUsersByRole(Roles role);
	UserResponse updateUserById(Long id, UserRequest request);
	void deleteUserById(Long id);
	UserResponse updateStatusById(Long id, boolean status);
	UserResponse updateRoleById(Long id, Roles role);
	UserResponse mapToResponse(User user);
	
}
