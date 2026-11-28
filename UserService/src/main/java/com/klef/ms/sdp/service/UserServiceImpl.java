package com.klef.ms.sdp.service;
import com.klef.ms.sdp.dto.LoginRequest;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import com.klef.ms.sdp.dto.LoginResponse;
import com.klef.ms.sdp.dto.UserRequest;
import com.klef.ms.sdp.dto.UserResponse;
import com.klef.ms.sdp.entity.User;
import com.klef.ms.sdp.enums.Roles;
import com.klef.ms.sdp.exception.EmailAlreadyExistsException;
import com.klef.ms.sdp.exception.InvalidCredentialsException;
import com.klef.ms.sdp.exception.UnauthorizedException;
import com.klef.ms.sdp.exception.UserNotFoundException;
import com.klef.ms.sdp.repository.UserRepository;
import com.klef.ms.sdp.security.JwtUtil;


import java.util.List;
import java.util.stream.Collectors;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.stereotype.Service;


import org.springframework.security.crypto.password.PasswordEncoder;

@Service
public class UserServiceImpl implements UserService, UserDetailsService {
	
	private final UserRepository repo;
	private final PasswordEncoder encoder;
	private final JwtUtil jwtUtil;

	@Autowired
	public UserServiceImpl(UserRepository repo, PasswordEncoder encoder, JwtUtil jwtUtil) {
		this.repo = repo;
		this.encoder = encoder;
		this.jwtUtil = jwtUtil;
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
	public LoginResponse loginUser(LoginRequest request) {

		System.out.println("========== LOGIN START ==========");

	    System.out.println("Email: " + request.getEmail());

	    User user = repo.findByEmail(request.getEmail())
	            .orElseThrow(() ->
	                    new UnauthorizedException(
	                            "Invalid Email or Password"
	                    ));

	    System.out.println("USER FOUND: " + user.getEmail());

	    System.out.println("ROLE: " + user.getRole());

	    System.out.println("PASSWORD FROM DB: " + user.getPassword());

	    boolean matches = encoder.matches(
	            request.getPassword(),
	            user.getPassword()
	    );

	    System.out.println("PASSWORD MATCH: " + matches);

	    if (!matches) {
	        throw new UnauthorizedException(
	                "Invalid Email or Password"
	        );
	    }

	    if (!user.isActive()) {
	        throw new UnauthorizedException(
	                "User account is deactivated. Please contact administrator."
	        );
	    }

	    System.out.println("PASSWORD VERIFIED");

	    UserDetails userDetails =
	            loadUserByUsername(user.getEmail());

	    System.out.println("USER DETAILS LOADED");

	    String token =
	            jwtUtil.generateToken(userDetails);

	    System.out.println("TOKEN GENERATED: " + token);

	    LoginResponse response = new LoginResponse(
	            token,
	            user.getEmail(),
	            user.getName(),
	            user.getRole(),
	            user.getId()
	    );

	    System.out.println("LOGIN RESPONSE CREATED");

	    return response;

	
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
		user.setEmail(request.getEmail());
		user.setRole(request.getRole());
		user.setPassword(encoder.encode(request.getPassword()));
		return mapToResponse(repo.save(user));
	}

	@Override
	public void deleteUserById(Long id) {
		User user = repo.findById(id).orElseThrow(() -> new UserNotFoundException("User" + id + "is not available"));
		repo.deleteById(id);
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

	@Override
	public UserDetails loadUserByUsername(String username)
	{
            User user = repo.findByEmail(username)
	            .orElseThrow(() ->
	                    new UserNotFoundException(
	                            "User not found with email: " + username));

	    return org.springframework.security.core.userdetails.User
	            .withUsername(user.getEmail())
	            .password(user.getPassword())
	            .disabled(!user.isActive())
	            .authorities(new SimpleGrantedAuthority("ROLE_" + user.getRole().name()))
	            .build();
	}
	
	
	
}
