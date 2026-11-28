package com.klef.user;

public class UserService {

    public boolean validateUserDetails(UserRequest request) {
        if (request == null) {
            return false;
        }
        if (request.getName() == null || request.getName().trim().isEmpty()) {
            return false;
        }
        if (request.getEmail() == null || !request.getEmail().contains("@")) {
            return false;
        }
        if (request.getPassword() == null || request.getPassword().length() < 6) {
            return false;
        }
        if (request.getRole() == null || (!request.getRole().equalsIgnoreCase("Admin") 
                && !request.getRole().equalsIgnoreCase("Student") 
                && !request.getRole().equalsIgnoreCase("Faculty"))) {
            return false;
        }
        return true;
    }

    public String registerUser(UserRequest request) {
        if (!validateUserDetails(request)) {
            return "Registration Failed";
        }
        request.setActive(true);
        return "Registration Successful";
    }

    public boolean authenticate(String email, String password, UserRequest user) {
        if (email == null || password == null || user == null) {
            return false;
        }
        if (!user.isActive()) {
            return false;
        }
        return email.equalsIgnoreCase(user.getEmail()) && password.equals(user.getPassword());
    }

    public String assignDefaultRole(String role) {
        if (role == null || role.trim().isEmpty()) {
            return "Student";
        }
        return role;
    }
}

