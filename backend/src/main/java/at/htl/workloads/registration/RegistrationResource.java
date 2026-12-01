package at.htl.workloads.registration;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import jakarta.ws.rs.Consumes;
import jakarta.ws.rs.POST;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.Produces;
import jakarta.ws.rs.core.Context;
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.Response;
import jakarta.ws.rs.core.UriInfo;

import java.net.URI;

@Path("/registrations")
@Produces(MediaType.APPLICATION_JSON)
@Consumes(MediaType.APPLICATION_JSON)
public class RegistrationResource {

    private final RegistrationService registrationService;

    public RegistrationResource(RegistrationService registrationService) {
        this.registrationService = registrationService;
    }

    @POST
    public Response register(@Valid @NotNull RegistrationRequestDto request, @Context UriInfo uriInfo) {
        RegistrationResponseDto response = registrationService.register(request);
        URI location = uriInfo.getBaseUriBuilder().path("members").path(String.valueOf(response.member().id())).build();
        return Response.created(location).entity(response).build();
    }
}
