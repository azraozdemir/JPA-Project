package at.htl.workloads.member;

import at.htl.error.BusinessException;
import at.htl.error.NotFoundException;
import at.htl.model.member.Member;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.transaction.Transactional;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.YearMonth;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@ApplicationScoped
public class MemberService {

    private final MemberRepository memberRepository;
    private final PersonRepository personRepository;

    public MemberService(MemberRepository memberRepository, PersonRepository personRepository) {
        this.memberRepository = memberRepository;
        this.personRepository = personRepository;
    }

    public List<MemberDto> findAll() {
        return memberRepository.findAllActive().stream()
                .map(MemberDto::from)
                .toList();
    }

    public MemberDetailDto findById(@NotNull Long id) {
        Member member = getMember(id);
        List<ContractPeriodRow> rows = memberRepository.findContractPeriods(id);
        return MemberDetailDto.from(member, summarize(rows, YearMonth.now()));
    }

    @Transactional
    public MemberDto create(@Valid @NotNull MemberInputDto dto) {
        String email = normalizeEmail(dto.email());
        ensureEmailFree(email, null);
        Member member = new Member(dto.firstName().trim(), dto.lastName().trim(), email, dto.birthDate(),
                nextMemberNumber(), LocalDate.now());
        memberRepository.persist(member);
        return MemberDto.from(member);
    }

    @Transactional
    public MemberDto update(@NotNull Long id, @Valid @NotNull MemberInputDto dto) {
        Member member = getMember(id);
        String email = normalizeEmail(dto.email());
        ensureEmailFree(email, id);
        member.setFirstName(dto.firstName().trim());
        member.setLastName(dto.lastName().trim());
        member.setEmail(email);
        member.setBirthDate(dto.birthDate());
        memberRepository.flush();
        return MemberDto.from(member);
    }

    @Transactional
    public void delete(@NotNull Long id) {
        Member member = getMember(id);
        if (memberRepository.hasContractNotEnded(id, LocalDate.now())) {
            throw new BusinessException("Mitglied hat einen aktiven Vertrag und kann nicht gelöscht werden");
        }
        if (memberRepository.hasFutureEnrollment(id, LocalDateTime.now())) {
            throw new BusinessException("Mitglied ist zu einem zukünftigen Kurstermin angemeldet");
        }
        if (memberRepository.hasHistory(id)) {
            member.setActive(false);
        } else {
            memberRepository.remove(member);
        }
    }

    private Member getMember(Long id) {
        return memberRepository.findById(id).orElseThrow(() -> NotFoundException.of("Mitglied", id));
    }

    private void ensureEmailFree(String email, Long ownId) {
        personRepository.findByEmail(email)
                .filter(person -> !person.getId().equals(ownId))
                .ifPresent(person -> {
                    throw new BusinessException("E-Mail '" + email + "' wird bereits verwendet");
                });
    }

    private static String normalizeEmail(String email) {
        return email.trim().toLowerCase();
    }

    private String nextMemberNumber() {
        long next = memberRepository.count() + 1;
        String number = "M-%05d".formatted(next);
        while (memberRepository.existsByMemberNumber(number)) {
            next++;
            number = "M-%05d".formatted(next);
        }
        return number;
    }

    static List<ContractSummaryDto> summarize(List<ContractPeriodRow> rows, YearMonth current) {
        Map<Long, List<ContractPeriodRow>> byContract = new LinkedHashMap<>();
        for (ContractPeriodRow row : rows) {
            byContract.computeIfAbsent(row.contractId(), key -> new ArrayList<>()).add(row);
        }
        return byContract.values().stream()
                .map(periods -> {
                    ContractPeriodRow valid = periods.stream()
                            .filter(period -> period.contains(current))
                            .findFirst()
                            .orElseGet(() -> current.isBefore(periods.getFirst().validFrom())
                                    ? periods.getFirst()
                                    : periods.getLast());
                    return new ContractSummaryDto(valid.contractId(), valid.status(), valid.startDate(),
                            valid.endDate(), valid.planId(), valid.planName(), valid.planMonthlyPrice());
                })
                .toList();
    }
}
