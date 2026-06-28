package com.example.coursems.service;

import com.example.coursems.dto.request.LoginRequest;
import com.example.coursems.dto.response.LoginResponse;
import com.example.coursems.dto.response.UserResponse;

public interface AuthService {
    LoginResponse login(LoginRequest request);
    UserResponse verifyToken(String token);
    UserResponse getCurrentUser(Long userId);
    void logout(String token);
}
