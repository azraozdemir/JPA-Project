package at.htl.workloads.registration;

import at.htl.workloads.contract.ContractDto;
import at.htl.workloads.contract.ContractService;
import at.htl.workloads.contract.CreateContractDto;
import at.htl.workloads.contract.CreatePaymentDto;
import at.htl.workloads.contract.PaymentService;
import at.htl.workloads.member.MemberDto;
import at.htl.workloads.member.MemberService;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.transaction.Transactional;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;

import java.time.LocalDate;
import java.time.YearMonth;

@ApplicationScoped
public class RegistrationService {

    private final MemberService memberService;
    private final ContractService contractService;
    private final PaymentService paymentService;

    public RegistrationService(MemberService memberService, ContractService contractService,
                               PaymentService paymentService) {
        this.memberService = memberService;
        this.contractService = contractService;
        this.paymentService = paymentService;
    }

    @Transactional
    public RegistrationResponseDto register(@Valid @NotNull RegistrationRequestDto request) {
        LocalDate startDate = request.startDate() != null ? request.startDate() : LocalDate.now();

        MemberDto member = memberService.create(request.member());
        ContractDto contract = contractService.create(new CreateContractDto(member.id(), request.planId(), startDate));

        FirstPaymentDto payment = request.firstPayment();
        paymentService.create(contract.id(), new CreatePaymentDto(
                payment.amount(), payment.paymentDate(), YearMonth.from(startDate), payment.method()));

        return new RegistrationResponseDto(member, contractService.findById(contract.id()));
    }
}
