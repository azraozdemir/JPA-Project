package at.htl.workloads.contract;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import jakarta.ws.rs.Consumes;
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

@Path("/contracts")
@Produces(MediaType.APPLICATION_JSON)
@Consumes(MediaType.APPLICATION_JSON)
public class ContractResource {

    private final ContractService contractService;
    private final PaymentService paymentService;

    public ContractResource(ContractService contractService, PaymentService paymentService) {
        this.contractService = contractService;
        this.paymentService = paymentService;
    }

    @POST
    public Response create(@Valid @NotNull CreateContractDto dto, @Context UriInfo uriInfo) {
        ContractDto created = contractService.create(dto);
        URI location = uriInfo.getAbsolutePathBuilder().path(String.valueOf(created.id())).build();
        return Response.created(location).entity(created).build();
    }

    @GET
    @Path("/{id}")
    public ContractDto findById(@PathParam("id") Long id) {
        return contractService.findById(id);
    }

    @PUT
    @Path("/{id}/plan")
    public ContractDto changePlan(@PathParam("id") Long id, @Valid @NotNull ChangePlanDto dto) {
        return contractService.changePlan(id, dto);
    }

    @PUT
    @Path("/{id}/cancel")
    public ContractDto cancel(@PathParam("id") Long id, @Valid @NotNull CancelContractDto dto) {
        return contractService.cancel(id, dto);
    }

    @GET
    @Path("/{id}/payments")
    public List<PaymentDto> findPayments(@PathParam("id") Long id) {
        return paymentService.findByContract(id);
    }

    @POST
    @Path("/{id}/payments")
    public Response createPayment(@PathParam("id") Long id, @Valid @NotNull CreatePaymentDto dto,
                                  @Context UriInfo uriInfo) {
        PaymentDto created = paymentService.create(id, dto);
        URI location = uriInfo.getAbsolutePathBuilder().path(String.valueOf(created.id())).build();
        return Response.created(location).entity(created).build();
    }

    @PUT
    @Path("/{id}/payments/{paymentId}/cancel")
    public PaymentDto cancelPayment(@PathParam("id") Long id, @PathParam("paymentId") Long paymentId) {
        return paymentService.cancel(id, paymentId);
    }
}
