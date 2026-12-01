package at.htl.workloads.stats;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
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
    @GET
    @Path("/open-payments")
    public List<OpenPaymentDto> openPayments(@QueryParam("year") @Min(1) @Max(9999) Integer year,
                                             @QueryParam("month") @Min(1) @Max(12) Integer month) {
        return statsService.openPayments(year, month);
    }
}
