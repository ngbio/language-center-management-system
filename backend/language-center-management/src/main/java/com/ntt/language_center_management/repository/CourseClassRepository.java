package com.ntt.language_center_management.repository;

import com.ntt.language_center_management.enums.ClassStatus;

import com.ntt.language_center_management.entity.Courseclass;
import com.ntt.language_center_management.entity.Course;
import jakarta.persistence.LockModeType;
import java.util.Collection;
import java.util.Date;
import java.util.List;
import java.util.Set;
import java.util.Optional;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface CourseClassRepository
    extends JpaRepository<Courseclass, Integer>, JpaSpecificationExecutor<Courseclass> {

  boolean existsByClassCodeIgnoreCase(String classCode);

  @Query("""
      select distinct new com.ntt.language_center_management.repository.projection.ChatTeacher(
        course.id, course.courseName, teacher.id, teacher.fullName)
      from Courseclass c join c.courseId course join c.teacherId.userId teacher
      where course.tuitionFee = 0 and course.status = 'ACTIVE' and course.publicationStatus = 'PUBLISHED'
        and c.status in ('OPEN','FULL','IN_PROGRESS') and teacher.status = 'ACTIVE'
        and (:courseId is null or course.id = :courseId)
        and (:teacherId is null or teacher.id = :teacherId)
      order by course.courseName, teacher.fullName
      """)
  List<com.ntt.language_center_management.repository.projection.ChatTeacher> freeChatTeachers(
      @Param("courseId") Integer courseId, @Param("teacherId") Integer teacherId);

  List<Courseclass> findByCourseId_IdAndStatusOrderByStartDateAsc(Integer courseId, ClassStatus status);

  boolean existsByClassCodeIgnoreCaseAndIdNot(String classCode, Integer id);

  @Lock(LockModeType.PESSIMISTIC_WRITE)
  @Query("select c from Courseclass c where c.id = :id")
  Optional<Courseclass> lockById(@Param("id") Integer id);

  java.util.List<Courseclass> findByTeacherId_IdOrderByStartDateDesc(Integer teacherId);

  @Query("""
      select distinct cc.courseId
      from Courseclass cc
      where cc.teacherId.id = :teacherId
      order by cc.courseId.courseName asc
      """)
  java.util.List<Course> findDistinctCoursesByTeacherId(@Param("teacherId") Integer teacherId);

  long countByStatusIn(Collection<ClassStatus> statuses);

  long countByStartDateBetweenAndStatusIn(
      Date from, Date to, Collection<ClassStatus> statuses);

  @EntityGraph(attributePaths = {"courseId", "teacherId", "teacherId.userId"})
  List<Courseclass> findByStartDateBetweenAndStatusInOrderByStartDateAsc(
      Date from, Date to, Collection<ClassStatus> statuses);
}
