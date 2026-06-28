package com.example.coursems.repository;

import com.example.coursems.entity.Lesson;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface LessonRepository extends JpaRepository<Lesson, Long> {
    List<Lesson> findByCourseIdOrderByOrderIndex(Long courseId);
    List<Lesson> findByCourseIdAndIsPublishedTrueOrderByOrderIndex(Long courseId);
    boolean existsByCourseIdAndOrderIndex(Long courseId, Integer orderIndex);

    /** Kiểm tra order_index trùng, ngoại trừ lesson hiện tại (dùng khi update) */
    boolean existsByCourseIdAndOrderIndexAndIdNot(Long courseId, Integer orderIndex, Long lessonId);

    long countByCourseId(Long courseId);
    long countByCourseIdAndIsPublishedTrue(Long courseId);
}
