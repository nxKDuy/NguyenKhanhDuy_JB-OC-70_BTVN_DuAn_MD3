package com.example.coursems.repository;

import com.example.coursems.entity.LessonProgress;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface LessonProgressRepository extends JpaRepository<LessonProgress, Long> {
    Optional<LessonProgress> findByEnrollmentIdAndLessonId(Long enrollmentId, Long lessonId);
    long countByEnrollmentIdAndIsCompletedTrue(Long enrollmentId);
    long countByEnrollmentId(Long enrollmentId);

    /** Lấy tất cả tiến độ của một enrollment (dùng để tính lại progress) */
    List<LessonProgress> findByEnrollmentId(Long enrollmentId);

    /** Xóa tất cả progress của một enrollment (khi sắt xếp lại progress) */
    void deleteByEnrollmentId(Long enrollmentId);

    /** Xóa progress theo lesson (khi lesson bị xóa) */
    void deleteByLessonId(Long lessonId);

    /** Đếm số lesson đã hoàn thành của một enrollment đối với các lesson có is_published=true */
    long countByEnrollmentIdAndIsCompletedTrueAndLessonIsPublishedTrue(Long enrollmentId);
}
