package com.application.lms.chat.service;

import com.application.lms.chat.domain.ChatUser;
import com.application.lms.chat.domain.ToolUse;
import com.application.lms.chat.dtos.ChatDetailDto;
import com.application.lms.codelab.dtos.CodelabResponseDto;
import com.application.lms.codelab.service.CodelabService;
import com.application.lms.codelabComment.dtos.CodelabCommentResponseDto;
import com.application.lms.codelabComment.service.CodelabCommentService;
import com.application.lms.course.dtos.CourseResponseDto;
import com.application.lms.course.service.CourseService;
import com.application.lms.exception.notFound.CourseNotFoundException;
import com.application.lms.learningModule.dtos.LearningModuleResponseDto;
import com.application.lms.learningModule.service.LearningModuleService;
import com.application.lms.schoolClass.dtos.SchoolClassResponseDto;
import com.application.lms.schoolClass.service.SchoolClassService;
import com.application.lms.schoolClassCoach.dtos.AssignableCoachResponseDto;
import com.application.lms.schoolClassCoach.service.SchoolClassCoachService;
import com.application.lms.subModule.dtos.SubModuleResponseDto;
import com.application.lms.subModule.service.SubModuleService;
import com.application.lms.user.dtos.UserResponseDto;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class ChatDetailsMapperTest {

    private static final ChatUser COACH = new ChatUser("kc-coach", "token", Set.of("coach"));
    private static final ChatUser STUDENT = new ChatUser("kc-student", "token", Set.of("student"));

    private CodelabCommentService codelabCommentService;
    private ChatDetailsMapper mapper;

    @BeforeEach
    void setUp() {
        SchoolClassService schoolClassService = mock(SchoolClassService.class);
        SchoolClassCoachService schoolClassCoachService = mock(SchoolClassCoachService.class);
        CourseService courseService = mock(CourseService.class);
        LearningModuleService learningModuleService = mock(LearningModuleService.class);
        SubModuleService subModuleService = mock(SubModuleService.class);
        CodelabService codelabService = mock(CodelabService.class);
        codelabCommentService = mock(CodelabCommentService.class);

        when(schoolClassService.getClassById(4L)).thenReturn(new SchoolClassResponseDto(4L, "Java 2026", null, null,
                Set.of(new UserResponseDto(8L, "bob@example.com", "Bob"))));
        when(schoolClassCoachService.getAssignableCoaches(4L, "kc-coach"))
                .thenReturn(List.of(new AssignableCoachResponseDto("kc-anna", "Anna", "anna@example.com", false)));
        when(courseService.getCourseById(3L)).thenReturn(new CourseResponseDto(3L, "Java"));
        when(courseService.getCourseById(5L)).thenReturn(new CourseResponseDto(5L, "Angular"));
        when(courseService.getCourseById(99L)).thenThrow(new CourseNotFoundException(99L));
        when(learningModuleService.getLearningModuleById(6L)).thenReturn(new LearningModuleResponseDto(6L, "Basics"));
        when(subModuleService.getSubModuleById(7L)).thenReturn(new SubModuleResponseDto(7L, "Collections", 1L));
        when(codelabService.getCodelabById(9L)).thenReturn(new CodelabResponseDto(9L, "Streams", 1L, null));

        mapper = new ChatDetailsMapper(schoolClassService, schoolClassCoachService, courseService,
                                       learningModuleService, subModuleService, codelabService, codelabCommentService);
    }

    @Test
    void classAndCourse_areShownByName() {
        assertThat(details(Map.of("classId", 4, "courseId", 3), COACH))
                .containsExactlyInAnyOrder(detail("Class", "Java 2026"), detail("Course", "Java"));
    }

    @Test
    void moduleSubModuleAndCodelab_areShownByName() {
        assertThat(details(Map.of("learningModuleId", 6, "subModuleId", 7, "codelabId", 9), COACH))
                .containsExactlyInAnyOrder(detail("Module", "Basics"), detail("Sub-module", "Collections"),
                                           detail("Codelab", "Streams"));
    }

    @Test
    void severalIds_areShownByNameInOrder() {
        assertThat(details(Map.of("courseIds", List.of(5, 3)), COACH))
                .containsExactly(detail("Courses", "Angular, Java"));
        assertThat(details(Map.of("moduleIds", List.of(6)), COACH)).containsExactly(detail("Modules", "Basics"));
        assertThat(details(Map.of("subModuleIds", List.of(7)), COACH))
                .containsExactly(detail("Sub-modules", "Collections"));
        assertThat(details(Map.of("codelabIds", List.of(9)), COACH)).containsExactly(detail("Codelabs", "Streams"));
    }

    @Test
    void studentStatus_showsTheCodelabAndTheStatusLabel() {
        assertThat(details(Map.of("codelabId", 9, "status", "FEEDBACK_NEEDED"), STUDENT))
                .containsExactlyInAnyOrder(detail("Codelab", "Streams"), detail("New status", "feedback needed"));
    }

    @Test
    void coaches_areShownWithTheirEmail() {
        assertThat(details(Map.of("classId", 4, "coachId", 8), COACH)).contains(detail("Coach", "Bob (bob@example.com)"));
        assertThat(details(Map.of("classId", 4, "keycloakIds", List.of("kc-anna")), COACH))
                .contains(detail("Coaches", "Anna (anna@example.com)"));
    }

    @Test
    void commentThread_isShownWithTheNameOfTheStudent() {
        CodelabCommentResponseDto comment = new CodelabCommentResponseDto(1L, 9L, 12L, "Ada", 2L, "Ada", true,
                                                                          "Help", null, null, false);
        when(codelabCommentService.getCommentsForCoach("kc-coach", 9L)).thenReturn(List.of(comment));
        when(codelabCommentService.getMyComments("kc-student", 9L)).thenReturn(List.of(comment));
        Map<String, Object> input = Map.of("codelabId", 9, "enrollmentId", 12, "content", "Try a loop");

        assertThat(details(input, COACH)).contains(detail("Student", "Ada"), detail("Comment", "Try a loop"));
        assertThat(details(input, STUDENT)).contains(detail("Student", "Ada"));
    }

    @Test
    void idThatDoesNotExist_isShownAsUnknown() {
        assertThat(details(Map.of("courseId", 99), COACH)).containsExactly(detail("Course", "Unknown (id 99)"));
    }

    @Test
    void otherArguments_areShownAsTheyAre() {
        assertThat(details(Map.of("newName", "Java advanced"), COACH))
                .containsExactly(detail("New name", "Java advanced"));
        assertThat(details(Map.of("status", "OTHER"), STUDENT)).containsExactly(detail("New status", "OTHER"));
    }

    private List<ChatDetailDto> details(Map<String, Object> input, ChatUser user) {
        return mapper.toDetails(new ToolUse("t1", "some_tool", input), user);
    }

    private static ChatDetailDto detail(String label, String value) {
        return new ChatDetailDto(label, value);
    }
}
