package at.htl.workloads.enrollment;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import jakarta.ws.rs.Consumes;
import jakarta.ws.rs.DELETE;
import jakarta.ws.rs.POST;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.PathParam;
import jakarta.ws.rs.Produces;
import jakarta.ws.rs.core.Context;
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.Response;
import jakarta.ws.rs.core.UriInfo;

import java.net.URI;

@Path("/sessions/{sessionId}/enrollments")
@Produces(MediaType.APPLICATION_JSON)
@Consumes(MediaType.APPLICATION_JSON)
public class EnrollmentResource {

    private final EnrollmentService enrollmentService;

    public EnrollmentResource(EnrollmentService enrollmentService) {
        this.enrollmentService = enrollmentService;
    }

    @POST
    public Response book(@PathParam("sessionId") Long sessionId, @Valid @NotNull BookEnrollmentDto dto,
                         @Context UriInfo uriInfo) {
        EnrollmentDto created = enrollmentService.book(sessionId, dto);
        URI location = uriInfo.getAbsolutePathBuilder().path(String.valueOf(created.memberId())).build();
        return Response.created(location).entity(created).build();
    }

    @DELETE
    @Path("/{memberId}")
    public Response cancel(@PathParam("sessionId") Long sessionId, @PathParam("memberId") Long memberId) {
        enrollmentService.cancel(sessionId, memberId);
        return Response.noContent().build();
    }
}
