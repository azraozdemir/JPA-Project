package at.htl.workloads.member;

import at.htl.model.member.Member;

import java.time.LocalDate;

public record MemberDto(
        Long id,
        String firstName,
        String lastName,
        String email,
        LocalDate birthDate,
        boolean active,
        String memberNumber,
        LocalDate joinDate) {

    public static MemberDto from(Member member) {
        return new MemberDto(member.getId(), member.getFirstName(), member.getLastName(), member.getEmail(),
                member.getBirthDate(), member.isActive(), member.getMemberNumber(), member.getJoinDate());
    }
}
