package com.application.lms.chat.service;

import com.application.lms.chat.domain.ChatUser;
import com.application.lms.chat.domain.ToolUse;
import com.application.lms.chat.dtos.ChatDetailDto;
import com.application.lms.codelab.service.CodelabService;
import com.application.lms.codelabComment.dtos.CodelabCommentResponseDto;
import com.application.lms.codelabComment.service.CodelabCommentService;
import com.application.lms.codelabProgress.domain.CodelabProgressStatusEnum;
import com.application.lms.course.service.CourseService;
import com.application.lms.learningModule.service.LearningModuleService;
import com.application.lms.schoolClass.service.SchoolClassService;
import com.application.lms.schoolClassCoach.service.SchoolClassCoachService;
import com.application.lms.subModule.service.SubModuleService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * Turns the arguments of a change into what the user sees before confirming: "Course: Java" instead of "courseId: 3".
 * The names come from the database, not from Claude: the user confirms what will really be changed.
 */
@Component
public class ChatDetailsMapper {

    private static final Logger logger = LoggerFactory.getLogger(ChatDetailsMapper.class);

    private final SchoolClassService schoolClassService;
    private final SchoolClassCoachService schoolClassCoachService;
    private final CourseService courseService;
    private final LearningModuleService learningModuleService;
    private final SubModuleService subModuleService;
    private final CodelabService codelabService;
    private final CodelabCommentService codelabCommentService;

    public ChatDetailsMapper(SchoolClassService schoolClassService,
                             SchoolClassCoachService schoolClassCoachService,
                             CourseService courseService,
                             LearningModuleService learningModuleService,
                             SubModuleService subModuleService,
                             CodelabService codelabService,
                             CodelabCommentService codelabCommentService) {
        this.schoolClassService = schoolClassService;
        this.schoolClassCoachService = schoolClassCoachService;
        this.courseService = courseService;
        this.learningModuleService = learningModuleService;
        this.subModuleService = subModuleService;
        this.codelabService = codelabService;
        this.codelabCommentService = codelabCommentService;
    }

    public List<ChatDetailDto> toDetails(ToolUse change, ChatUser user) {
        List<ChatDetailDto> details = new ArrayList<>();
        change.input().forEach((argument, value) -> {
            if (value != null) {
                details.add(toDetail(argument, value, change.input(), user));
            }
        });
        return details;
    }

    private ChatDetailDto toDetail(String argument, Object value, Map<String, Object> input, ChatUser user) {
        return switch (argument) {
            case "classId" -> new ChatDetailDto("Class",
                    names(value, id -> schoolClassService.getClassById(toLong(id)).name()));
            case "courseId" -> new ChatDetailDto("Course", courseNames(value));
            case "courseIds" -> new ChatDetailDto("Courses", courseNames(value));
            case "moduleId", "learningModuleId" -> new ChatDetailDto("Module", moduleNames(value));
            case "moduleIds" -> new ChatDetailDto("Modules", moduleNames(value));
            case "subModuleId" -> new ChatDetailDto("Sub-module", subModuleNames(value));
            case "subModuleIds" -> new ChatDetailDto("Sub-modules", subModuleNames(value));
            case "codelabId" -> new ChatDetailDto("Codelab", codelabNames(value));
            case "codelabIds" -> new ChatDetailDto("Codelabs", codelabNames(value));
            case "coachId" -> new ChatDetailDto("Coach", names(value, id -> coachName(id, input.get("classId"))));
            case "keycloakIds" -> new ChatDetailDto("Coaches",
                    names(value, id -> assignableCoachName(id, input.get("classId"), user)));
            case "enrollmentId" -> new ChatDetailDto("Student",
                    names(value, id -> studentName(id, input.get("codelabId"), user)));
            case "status" -> new ChatDetailDto("New status", statusLabel(value));
            case "content" -> new ChatDetailDto("Comment", String.valueOf(value));
            default -> new ChatDetailDto(toWords(argument), String.valueOf(value));
        };
    }

    private String courseNames(Object value) {
        return names(value, id -> courseService.getCourseById(toLong(id)).name());
    }

    private String moduleNames(Object value) {
        return names(value, id -> learningModuleService.getLearningModuleById(toLong(id)).name());
    }

    private String subModuleNames(Object value) {
        return names(value, id -> subModuleService.getSubModuleById(toLong(id)).name());
    }

    private String codelabNames(Object value) {
        return names(value, id -> codelabService.getCodelabById(toLong(id)).name());
    }

    private String coachName(Object coachId, Object classId) {
        return schoolClassService.getClassById(toLong(classId)).coaches().stream()
                                 .filter(coach -> coach.id().equals(toLong(coachId)))
                                 .map(coach -> coach.displayName() + " (" + coach.email() + ")")
                                 .findFirst()
                                 .orElseThrow();
    }

    private String assignableCoachName(Object keycloakId, Object classId, ChatUser user) {
        return schoolClassCoachService.getAssignableCoaches(toLong(classId), user.keycloakId()).stream()
                                      .filter(coach -> coach.keycloakId().equals(keycloakId))
                                      .map(coach -> coach.displayName() + " (" + coach.email() + ")")
                                      .findFirst()
                                      .orElseThrow();
    }

    private String studentName(Object enrollmentId, Object codelabId, ChatUser user) {
        List<CodelabCommentResponseDto> comments = user.isCoach()
                ? codelabCommentService.getCommentsForCoach(user.keycloakId(), toLong(codelabId))
                : codelabCommentService.getMyComments(user.keycloakId(), toLong(codelabId));
        return comments.stream()
                       .filter(comment -> comment.enrollmentId().equals(toLong(enrollmentId)))
                       .map(CodelabCommentResponseDto::studentName)
                       .findFirst()
                       .orElseThrow();
    }

    /** One id or a list of ids. */
    private static String names(Object value, Function<Object, String> nameOf) {
        List<?> ids = value instanceof List<?> list ? list : List.of(value);
        return ids.stream().map(id -> nameOrUnknown(id, nameOf)).collect(Collectors.joining(", "));
    }

    /** A name that cannot be found must be visible to the user, but it is no reason to stop the chat. */
    private static String nameOrUnknown(Object id, Function<Object, String> nameOf) {
        try {
            return nameOf.apply(id);
        } catch (RuntimeException exception) {
            logger.warn("No name found for id {}: {}", id, exception.getMessage());
            return "Unknown (id " + id + ")";
        }
    }

    private static Long toLong(Object id) {
        return Long.valueOf(String.valueOf(id));
    }

    private static String statusLabel(Object status) {
        try {
            return CodelabProgressStatusEnum.valueOf(String.valueOf(status)).getLabel();
        } catch (IllegalArgumentException exception) {
            return String.valueOf(status);
        }
    }

    /** newName becomes "New name". */
    private static String toWords(String argument) {
        String words = argument.replaceAll("([A-Z])", " $1").toLowerCase();
        return Character.toUpperCase(words.charAt(0)) + words.substring(1);
    }
}
