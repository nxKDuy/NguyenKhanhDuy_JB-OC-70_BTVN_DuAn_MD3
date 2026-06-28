package com.example.coursems.repository;

import com.example.coursems.entity.Course;
import com.example.coursems.entity.enums.CourseStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface CourseRepository extends JpaRepository<Course, Long> {
    Page<Course> findByStatus(CourseStatus status, Pageable pageable);
    Page<Course> findByTeacherId(Long teacherId, Pageable pageable);
    Page<Course> findByStatusAndTeacherId(CourseStatus status, Long teacherId, Pageable pageable);

    /** Kiểm tra giảng viên có đang phụ trách khóa học nào không (để chặn xóa user) */
    boolean existsByTeacherId(Long teacherId);

    @Query("SELECT c FROM Course c WHERE " +
           "(:status IS NULL OR c.status = :status) AND " +
           "(:teacherId IS NULL OR c.teacher.id = :teacherId) AND " +
           "(LOWER(c.title) LIKE LOWER(CONCAT('%', :search, '%')) " +
           "OR LOWER(c.description) LIKE LOWER(CONCAT('%', :search, '%')))")
    Page<Course> findByFilters(@Param("status") CourseStatus status,
                               @Param("teacherId") Long teacherId,
                               @Param("search") String search,
                               Pageable pageable);

    @Query("SELECT c FROM Course c LEFT JOIN c.lessons l " +
           "JOIN Enrollment e ON e.course.id = c.id " +
           "GROUP BY c.id ORDER BY COUNT(e.id) DESC")
    List<Course> findTopCoursesByEnrollmentCount(Pageable pageable);
}
