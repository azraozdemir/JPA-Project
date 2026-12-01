package at.htl.workloads.stats;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PositiveOrZero;
import jakarta.ws.rs.GET;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.Produces;
import jakarta.ws.rs.QueryParam;
import jakarta.ws.rs.core.MediaType;

import java.util.List;

@Path("/stats")
@Produces(MediaType.APPLICATION_JSON)
public class StatsResource {

    private final StatsService statsService;

    public StatsResource(StatsService statsService) {
        this.statsService = statsService;
    }

    @GET
    @Path("/course-utilization")
    public List<CourseUtilizationDto> courseUtilization(@QueryParam("min") @NotNull @PositiveOrZero Long min) {
        return statsService.courseUtilization(min);
    }
}
