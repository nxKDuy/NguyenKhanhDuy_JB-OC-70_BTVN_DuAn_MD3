package com.example.coursems.service.impl;

import com.example.coursems.dto.request.LoginRequest;
import com.example.coursems.dto.response.LoginResponse;
import com.example.coursems.dto.response.UserResponse;
import com.example.coursems.entity.User;
import com.example.coursems.exception.ResourceNotFoundException;
import com.example.coursems.mapper.UserMapper;
import com.example.coursems.repository.UserRepository;
import com.example.coursems.service.AuthService;
import com.example.coursems.util.JwtUtil;
import lombok.RequiredArgsConstructor;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class AuthServiceImpl implements AuthService {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtUtil jwtUtil;
    private final UserMapper userMapper;

    @Override
    public LoginResponse login(LoginRequest request) {
        User user = userRepository.findByUsername(request.getUsername())
                .orElseThrow(() -> new IllegalArgumentException("Tên đăng nhập hoặc mật khẩu không đúng"));

        if (!user.getIsActive()) {
            throw new IllegalArgumentException("Tài khoản đã bị vô hiệu hóa");
        }

        if (!passwordEncoder.matches(request.getPassword(), user.getPasswordHash())) {
            throw new IllegalArgumentException("Tên đăng nhập hoặc mật khẩu không đúng");
        }

        String token = jwtUtil.generateToken(user.getUsername(), user.getId(), user.getRole().name());

        return LoginResponse.builder()
                .token(token)
                .tokenType("Bearer")
                .user(userMapper.toResponse(user))
                .build();
    }

    @Override
    public UserResponse verifyToken(String token) {
        if (!jwtUtil.validateToken(token)) {
            throw new IllegalArgumentException("Token không hợp lệ hoặc đã hết hạn");
        }
        String username = jwtUtil.getUsernameFromToken(token);
        User user = userRepository.findByUsername(username)
                .orElseThrow(() -> new ResourceNotFoundException("Người dùng không tồn tại"));
        return userMapper.toResponse(user);
    }

    @Override
    public UserResponse getCurrentUser(Long userId) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("Người dùng không tồn tại"));
        return userMapper.toResponse(user);
    }

    @Override
    public void logout(String token) {
        // With stateless JWT, logout is client-side; server-side token blacklisting would require Redis
        // For this project, we simply validate and acknowledge
        if (!jwtUtil.validateToken(token)) {
            throw new IllegalArgumentException("Token không hợp lệ");
        }
    }
}
