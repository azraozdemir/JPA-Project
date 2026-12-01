package at.htl.workloads.member;

import at.htl.error.BusinessException;
import at.htl.error.NotFoundException;
import at.htl.model.contract.ContractStatus;
import at.htl.model.member.Member;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.YearMonth;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class MemberServiceTest {

    @Mock
    MemberRepository memberRepository;

    @Mock
    PersonRepository personRepository;

    @InjectMocks
    MemberService memberService;

    private static Member member() {
        return new Member("Anna", "Admin", "anna@test.at", LocalDate.of(2000, 1, 1),
                "M-00001", LocalDate.now());
    }

    @Test
    void findAll_mapsOnlyActiveMembersFromRepository() {
        when(memberRepository.findAllActive()).thenReturn(List.of(member()));

        List<MemberDto> members = memberService.findAll();

        assertEquals(1, members.size());
        assertEquals("Anna", members.getFirst().firstName());
        assertEquals("M-00001", members.getFirst().memberNumber());
    }

    @Test
    void findById_unknownId_throwsNotFound() {
        when(memberRepository.findById(42L)).thenReturn(Optional.empty());

        assertThrows(NotFoundException.class, () -> memberService.findById(42L));
    }

    @Test
    void create_persistsMemberWithNormalizedEmailAndMemberNumber() {
        when(personRepository.findByEmail("neu@test.at")).thenReturn(Optional.empty());
        when(memberRepository.count()).thenReturn(4L);
        when(memberRepository.existsByMemberNumber("M-00005")).thenReturn(false);

        MemberDto created = memberService.create(
                new MemberInputDto(" Neu ", "Mitglied", "  NEU@Test.at ", LocalDate.of(2001, 5, 5)));

        ArgumentCaptor<Member> saved = ArgumentCaptor.forClass(Member.class);
        verify(memberRepository).persist(saved.capture());
        assertEquals("Neu", saved.getValue().getFirstName());
        assertEquals("neu@test.at", saved.getValue().getEmail());
        assertEquals("M-00005", saved.getValue().getMemberNumber());
        assertEquals(LocalDate.now(), saved.getValue().getJoinDate());
        assertTrue(created.active());
    }

    @Test
    void create_memberNumberAlreadyUsed_takesNextFreeNumber() {
        when(personRepository.findByEmail("neu@test.at")).thenReturn(Optional.empty());
        when(memberRepository.count()).thenReturn(0L);
        when(memberRepository.existsByMemberNumber("M-00001")).thenReturn(true);
        when(memberRepository.existsByMemberNumber("M-00002")).thenReturn(false);

        MemberDto created = memberService.create(
                new MemberInputDto("Neu", "Mitglied", "neu@test.at", null));

        assertEquals("M-00002", created.memberNumber());
    }

    @Test
    void create_emailAlreadyUsed_throwsBusinessExceptionAndPersistsNothing() {
        Member other = mock(Member.class);
        when(other.getId()).thenReturn(99L);
        when(personRepository.findByEmail("anna@test.at")).thenReturn(Optional.of(other));

        assertThrows(BusinessException.class, () -> memberService.create(
                new MemberInputDto("Anna", "Zwei", "anna@test.at", null)));
        verify(memberRepository, never()).persist(any());
    }

    @Test
    void update_changesFields() {
        Member member = member();
        when(memberRepository.findById(1L)).thenReturn(Optional.of(member));
        when(personRepository.findByEmail("neu@test.at")).thenReturn(Optional.empty());

        MemberDto updated = memberService.update(1L,
                new MemberInputDto("Anna", "Neu", "neu@test.at", LocalDate.of(1999, 9, 9)));

        assertEquals("Neu", member.getLastName());
        assertEquals("neu@test.at", member.getEmail());
        assertEquals("Neu", updated.lastName());
        verify(memberRepository).flush();
    }

    @Test
    void update_emailOfOtherPerson_throwsBusinessException() {
        Member other = mock(Member.class);
        when(other.getId()).thenReturn(99L);
        when(memberRepository.findById(1L)).thenReturn(Optional.of(member()));
        when(personRepository.findByEmail("other@test.at")).thenReturn(Optional.of(other));

        assertThrows(BusinessException.class, () -> memberService.update(1L,
                new MemberInputDto("Anna", "Admin", "other@test.at", null)));
    }

    @Test
    void delete_unknownId_throwsNotFound() {
        when(memberRepository.findById(42L)).thenReturn(Optional.empty());

        assertThrows(NotFoundException.class, () -> memberService.delete(42L));
    }

    @Test
    void delete_withoutHistory_removesMemberPhysically() {
        Member member = member();
        when(memberRepository.findById(1L)).thenReturn(Optional.of(member));
        when(memberRepository.hasContractNotEnded(eq(1L), any())).thenReturn(false);
        when(memberRepository.hasFutureEnrollment(eq(1L), any())).thenReturn(false);
        when(memberRepository.hasHistory(1L)).thenReturn(false);

        memberService.delete(1L);

        verify(memberRepository).remove(member);
    }

    @Test
    void delete_withHistory_deactivatesInsteadOfRemoving() {
        Member member = member();
        when(memberRepository.findById(1L)).thenReturn(Optional.of(member));
        when(memberRepository.hasContractNotEnded(eq(1L), any())).thenReturn(false);
        when(memberRepository.hasFutureEnrollment(eq(1L), any())).thenReturn(false);
        when(memberRepository.hasHistory(1L)).thenReturn(true);

        memberService.delete(1L);

        assertFalse(member.isActive());
        verify(memberRepository, never()).remove(any());
    }

    @Test
    void delete_activeContract_throwsBusinessException() {
        Member member = member();
        when(memberRepository.findById(1L)).thenReturn(Optional.of(member));
        when(memberRepository.hasContractNotEnded(eq(1L), any())).thenReturn(true);

        assertThrows(BusinessException.class, () -> memberService.delete(1L));
        assertTrue(member.isActive());
        verify(memberRepository, never()).remove(any());
    }

    @Test
    void delete_futureEnrollment_throwsBusinessException() {
        Member member = member();
        when(memberRepository.findById(1L)).thenReturn(Optional.of(member));
        when(memberRepository.hasContractNotEnded(eq(1L), any())).thenReturn(false);
        when(memberRepository.hasFutureEnrollment(eq(1L), any())).thenReturn(true);

        assertThrows(BusinessException.class, () -> memberService.delete(1L));
        assertTrue(member.isActive());
        verify(memberRepository, never()).remove(any());
    }

    @Test
    void summarize_returnsPlanOfCurrentMonthPerContract() {
        YearMonth now = YearMonth.now();
        LocalDate start = now.minusMonths(3).atDay(1);
        List<ContractPeriodRow> rows = List.of(
                new ContractPeriodRow(1L, ContractStatus.ACTIVE, start, null, 10L, "Basic",
                        new BigDecimal("30.00"), now.minusMonths(3), now.minusMonths(1)),
                new ContractPeriodRow(1L, ContractStatus.ACTIVE, start, null, 11L, "Premium",
                        new BigDecimal("50.00"), now, null));

        List<ContractSummaryDto> summary = MemberService.summarize(rows, now);

        assertEquals(1, summary.size());
        assertEquals("Premium", summary.getFirst().planName());
    }

    @Test
    void summarize_noContracts_returnsEmptyList() {
        assertTrue(MemberService.summarize(List.of(), YearMonth.now()).isEmpty());
    }
}
