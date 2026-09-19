package com.klef.ms.sdp.service;
import com.klef.ms.sdp.dto.LoginRequest;
import com.klef.ms.sdp.dto.UserRequest;
import com.klef.ms.sdp.dto.UserResponse;
import com.klef.ms.sdp.entity.User;
import com.klef.ms.sdp.enums.Roles;
import com.klef.ms.sdp.exception.EmailAlreadyExistsException;
import com.klef.ms.sdp.exception.InvalidCredentialsException;
import com.klef.ms.sdp.exception.UserNotFoundException;
import com.klef.ms.sdp.repository.UserRepository;
import com.klef.ms.sdp.service.UserService;

import java.util.List;
import java.util.stream.Collectors;


import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.stereotype.Service;


@Service
public class UserServiceImpl implements UserService {
	
	
	private UserRepository repo;
	private BCryptPasswordEncoder encoder;
	
	

	public UserServiceImpl(UserRepository repo) {
		
		this.repo = repo;
		this.encoder = new BCryptPasswordEncoder();
		
		
	}

	@Override
	public UserResponse createUser(UserRequest request) {
		// TODO Auto-generated method stub
		
		if (repo.existsByEmail(request.getEmail())) {
			throw new EmailAlreadyExistsException(
					"User with " + request.getEmail() + "Already exists. Try another email");
			
		}
		User user = new User();
		user.setEmail(request.getEmail());
		user.setName(request.getName());
		user.setPassword(encoder.encode(request.getPassword()));
		user.setRole(request.getRole());
		user.setActive(true);
		
		return mapToResponse(repo.save(user));
		
	}

	@Override
	public UserResponse loginUser(LoginRequest request) {
		User user = repo
                .findByEmail(request.getEmail())
                .orElseThrow(() ->
                        new InvalidCredentialsException(
                                "Invalid email or password"
                        )
                );

        if (!user.isActive()) {
            throw new InvalidCredentialsException(
                    "User account is inactive"
            );
        }

        if (!encoder.matches(
                request.getPassword(),
                user.getPassword())) {

            throw new InvalidCredentialsException(
                    "Invalid email or password"
            );
        }

        return mapToResponse(user);
		
	}

	@Override
	public UserResponse getUserById(Long id) {
		User user = repo.findById(id)
				.orElseThrow(() -> new UserNotFoundException("User" + id + "not available"));
		return mapToResponse(user);
	}

	@Override
	public List<UserResponse> getAllUsers() {
		return repo.findAll()
				.stream()
				.map(this::mapToResponse)
				.collect(Collectors.toList());
	}

	@Override
	public List<UserResponse> getUsersByRole(Roles role) {
		return repo.findByRole(role)
				.stream()
				.map(this::mapToResponse)
				.collect(Collectors.toList());
	}

	@Override
	public UserResponse updateUserById(Long id, UserRequest request) {
		User user = repo.findById(id).orElseThrow(() -> new UserNotFoundException("User" + id + "is not available"));
		
		if (!user.getEmail().equals(request.getEmail()) && repo.existsByEmail(request.getEmail())) {
			throw new EmailAlreadyExistsException("Email already exists.");
		}
		
		user.setName(request.getName());
		user.setRole(request.getRole());
		user.setPassword(encoder.encode(request.getPassword()));
		return mapToResponse(repo.save(user));
	}

	@Override
	public void deleteUserById(Long id) {
		User user = repo.findById(id).orElseThrow(() -> new UserNotFoundException("User" + id + "is not available"));
		repo.deleteById(id);
		
		// TODO Auto-generated method stub
		
	}

	@Override
	public UserResponse updateStatusById(Long id, boolean status) {
		// TODO Auto-generated method stub
		User user = repo.findById(id).orElseThrow(() -> new UserNotFoundException("User" + id + "is not available"));
		user.setActive(status);
		return mapToResponse(repo.save(user));
	}

	@Override
	public UserResponse updateRoleById(Long id, Roles role) {
		User user = repo.findById(id).orElseThrow(() -> new UserNotFoundException("User" + id + "is not available"));
		user.setRole(role);
		return mapToResponse(repo.save(user));
	}

	@Override
	public UserResponse mapToResponse(User user) {
		return new UserResponse(user.getName(), user.getEmail(), user.getRole(), user.isActive(), user.getId());
				
	}
	
	
	
}
