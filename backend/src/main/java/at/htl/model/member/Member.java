package at.htl.model.member;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;

import java.time.LocalDate;

@Entity
public class Member extends Person {

    @Column(nullable = false, unique = true)
    private String memberNumber;

    @Column(nullable = false)
    private LocalDate joinDate;

    protected Member() {
    }

    public Member(String firstName, String lastName, String email, LocalDate birthDate,
                  String memberNumber, LocalDate joinDate) {
        super(firstName, lastName, email, birthDate);
        this.memberNumber = memberNumber;
        this.joinDate = joinDate;
    }

    public String getMemberNumber() {
        return memberNumber;
    }

    public void setMemberNumber(String memberNumber) {
        this.memberNumber = memberNumber;
    }

    public LocalDate getJoinDate() {
        return joinDate;
    }

    public void setJoinDate(LocalDate joinDate) {
        this.joinDate = joinDate;
    }
}
