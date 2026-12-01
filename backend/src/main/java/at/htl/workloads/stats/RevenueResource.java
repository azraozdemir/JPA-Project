package at.htl.workloads.stats;

import jakarta.ws.rs.BadRequestException;
import jakarta.ws.rs.GET;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.Produces;
import jakarta.ws.rs.QueryParam;
import jakarta.ws.rs.core.MediaType;

import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.List;

@Path("/stats/revenue-per-plan")
@Produces(MediaType.APPLICATION_JSON)
public class RevenueResource {

    private final RevenueService revenueService;

    public RevenueResource(RevenueService revenueService) {
        this.revenueService = revenueService;
    }

    @GET
    public List<RevenuePerPlanDto> revenuePerPlan(@QueryParam("from") String from, @QueryParam("to") String to) {
        return revenueService.revenuePerPlan(parseDate("from", from), parseDate("to", to));
    }

    private static LocalDate parseDate(String name, String value) {
        if (value == null || value.isBlank()) {
            return null;
        }
        try {
            return LocalDate.parse(value);
        } catch (DateTimeParseException e) {
            throw new BadRequestException(name + " muss ein Datum im Format yyyy-MM-dd sein");
        }
    }
}
