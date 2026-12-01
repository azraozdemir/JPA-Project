package at.htl.workloads.course;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import jakarta.ws.rs.Consumes;
import jakarta.ws.rs.GET;
import jakarta.ws.rs.POST;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.PathParam;
import jakarta.ws.rs.Produces;
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.Response;
import jakarta.ws.rs.core.UriInfo;
import jakarta.ws.rs.core.Context;

import java.net.URI;
import java.util.List;

/**
 * Vorlage für eine Resource. Der Pfad ist relativ zu {@code /api} (siehe {@code GymFlowApplication}),
 * also {@code /api/rooms}. Die Resource ruft nur den Service auf und gibt DTOs zurück.
 */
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
}
