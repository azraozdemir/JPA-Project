package at.htl.workloads.course;

import at.htl.model.course.Course;

public record CourseDto(Long id, String name, String description, int durationMinutes) {

    public static CourseDto from(Course course) {
        return new CourseDto(course.getId(), course.getName(), course.getDescription(), course.getDurationMinutes());
    }
}
