package at.htl.workloads.course;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import jakarta.ws.rs.BadRequestException;
import jakarta.ws.rs.Consumes;
import jakarta.ws.rs.GET;
import jakarta.ws.rs.POST;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.Produces;
import jakarta.ws.rs.QueryParam;
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.Response;

import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.List;

@Path("/sessions")
@Produces(MediaType.APPLICATION_JSON)
@Consumes(MediaType.APPLICATION_JSON)
public class SessionResource {

    private final SessionService sessionService;

    public SessionResource(SessionService sessionService) {
        this.sessionService = sessionService;
    }

    @GET
    public List<SessionDto> findSessions(@QueryParam("from") String from, @QueryParam("to") String to) {
        return sessionService.findSessions(parseDate("from", from), parseDate("to", to));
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

    @POST
    public Response create(@Valid @NotNull CreateSessionDto dto) {
        SessionDto created = sessionService.create(dto);
        return Response.status(Response.Status.CREATED).entity(created).build();
    }
}
