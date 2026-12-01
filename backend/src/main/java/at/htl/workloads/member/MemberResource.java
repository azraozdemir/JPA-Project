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

@Path("/members")
@Produces(MediaType.APPLICATION_JSON)
@Consumes(MediaType.APPLICATION_JSON)
public class MemberResource {

    private final MemberService memberService;

    public MemberResource(MemberService memberService) {
        this.memberService = memberService;
    }

    @GET
    public List<MemberDto> findAll() {
        return memberService.findAll();
    }

    @GET
    @Path("/{id}")
    public MemberDetailDto findById(@PathParam("id") Long id) {
        return memberService.findById(id);
    }

    @POST
    public Response create(@Valid @NotNull MemberInputDto dto, @Context UriInfo uriInfo) {
        MemberDto created = memberService.create(dto);
        URI location = uriInfo.getAbsolutePathBuilder().path(String.valueOf(created.id())).build();
        return Response.created(location).entity(created).build();
    }

    @PUT
    @Path("/{id}")
    public MemberDto update(@PathParam("id") Long id, @Valid @NotNull MemberInputDto dto) {
        return memberService.update(id, dto);
    }

    @DELETE
    @Path("/{id}")
    public Response delete(@PathParam("id") Long id) {
        memberService.delete(id);
        return Response.noContent().build();
    }
}
