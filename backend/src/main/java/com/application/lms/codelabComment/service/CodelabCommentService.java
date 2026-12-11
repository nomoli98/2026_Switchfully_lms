package com.application.lms.codelabComment.service;

import com.application.lms.classEnrollment.domain.ClassEnrollment;
import com.application.lms.classEnrollment.repository.ClassEnrollmentRepository;
import com.application.lms.codelab.domain.Codelab;
import com.application.lms.codelab.repository.CodelabRepository;
import com.application.lms.codelabComment.domain.CodelabComment;
import com.application.lms.codelabComment.dtos.CodelabCommentRequestDto;
import com.application.lms.codelabComment.dtos.CodelabCommentResponseDto;
import com.application.lms.codelabComment.mapper.CodelabCommentMapper;
import com.application.lms.codelabComment.repository.CodelabCommentRepository;
import com.application.lms.exception.notFound.CoachNotFoundException;
import com.application.lms.exception.notFound.CodelabNotFoundException;
import com.application.lms.exception.notFound.EnrollmentNotFoundException;
import com.application.lms.exception.notFound.StudentNotFoundException;
import com.application.lms.user.domain.User;
import com.application.lms.user.repository.UserRepository;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.LocalDateTime;
import java.util.List;

/**
 * Comments live in a thread per student (class enrollment) per codelab.
 * The student writes in their own thread; coaches reply in the threads of the students in their classes.
 */
@Service
@Transactional
public class CodelabCommentService {

    private final CodelabCommentRepository codelabCommentRepository;
    private final CodelabRepository codelabRepository;
    private final ClassEnrollmentRepository classEnrollmentRepository;
    private final UserRepository userRepository;
    private final CodelabCommentMapper codelabCommentMapper;
    private final Clock clock;

    public CodelabCommentService(CodelabCommentRepository codelabCommentRepository,
                                 CodelabRepository codelabRepository,
                                 ClassEnrollmentRepository classEnrollmentRepository,
                                 UserRepository userRepository,
                                 CodelabCommentMapper codelabCommentMapper,
                                 Clock clock) {
        this.codelabCommentRepository = codelabCommentRepository;
        this.codelabRepository = codelabRepository;
        this.classEnrollmentRepository = classEnrollmentRepository;
        this.userRepository = userRepository;
        this.codelabCommentMapper = codelabCommentMapper;
        this.clock = clock;
    }

    /**
     * The student's own thread on the codelab, for their current class. Empty when they are not in a class.
     */
    @Transactional(readOnly = true)
    public List<CodelabCommentResponseDto> getMyComments(String studentKeycloakId, Long codelabId) {
        ensureCodelabExists(codelabId);
        return classEnrollmentRepository.findByStudent_KeycloakIdAndLeftAtIsNull(studentKeycloakId)
                                        .map(enrollment -> getThread(codelabId, enrollment.getId()))
                                        .orElse(List.of());
    }

    public CodelabCommentResponseDto addStudentComment(String studentKeycloakId,
                                                       Long codelabId,
                                                       CodelabCommentRequestDto requestDto) {
        Codelab codelab = findCodelab(codelabId);
        User student = userRepository.findByKeycloakId(studentKeycloakId)
                                     .orElseThrow(() -> new StudentNotFoundException(studentKeycloakId));
        ClassEnrollment enrollment = classEnrollmentRepository.findByStudent_KeycloakIdAndLeftAtIsNull(studentKeycloakId)
                                                              .orElseThrow(() -> new EnrollmentNotFoundException(
                                                                      studentKeycloakId));

        return save(codelab, enrollment, student, requestDto);
    }

    /**
     * All threads on the codelab of the students in the classes the coach coaches.
     */
    @Transactional(readOnly = true)
    public List<CodelabCommentResponseDto> getCommentsForCoach(String coachKeycloakId, Long codelabId) {
        ensureCodelabExists(codelabId);
        return codelabCommentMapper.toDto(
                codelabCommentRepository.findAllOnCodelabForCoach(codelabId, coachKeycloakId));
    }

    public CodelabCommentResponseDto addCoachReply(String coachKeycloakId,
                                                   Long codelabId,
                                                   Long enrollmentId,
                                                   CodelabCommentRequestDto requestDto) {
        Codelab codelab = findCodelab(codelabId);
        User coach = userRepository.findByKeycloakId(coachKeycloakId)
                                   .orElseThrow(() -> new CoachNotFoundException(coachKeycloakId));
        ClassEnrollment enrollment = classEnrollmentRepository.findById(enrollmentId)
                                                              .orElseThrow(() -> new EnrollmentNotFoundException(
                                                                      enrollmentId));

        boolean coachesThisClass = enrollment.getSchoolClass().getCoaches().stream()
                                             .anyMatch(classCoach -> classCoach.getId().equals(coach.getId()));
        if (!coachesThisClass) {
            throw new AccessDeniedException("Coach " + coachKeycloakId
                                                    + " does not coach the class of enrollment " + enrollmentId);
        }

        return save(codelab, enrollment, coach, requestDto);
    }

    private CodelabCommentResponseDto save(Codelab codelab,
                                           ClassEnrollment enrollment,
                                           User author,
                                           CodelabCommentRequestDto requestDto) {
        CodelabComment comment = new CodelabComment(codelab,
                                                    enrollment,
                                                    author,
                                                    requestDto.content().trim(),
                                                    LocalDateTime.now(clock));
        return codelabCommentMapper.toDto(codelabCommentRepository.save(comment));
    }

    private List<CodelabCommentResponseDto> getThread(Long codelabId, Long enrollmentId) {
        return codelabCommentMapper.toDto(
                codelabCommentRepository.findAllByCodelab_IdAndClassEnrollment_IdOrderByCreatedAtAscIdAsc(codelabId,
                                                                                                          enrollmentId));
    }

    private Codelab findCodelab(Long codelabId) {
        return codelabRepository.findById(codelabId)
                                .orElseThrow(() -> new CodelabNotFoundException(codelabId));
    }

    private void ensureCodelabExists(Long codelabId) {
        if (!codelabRepository.existsById(codelabId)) {
            throw new CodelabNotFoundException(codelabId);
        }
    }
}