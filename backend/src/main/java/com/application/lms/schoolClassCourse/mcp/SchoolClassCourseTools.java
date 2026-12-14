package com.application.lms.schoolClassCourse.mcp;

import com.application.lms.course.dtos.CourseSummaryResponseDto;
import com.application.lms.schoolClassCourse.service.SchoolClassCourseService;
import org.springframework.ai.mcp.annotation.McpTool;
import org.springframework.ai.mcp.annotation.McpToolParam;
import org.springframework.stereotype.Component;

import java.util.List;

@Component
public class SchoolClassCourseTools {

    private final SchoolClassCourseService classCourseService;

    public SchoolClassCourseTools(SchoolClassCourseService classCourseService) {
        this.classCourseService = classCourseService;
    }

    @McpTool(name = "list_courses_of_class",
            description = "Students and coaches. Lists the courses of one class, with their id, name and number of modules.",
            annotations = @McpTool.McpAnnotations(readOnlyHint = true, destructiveHint = false))
    public List<CourseSummaryResponseDto> listCoursesOfClass(
            @McpToolParam(description = "Id of the class, from list_my_classes or list_my_enrolled_classes",
                    required = true) Long classId) {
        return classCourseService.getAllCoursesByClass(classId);
    }

    @McpTool(name = "list_courses_not_in_class",
            description = "Coach only. Lists the existing courses that are not yet linked to the class. "
                    + "Use it to get the course ids for add_courses_to_class.",
            annotations = @McpTool.McpAnnotations(readOnlyHint = true, destructiveHint = false))
    public List<CourseSummaryResponseDto> listCoursesNotInClass(
            @McpToolParam(description = "Id of the class, from list_my_classes", required = true) Long classId) {
        return classCourseService.getCoursesNotLinkedToClass(classId);
    }

    @McpTool(name = "add_courses_to_class",
            description = "Coach only. Links one or more existing courses to a class, after the courses it already has, "
                    + "in the given order. Either all courses are linked or none: it fails if one is already linked. "
                    + "Get the ids from list_courses_not_in_class. Confirm the course names with the user before calling.",
            annotations = @McpTool.McpAnnotations(readOnlyHint = false, destructiveHint = false))
    public String addCoursesToClass(
            @McpToolParam(description = "Id of the class, from list_my_classes", required = true) Long classId,
            @McpToolParam(description = "Ids of the courses to link, in order", required = true) List<Long> courseIds) {
        classCourseService.addCoursesToClass(classId, courseIds);
        return "Courses " + courseIds + " are now linked to class " + classId + ".";
    }

    @McpTool(name = "remove_course_from_class",
            description = "Coach only. Unlinks a course from a class (the course itself is kept, students of the class "
                    + "no longer see it). Confirm with the user before calling.",
            annotations = @McpTool.McpAnnotations(readOnlyHint = false, destructiveHint = true, idempotentHint = false))
    public String removeCourseFromClass(
            @McpToolParam(description = "Id of the class, from list_my_classes", required = true) Long classId,
            @McpToolParam(description = "Id of the course, from list_courses_of_class", required = true) Long courseId) {
        classCourseService.removeCourseFromClass(classId, courseId);
        return "Course " + courseId + " was removed from class " + classId + ".";
    }
}