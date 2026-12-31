package com.ntt.language_center_management.repository;

import com.ntt.language_center_management.enums.CatalogStatus;
import com.ntt.language_center_management.enums.PublicationStatus;

import com.ntt.language_center_management.entity.Course;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;

public interface CourseRepository
    extends JpaRepository<Course, Integer>, JpaSpecificationExecutor<Course> {

  interface FreeCourse {
    Integer getId();
    String getCourseName();
  }

  @org.springframework.data.jpa.repository.Query("""
      select c.id as id, c.courseName as courseName from Course c
      where c.id in :ids and c.tuitionFee = 0 and c.status = 'ACTIVE'
        and c.publicationStatus = 'PUBLISHED'
      """)
  java.util.List<FreeCourse> publishedFreeCourses(@org.springframework.data.repository.query.Param("ids") java.util.Set<Integer> ids);

  Optional<Course> findByCourseCodeIgnoreCase(String courseCode);

  Optional<Course> findBySlugAndStatusAndPublicationStatus(
      String slug, CatalogStatus status,
      PublicationStatus publicationStatus);

  Optional<Course> findByIdAndStatus(
      Integer id, CatalogStatus status);

  boolean existsByCourseCodeIgnoreCase(String courseCode);

  boolean existsByCourseCodeIgnoreCaseAndIdNot(String courseCode, Integer id);

  boolean existsBySlugIgnoreCase(String slug);

  boolean existsBySlugIgnoreCaseAndIdNot(String slug, Integer id);
}
