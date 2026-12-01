package at.htl.workloads.course;

import at.htl.error.BusinessException;
import at.htl.model.course.Course;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.transaction.Transactional;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;

import java.util.List;

@ApplicationScoped
public class CourseService {

    private final CourseRepository courseRepository;

    public CourseService(CourseRepository courseRepository) {
        this.courseRepository = courseRepository;
    }

    public List<CourseDto> findAll() {
        return courseRepository.findAll().stream()
                .map(CourseDto::from)
                .toList();
    }

    @Transactional
    public CourseDto create(@Valid @NotNull CreateCourseDto dto) {
        String name = dto.name().trim();
        if (courseRepository.existsByName(name)) {
            throw new BusinessException("Kurs mit dem Namen '" + name + "' existiert bereits");
        }
        Course course = new Course(name, dto.description(), dto.durationMinutes());
        courseRepository.persist(course);
        return CourseDto.from(course);
    }
}
