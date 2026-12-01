package at.htl.workloads.course;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import jakarta.ws.rs.BadRequestException;
import jakarta.ws.rs.Consumes;
import jakarta.ws.rs.GET;
import jakarta.ws.rs.POST;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.PathParam;
import jakarta.ws.rs.Produces;
import jakarta.ws.rs.QueryParam;
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.Response;
import jakarta.ws.rs.core.UriInfo;
import jakarta.ws.rs.core.Context;

import java.net.URI;
import java.time.LocalDateTime;
import java.time.format.DateTimeParseException;
import java.util.List;

@Path("/rooms")
@Produces(MediaType.APPLICATION_JSON)
@Consumes(MediaType.APPLICATION_JSON)
public class RoomResource {

    private final RoomService roomService;

    public RoomResource(RoomService roomService) {
        this.roomService = roomService;
    }

    @GET
    public List<RoomDto> findAll() {
        return roomService.findAll();
    }

    @GET
    @Path("/available")
    public List<RoomDto> findAvailable(@QueryParam("start") String start, @QueryParam("end") String end,
                                       @QueryParam("minCapacity") String minCapacity) {
        return roomService.findAvailable(parseDateTime("start", start), parseDateTime("end", end),
                parseInt("minCapacity", minCapacity));
    }

    @GET
    @Path("/{id}")
    public RoomDto findById(@PathParam("id") Long id) {
        return roomService.findById(id);
    }

    @POST
    public Response create(@Valid @NotNull CreateRoomDto dto, @Context UriInfo uriInfo) {
        RoomDto created = roomService.create(dto);
        URI location = uriInfo.getAbsolutePathBuilder().path(String.valueOf(created.id())).build();
        return Response.created(location).entity(created).build();
    }

    private static LocalDateTime parseDateTime(String name, String value) {
        if (value == null || value.isBlank()) {
            return null;
        }
        try {
            return LocalDateTime.parse(value);
        } catch (DateTimeParseException e) {
            throw new BadRequestException(name + " muss ein Zeitpunkt im Format yyyy-MM-ddTHH:mm sein");
        }
    }

    private static Integer parseInt(String name, String value) {
        if (value == null || value.isBlank()) {
            return null;
        }
        try {
            return Integer.valueOf(value);
        } catch (NumberFormatException e) {
            throw new BadRequestException(name + " muss eine ganze Zahl sein");
        }
    }
}
