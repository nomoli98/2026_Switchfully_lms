package com.application.lms.codelabComment.repository;

import com.application.lms.codelabComment.domain.CodelabComment;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

public interface CodelabCommentRepository extends JpaRepository<CodelabComment, Long> {

    @EntityGraph(attributePaths = {"author", "classEnrollment.student"})
    List<CodelabComment> findAllByCodelab_IdAndClassEnrollment_IdOrderByCreatedAtAscIdAsc(Long codelabId,
                                                                                          Long enrollmentId);

    @EntityGraph(attributePaths = {"author", "classEnrollment.student"})
    List<CodelabComment> findAllByCodelab_IdAndClassEnrollment_Student_KeycloakIdOrderByCreatedAtAscIdAsc(
            Long codelabId, String studentKeycloakId);

    @EntityGraph(attributePaths = {"author", "classEnrollment.student"})
    @Query("""
            SELECT comment FROM CodelabComment comment
            JOIN comment.classEnrollment enrollment
            JOIN enrollment.schoolClass schoolClass
            JOIN schoolClass.coaches coach
            WHERE comment.codelab.id = :codelabId
              AND coach.keycloakId = :coachKeycloakId
            ORDER BY enrollment.id, comment.createdAt, comment.id
            """)
    List<CodelabComment> findAllOnCodelabForCoach(@Param("codelabId") Long codelabId,
                                                  @Param("coachKeycloakId") String coachKeycloakId);

    @EntityGraph(attributePaths = {"author", "codelab", "classEnrollment.student"})
    @Query("""
            SELECT comment FROM CodelabComment comment
            JOIN comment.classEnrollment enrollment
            JOIN enrollment.student student
            WHERE student.keycloakId = :studentKeycloakId
              AND comment.author.id <> student.id
              AND comment.read = false
            ORDER BY comment.createdAt DESC, comment.id DESC
            """)
    List<CodelabComment> findUnreadForStudent(@Param("studentKeycloakId") String studentKeycloakId);

    @EntityGraph(attributePaths = {"author", "codelab", "classEnrollment.student"})
    @Query("""
            SELECT comment FROM CodelabComment comment
            JOIN comment.classEnrollment enrollment
            JOIN enrollment.schoolClass schoolClass
            JOIN schoolClass.coaches coach
            WHERE coach.keycloakId = :coachKeycloakId
              AND comment.author.id = enrollment.student.id
              AND comment.read = false
            ORDER BY comment.createdAt DESC, comment.id DESC
            """)
    List<CodelabComment> findUnreadForCoach(@Param("coachKeycloakId") String coachKeycloakId);
}