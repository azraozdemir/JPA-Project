package at.htl.workloads.member;

import at.htl.model.member.Member;

import java.time.LocalDate;
import java.util.List;

public record MemberDetailDto(
        Long id,
        String firstName,
        String lastName,
        String email,
        LocalDate birthDate,
        boolean active,
        String memberNumber,
        LocalDate joinDate,
        List<ContractSummaryDto> contracts) {

    public static MemberDetailDto from(Member member, List<ContractSummaryDto> contracts) {
        return new MemberDetailDto(member.getId(), member.getFirstName(), member.getLastName(), member.getEmail(),
                member.getBirthDate(), member.isActive(), member.getMemberNumber(), member.getJoinDate(), contracts);
    }
}
