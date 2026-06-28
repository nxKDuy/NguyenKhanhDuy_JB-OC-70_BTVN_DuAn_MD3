package com.example.coursems.service;

import com.example.coursems.dto.request.ChangePasswordRequest;
import com.example.coursems.dto.request.CreateUserRequest;
import com.example.coursems.dto.request.UpdateRoleRequest;
import com.example.coursems.dto.request.UpdateUserRequest;
import com.example.coursems.dto.response.PagedResponse;
import com.example.coursems.dto.response.UserResponse;
import com.example.coursems.entity.enums.Role;

public interface UserService {
    PagedResponse<UserResponse> getAllUsers(Role role, Boolean isActive, int page, int size);
    UserResponse getUserById(Long id);
    UserResponse createUser(CreateUserRequest request);
    UserResponse updateUser(Long id, UpdateUserRequest request, Long currentUserId);
    UserResponse updateRole(Long id, UpdateRoleRequest request, Long currentUserId);
    UserResponse updateStatus(Long id, Boolean isActive, Long currentUserId);
    void deleteUser(Long id, Long currentUserId);
    void changePassword(Long id, ChangePasswordRequest request, Long currentUserId);
}
