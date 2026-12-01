package at.htl.workloads.registration;

import at.htl.workloads.contract.ContractDto;
import at.htl.workloads.member.MemberDto;

public record RegistrationResponseDto(MemberDto member, ContractDto contract) {
}
