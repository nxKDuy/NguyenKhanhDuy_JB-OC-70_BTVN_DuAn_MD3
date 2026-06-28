package com.example.coursems.service;

import com.example.coursems.dto.request.CreateNotificationRequest;
import com.example.coursems.dto.response.NotificationResponse;
import com.example.coursems.dto.response.PagedResponse;

public interface NotificationService {
    PagedResponse<NotificationResponse> getMyNotifications(Long userId, int page, int size);
    NotificationResponse markAsRead(Long notificationId, Long userId);
    NotificationResponse createNotification(CreateNotificationRequest request);
    void deleteNotification(Long notificationId);
}
