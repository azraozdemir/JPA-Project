package at.htl.workloads.member;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import jakarta.ws.rs.Consumes;
import jakarta.ws.rs.DELETE;
import jakarta.ws.rs.GET;
import jakarta.ws.rs.POST;
import jakarta.ws.rs.PUT;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.PathParam;
import jakarta.ws.rs.Produces;
import jakarta.ws.rs.core.Context;
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.Response;
import jakarta.ws.rs.core.UriInfo;

import java.net.URI;
import java.util.List;

@Path("/trainers")
@Produces(MediaType.APPLICATION_JSON)
@Consumes(MediaType.APPLICATION_JSON)
public class TrainerResource {

    private final TrainerService trainerService;

    public TrainerResource(TrainerService trainerService) {
        this.trainerService = trainerService;
    }

    @GET
    public List<TrainerDto> findAll() {
        return trainerService.findAll();
    }

    @GET
    @Path("/{id}")
    public TrainerDto findById(@PathParam("id") Long id) {
        return trainerService.findById(id);
    }

    @POST
    public Response create(@Valid @NotNull TrainerInputDto dto, @Context UriInfo uriInfo) {
        TrainerDto created = trainerService.create(dto);
        URI location = uriInfo.getAbsolutePathBuilder().path(String.valueOf(created.id())).build();
        return Response.created(location).entity(created).build();
    }

    @PUT
    @Path("/{id}")
    public TrainerDto update(@PathParam("id") Long id, @Valid @NotNull TrainerInputDto dto) {
        return trainerService.update(id, dto);
    }

    @DELETE
    @Path("/{id}")
    public Response delete(@PathParam("id") Long id) {
        trainerService.delete(id);
        return Response.noContent().build();
    }
}
