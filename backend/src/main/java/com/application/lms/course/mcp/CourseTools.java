package com.application.lms.course.mcp;

import com.application.lms.course.dtos.CourseRequestDto;
import com.application.lms.course.dtos.CourseResponseDto;
import com.application.lms.course.dtos.CourseSummaryResponseDto;
import com.application.lms.course.dtos.UpdateCourseNameRequestDto;
import com.application.lms.course.service.CourseService;
import org.springframework.ai.mcp.annotation.McpTool;
import org.springframework.ai.mcp.annotation.McpToolParam;
import org.springframework.stereotype.Component;

import java.util.List;

@Component
public class CourseTools {

    private final CourseService courseService;

    public CourseTools(CourseService courseService) {
        this.courseService = courseService;
    }

    @McpTool(name = "list_courses",
            description = "Coach only. Lists every course, sorted by name, with its id, name and number of modules. "
                    + "Use it to find a course id from its name.",
            annotations = @McpTool.McpAnnotations(readOnlyHint = true, destructiveHint = false))
    public List<CourseSummaryResponseDto> listCourses() {
        return courseService.getAllCourses();
    }

    @McpTool(name = "get_course",
            description = "Students and coaches. Returns one course (id and name).",
            annotations = @McpTool.McpAnnotations(readOnlyHint = true, destructiveHint = false))
    public CourseResponseDto getCourse(
            @McpToolParam(description = "Id of the course, from list_courses", required = true) Long courseId) {
        return courseService.getCourseById(courseId);
    }

    @McpTool(name = "create_course",
            description = "Coach only. Creates a new course, optionally linked to a class (it is added at the end of "
                    + "that class's courses). Confirm the name with the user before calling.",
            annotations = @McpTool.McpAnnotations(readOnlyHint = false, destructiveHint = false))
    public CourseResponseDto createCourse(
            @McpToolParam(description = "Course name, max 100 characters, e.g. 'Java 2026'", required = true) String name,
            @McpToolParam(description = "Optional id of a class to add the course to", required = false) Long classId) {
        return courseService.createCourse(new CourseRequestDto(name, classId));
    }

    @McpTool(name = "rename_course",
            description = "Coach only. Changes the name of an existing course.",
            annotations = @McpTool.McpAnnotations(readOnlyHint = false, destructiveHint = false, idempotentHint = true))
    public CourseResponseDto renameCourse(
            @McpToolParam(description = "Id of the course, from list_courses", required = true) Long courseId,
            @McpToolParam(description = "New name, max 100 characters", required = true) String newName) {
        return courseService.updateCourse(courseId, new UpdateCourseNameRequestDto(newName));
    }
}