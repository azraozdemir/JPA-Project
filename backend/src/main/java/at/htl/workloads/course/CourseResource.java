package at.htl.workloads.course;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import jakarta.ws.rs.Consumes;
import jakarta.ws.rs.GET;
import jakarta.ws.rs.POST;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.Produces;
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.Response;

import java.util.List;

@Path("/courses")
@Produces(MediaType.APPLICATION_JSON)
@Consumes(MediaType.APPLICATION_JSON)
public class CourseResource {

    private final CourseService courseService;

    public CourseResource(CourseService courseService) {
        this.courseService = courseService;
    }

    @GET
    public List<CourseDto> findAll() {
        return courseService.findAll();
    }

    @POST
    public Response create(@Valid @NotNull CreateCourseDto dto) {
        CourseDto created = courseService.create(dto);
        return Response.status(Response.Status.CREATED).entity(created).build();
    }
}
