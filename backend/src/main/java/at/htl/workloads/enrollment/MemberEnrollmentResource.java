package at.htl.workloads.enrollment;

import jakarta.ws.rs.GET;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.PathParam;
import jakarta.ws.rs.Produces;
import jakarta.ws.rs.core.MediaType;

import java.util.List;

@Path("/members/{memberId}/enrollments")
@Produces(MediaType.APPLICATION_JSON)
public class MemberEnrollmentResource {

    private final EnrollmentService enrollmentService;

    public MemberEnrollmentResource(EnrollmentService enrollmentService) {
        this.enrollmentService = enrollmentService;
    }

    @GET
    public List<MemberEnrollmentDto> findByMember(@PathParam("memberId") Long memberId) {
        return enrollmentService.findByMember(memberId);
    }
}
