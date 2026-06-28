package com.example.coursems.repository;

import com.example.coursems.entity.Enrollment;
import com.example.coursems.entity.enums.EnrollmentStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface EnrollmentRepository extends JpaRepository<Enrollment, Long> {
    List<Enrollment> findByStudentId(Long studentId);
    Optional<Enrollment> findByStudentIdAndCourseId(Long studentId, Long courseId);
    boolean existsByStudentIdAndCourseId(Long studentId, Long courseId);
    long countByCourseId(Long courseId);

    /** Kiểm tra xem khóa học có đang có enrollment theo trạng thái cụ thể không */
    boolean existsByCourseIdAndStatus(Long courseId, EnrollmentStatus status);

    /** Lấy tất cả enrollment của một khóa học (để tính lại progress khi unpublish/delete lesson) */
    List<Enrollment> findByCourseId(Long courseId);

    @Query("SELECT e FROM Enrollment e WHERE e.student.id = :studentId AND e.id = :enrollmentId")
    Optional<Enrollment> findByIdAndStudentId(@Param("enrollmentId") Long enrollmentId,
                                              @Param("studentId") Long studentId);

    /** Kiểm tra sinh viên có đang enrolled trong khóa học này không */
    boolean existsByStudentIdAndCourseIdAndStatus(Long studentId, Long courseId, EnrollmentStatus status);

    List<Enrollment> findByStudentIdOrderByEnrollmentDateDesc(Long studentId);
}
