package at.htl.workloads.registration;

import at.htl.workloads.member.MemberInputDto;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;

import java.time.LocalDate;

public record RegistrationRequestDto(
        @NotNull
        @Valid
        MemberInputDto member,
        @NotNull
        Long planId,
        LocalDate startDate,
        @NotNull
        @Valid
        FirstPaymentDto firstPayment) {
}
