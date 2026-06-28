package com.example.coursems.service.impl;

import com.example.coursems.dto.request.ChangePasswordRequest;
import com.example.coursems.dto.request.CreateUserRequest;
import com.example.coursems.dto.request.UpdateRoleRequest;
import com.example.coursems.dto.request.UpdateUserRequest;
import com.example.coursems.dto.response.PagedResponse;
import com.example.coursems.dto.response.UserResponse;
import com.example.coursems.entity.User;
import com.example.coursems.entity.enums.Role;
import com.example.coursems.exception.ConflictException;
import com.example.coursems.exception.ForbiddenException;
import com.example.coursems.exception.ResourceNotFoundException;
import com.example.coursems.mapper.UserMapper;
import com.example.coursems.repository.CourseRepository;
import com.example.coursems.repository.UserRepository;
import com.example.coursems.service.UserService;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class UserServiceImpl implements UserService {

    private final UserRepository userRepository;
    private final CourseRepository courseRepository;
    private final PasswordEncoder passwordEncoder;
    private final UserMapper userMapper;

    @Override
    public PagedResponse<UserResponse> getAllUsers(Role role, Boolean isActive, int page, int size) {
        Pageable pageable = PageRequest.of(page, size, Sort.by("createdAt").descending());
        Page<User> userPage;

        if (role != null && isActive != null) {
            userPage = userRepository.findByRoleAndIsActive(role, isActive, pageable);
        } else if (role != null) {
            userPage = userRepository.findByRole(role, pageable);
        } else if (isActive != null) {
            userPage = userRepository.findByIsActive(isActive, pageable);
        } else {
            userPage = userRepository.findAll(pageable);
        }

        return PagedResponse.<UserResponse>builder()
                .items(userPage.getContent().stream().map(userMapper::toResponse).collect(Collectors.toList()))
                .pagination(PagedResponse.PaginationInfo.builder()
                        .currentPage(page + 1)
                        .pageSize(size)
                        .totalPages(userPage.getTotalPages())
                        .totalItems(userPage.getTotalElements())
                        .build())
                .build();
    }

    @Override
    public UserResponse getUserById(Long id) {
        User user = userRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Người dùng với ID " + id + " không tồn tại"));
        return userMapper.toResponse(user);
    }

    @Override
    @Transactional
    public UserResponse createUser(CreateUserRequest request) {
        if (userRepository.existsByUsername(request.getUsername())) {
            throw new ConflictException("Tên đăng nhập '" + request.getUsername() + "' đã tồn tại");
        }
        if (userRepository.existsByEmail(request.getEmail())) {
            throw new ConflictException("Email '" + request.getEmail() + "' đã được sử dụng");
        }

        User user = User.builder()
                .username(request.getUsername())
                .passwordHash(passwordEncoder.encode(request.getPassword()))
                .email(request.getEmail())
                .fullName(request.getFullName())
                .role(request.getRole() != null ? request.getRole() : Role.STUDENT)
                .isActive(true)
                .build();

        return userMapper.toResponse(userRepository.save(user));
    }

    @Override
    @Transactional
    public UserResponse updateUser(Long id, UpdateUserRequest request, Long currentUserId) {
        User user = userRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Người dùng với ID " + id + " không tồn tại"));

        if (request.getEmail() != null && !request.getEmail().equals(user.getEmail())) {
            if (userRepository.existsByEmail(request.getEmail())) {
                throw new ConflictException("Email '" + request.getEmail() + "' đã được sử dụng");
            }
            user.setEmail(request.getEmail());
        }
        if (request.getFullName() != null) {
            user.setFullName(request.getFullName());
        }

        return userMapper.toResponse(userRepository.save(user));
    }

    @Override
    @Transactional
    public UserResponse updateRole(Long id, UpdateRoleRequest request, Long currentUserId) {
        // Admin không được thay đổi role của chính mình
        if (id.equals(currentUserId)) {
            throw new ForbiddenException("Admin không thể thay đổi vai trò của chính mình");
        }

        User targetUser = userRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Người dùng với ID " + id + " không tồn tại"));

        // Admin không được thay đổi role của Admin khác
        if (targetUser.getRole() == Role.ADMIN) {
            throw new ForbiddenException("Không thể thay đổi vai trò của Admin khác");
        }

        // Nếu đang là TEACHER và đang phụ trách khóa học, không cho đổi role sang STUDENT
        if (targetUser.getRole() == Role.TEACHER
                && request.getRole() != Role.TEACHER
                && courseRepository.existsByTeacherId(id)) {
            throw new ConflictException(
                    "Giảng viên này đang phụ trách khóa học. Vui lòng chuyển giao khóa học trước khi thay đổi vai trò.");
        }

        targetUser.setRole(request.getRole());
        return userMapper.toResponse(userRepository.save(targetUser));
    }

    @Override
    @Transactional
    public UserResponse updateStatus(Long id, Boolean isActive, Long currentUserId) {
        // Admin không được tự vô hiệu hóa tài khoản của chính mình
        if (id.equals(currentUserId) && Boolean.FALSE.equals(isActive)) {
            throw new ForbiddenException("Admin không thể tự vô hiệu hóa tài khoản của chính mình");
        }

        User user = userRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Người dùng với ID " + id + " không tồn tại"));

        // Không cho vô hiệu hóa Admin khác
        if (user.getRole() == Role.ADMIN && !id.equals(currentUserId) && Boolean.FALSE.equals(isActive)) {
            throw new ForbiddenException("Không thể vô hiệu hóa tài khoản Admin khác");
        }

        user.setIsActive(isActive);
        return userMapper.toResponse(userRepository.save(user));
    }

    @Override
    @Transactional
    public void deleteUser(Long id, Long currentUserId) {
        // Admin không được xóa tài khoản của chính mình
        if (id.equals(currentUserId)) {
            throw new ForbiddenException("Admin không thể tự xóa tài khoản của chính mình");
        }

        User user = userRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Người dùng với ID " + id + " không tồn tại"));

        // Không cho xóa Admin khác
        if (user.getRole() == Role.ADMIN) {
            throw new ForbiddenException("Không thể xóa tài khoản Admin khác");
        }

        // Không cho xóa TEACHER đang phụ trách khóa học
        if (user.getRole() == Role.TEACHER && courseRepository.existsByTeacherId(id)) {
            throw new ConflictException(
                    "Giảng viên này đang phụ trách khóa học. Vui lòng chuyển giao hoặc xóa các khóa học trước khi vô hiệu hóa tài khoản.");
        }

        user.setIsActive(false);
        userRepository.save(user);
    }

    @Override
    @Transactional
    public void changePassword(Long id, ChangePasswordRequest request, Long currentUserId) {
        User user = userRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Người dùng với ID " + id + " không tồn tại"));

        // Nếu đang đổi mật khẩu cho chính mình → bắt buộc nhập mật khẩu hiện tại
        // Nếu Admin đổi mật khẩu cho người khác → không cần nhập mật khẩu hiện tại
        boolean isSelfChange = id.equals(currentUserId);

        if (isSelfChange) {
            if (request.getCurrentPassword() == null || request.getCurrentPassword().isBlank()) {
                throw new IllegalArgumentException("Mật khẩu hiện tại không được để trống khi tự đổi mật khẩu");
            }
            if (!passwordEncoder.matches(request.getCurrentPassword(), user.getPasswordHash())) {
                throw new IllegalArgumentException("Mật khẩu hiện tại không đúng");
            }
            // Mật khẩu mới không được trùng với mật khẩu cũ
            if (passwordEncoder.matches(request.getNewPassword(), user.getPasswordHash())) {
                throw new IllegalArgumentException("Mật khẩu mới không được trùng với mật khẩu hiện tại");
            }
        }

        // Admin đổi mật khẩu cho người khác: chỉ log, không cần kiểm tra currentPassword
        user.setPasswordHash(passwordEncoder.encode(request.getNewPassword()));
        userRepository.save(user);
    }
}
