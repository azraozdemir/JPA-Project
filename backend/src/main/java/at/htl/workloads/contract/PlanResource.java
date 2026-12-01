package at.htl.workloads.contract;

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

@Path("/plans")
@Produces(MediaType.APPLICATION_JSON)
@Consumes(MediaType.APPLICATION_JSON)
public class PlanResource {

    private final PlanService planService;

    public PlanResource(PlanService planService) {
        this.planService = planService;
    }

    @GET
    public List<PlanDto> findAll() {
        return planService.findAll();
    }

    @GET
    @Path("/{id}")
    public PlanDto findById(@PathParam("id") Long id) {
        return planService.findById(id);
    }

    @POST
    public Response create(@Valid @NotNull PlanInputDto dto, @Context UriInfo uriInfo) {
        PlanDto created = planService.create(dto);
        URI location = uriInfo.getAbsolutePathBuilder().path(String.valueOf(created.id())).build();
        return Response.created(location).entity(created).build();
    }

    @PUT
    @Path("/{id}")
    public PlanDto update(@PathParam("id") Long id, @Valid @NotNull PlanInputDto dto) {
        return planService.update(id, dto);
    }

    @DELETE
    @Path("/{id}")
    public Response delete(@PathParam("id") Long id) {
        planService.delete(id);
        return Response.noContent().build();
    }
}
