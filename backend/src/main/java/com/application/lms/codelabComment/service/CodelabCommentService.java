package com.application.lms.codelabComment.service;

import com.application.lms.classEnrollment.domain.ClassEnrollment;
import com.application.lms.classEnrollment.repository.ClassEnrollmentRepository;
import com.application.lms.codelab.domain.Codelab;
import com.application.lms.codelab.repository.CodelabRepository;
import com.application.lms.codelabComment.domain.CodelabComment;
import com.application.lms.codelabComment.dtos.CodelabCommentRequestDto;
import com.application.lms.codelabComment.dtos.CodelabCommentResponseDto;
import com.application.lms.codelabComment.dtos.CommentNotificationResponseDto;
import com.application.lms.codelabComment.mapper.CodelabCommentMapper;
import com.application.lms.codelabComment.repository.CodelabCommentRepository;
import com.application.lms.exception.notFound.CoachNotFoundException;
import com.application.lms.exception.notFound.CodelabNotFoundException;
import com.application.lms.exception.notFound.EnrollmentNotFoundException;
import com.application.lms.exception.notFound.StudentNotFoundException;
import com.application.lms.user.domain.User;
import com.application.lms.user.repository.UserRepository;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.validation.annotation.Validated;

import java.time.Clock;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Service
@Transactional
@Validated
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

    @Transactional(readOnly = true)
    @PreAuthorize("hasAuthority('student')")
    public List<CodelabCommentResponseDto> getMyComments(String studentKeycloakId, Long codelabId) {
        ensureCodelabExists(codelabId);
        return classEnrollmentRepository.findByStudent_KeycloakId(studentKeycloakId)
                                        .map(enrollment -> getThread(codelabId, enrollment.getId()))
                                        .orElse(List.of());
    }

    @PreAuthorize("hasAuthority('student')")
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

    @Transactional(readOnly = true)
    @PreAuthorize("hasAuthority('coach')")
    public List<CodelabCommentResponseDto> getCommentsForCoach(String coachKeycloakId, Long codelabId) {
        ensureCodelabExists(codelabId);
        return codelabCommentMapper.toDto(
                codelabCommentRepository.findAllOnCodelabForCoach(codelabId, coachKeycloakId));
    }

    @PreAuthorize("hasAuthority('coach')")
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

        if (!coaches(enrollment, coachKeycloakId)) {
            throw new AccessDeniedException("Coach " + coachKeycloakId
                                                    + " does not coach the class of enrollment " + enrollmentId);
        }

        return save(codelab, enrollment, coach, requestDto);
    }

    @Transactional(readOnly = true)
    @PreAuthorize("hasAnyAuthority('student', 'coach')")
    public List<CommentNotificationResponseDto> getUnreadNotificationsForStudent(String studentKeycloakId) {
        return toNotifications(codelabCommentRepository.findUnreadForStudent(studentKeycloakId));
    }

    @Transactional(readOnly = true)
    @PreAuthorize("hasAnyAuthority('student', 'coach')")
    public List<CommentNotificationResponseDto> getUnreadNotificationsForCoach(String coachKeycloakId) {
        return toNotifications(codelabCommentRepository.findUnreadForCoach(coachKeycloakId));
    }

    @PreAuthorize("hasAnyAuthority('student', 'coach')")
    public void markThreadAsRead(String keycloakId, Long codelabId, Long enrollmentId) {
        ensureCodelabExists(codelabId);
        ClassEnrollment enrollment = classEnrollmentRepository.findById(enrollmentId)
                                                              .orElseThrow(() -> new EnrollmentNotFoundException(
                                                                      enrollmentId));

        if (isStudentOf(enrollment, keycloakId)) {
            markAsRead(codelabId, enrollment, true);
        } else if (coaches(enrollment, keycloakId)) {
            markAsRead(codelabId, enrollment, false);
        } else {
            throw new AccessDeniedException("User " + keycloakId
                                                    + " is neither the student nor a coach of enrollment " + enrollmentId);
        }
    }

    private CodelabCommentResponseDto save(Codelab codelab,
                                           ClassEnrollment enrollment,
                                           User author,
                                           CodelabCommentRequestDto requestDto) {
        boolean authorIsStudent = author.getId().equals(enrollment.getStudent().getId());
        markAsRead(codelab.getId(), enrollment, authorIsStudent);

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

    private void markAsRead(Long codelabId, ClassEnrollment enrollment, boolean readByStudent) {
        codelabCommentRepository.findAllByCodelab_IdAndClassEnrollment_IdOrderByCreatedAtAscIdAsc(codelabId,
                                                                                                  enrollment.getId())
                                .stream()
                                .filter(comment -> !comment.isRead())
                                .filter(comment -> comment.isWrittenByStudent() != readByStudent)
                                .forEach(CodelabComment::markAsRead);
    }

    private List<CommentNotificationResponseDto> toNotifications(List<CodelabComment> unreadNewestFirst) {
        Map<String, List<CodelabComment>> byThread = new LinkedHashMap<>();
        for (CodelabComment comment : unreadNewestFirst) {
            String threadKey = comment.getCodelab().getId() + "-" + comment.getClassEnrollment().getId();
            byThread.computeIfAbsent(threadKey, key -> new ArrayList<>()).add(comment);
        }
        return byThread.values().stream()
                       .map(this::toNotification)
                       .toList();
    }

    private CommentNotificationResponseDto toNotification(List<CodelabComment> threadNewestFirst) {
        CodelabComment latest = threadNewestFirst.getFirst();
        return new CommentNotificationResponseDto(latest.getCodelab().getId(),
                                                  latest.getCodelab().getName(),
                                                  latest.getClassEnrollment().getId(),
                                                  latest.getClassEnrollment().getStudent().getDisplayName(),
                                                  threadNewestFirst.size(),
                                                  latest.getAuthor().getDisplayName(),
                                                  latest.getContent(),
                                                  latest.getCreatedAt());
    }

    private boolean isStudentOf(ClassEnrollment enrollment, String keycloakId) {
        return enrollment.getStudent().getKeycloakId().equals(keycloakId);
    }

    private boolean coaches(ClassEnrollment enrollment, String keycloakId) {
        return enrollment.getSchoolClass().getCoaches().stream()
                         .anyMatch(classCoach -> keycloakId.equals(classCoach.getKeycloakId()));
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