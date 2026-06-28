package com.example.coursems.service.impl;

import com.example.coursems.dto.request.CreateNotificationRequest;
import com.example.coursems.dto.response.NotificationResponse;
import com.example.coursems.dto.response.PagedResponse;
import com.example.coursems.entity.Notification;
import com.example.coursems.entity.User;
import com.example.coursems.exception.ForbiddenException;
import com.example.coursems.exception.ResourceNotFoundException;
import com.example.coursems.mapper.NotificationMapper;
import com.example.coursems.repository.NotificationRepository;
import com.example.coursems.repository.UserRepository;
import com.example.coursems.service.NotificationService;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class NotificationServiceImpl implements NotificationService {

    private final NotificationRepository notificationRepository;
    private final UserRepository userRepository;
    private final NotificationMapper notificationMapper;

    @Override
    public PagedResponse<NotificationResponse> getMyNotifications(Long userId, int page, int size) {
        Pageable pageable = PageRequest.of(page, size);
        Page<Notification> notificationPage = notificationRepository.findByUserIdOrderByCreatedAtDesc(userId, pageable);

        return PagedResponse.<NotificationResponse>builder()
                .items(notificationPage.getContent().stream().map(notificationMapper::toResponse).collect(Collectors.toList()))
                .pagination(PagedResponse.PaginationInfo.builder()
                        .currentPage(page + 1)
                        .pageSize(size)
                        .totalPages(notificationPage.getTotalPages())
                        .totalItems(notificationPage.getTotalElements())
                        .build())
                .build();
    }

    @Override
    @Transactional
    public NotificationResponse markAsRead(Long notificationId, Long userId) {
        Notification notification = notificationRepository.findById(notificationId)
                .orElseThrow(() -> new ResourceNotFoundException("Thông báo với ID " + notificationId + " không tồn tại"));

        if (!notification.getUser().getId().equals(userId)) {
            throw new ForbiddenException("Bạn không có quyền cập nhật thông báo này");
        }

        notification.setIsRead(true);
        return notificationMapper.toResponse(notificationRepository.save(notification));
    }

    @Override
    @Transactional
    public NotificationResponse createNotification(CreateNotificationRequest request) {
        User user = userRepository.findById(request.getUserId())
                .orElseThrow(() -> new ResourceNotFoundException("Người dùng với ID " + request.getUserId() + " không tồn tại"));

        Notification notification = Notification.builder()
                .user(user)
                .message(request.getMessage())
                .type(request.getType())
                .targetUrl(request.getTargetUrl())
                .isRead(false)
                .build();

        return notificationMapper.toResponse(notificationRepository.save(notification));
    }

    @Override
    @Transactional
    public void deleteNotification(Long notificationId) {
        if (!notificationRepository.existsById(notificationId)) {
            throw new ResourceNotFoundException("Thông báo với ID " + notificationId + " không tồn tại");
        }
        notificationRepository.deleteById(notificationId);
    }
}
