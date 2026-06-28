package com.example.coursems.service;

import com.example.coursems.dto.request.CreateLessonRequest;
import com.example.coursems.dto.request.UpdateLessonRequest;
import com.example.coursems.dto.response.LessonResponse;

import java.util.List;

public interface LessonService {
    List<LessonResponse> getLessonsByCourse(Long courseId, com.example.coursems.entity.User currentUser);
    LessonResponse getLessonById(Long lessonId);
    LessonResponse createLesson(Long courseId, CreateLessonRequest request, Long currentUserId, String currentUserRole);
    LessonResponse updateLesson(Long lessonId, UpdateLessonRequest request, Long currentUserId, String currentUserRole);
    LessonResponse publishLesson(Long lessonId, Boolean isPublished, Long currentUserId, String currentUserRole);
    void deleteLesson(Long lessonId, Long currentUserId, String currentUserRole);
    LessonResponse getContentPreview(Long lessonId);
}
