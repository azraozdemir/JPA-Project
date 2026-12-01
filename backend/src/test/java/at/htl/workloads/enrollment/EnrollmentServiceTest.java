package at.htl.workloads.enrollment;

import at.htl.error.BusinessException;
import at.htl.error.NotFoundException;
import at.htl.model.course.Course;
import at.htl.model.course.CourseSession;
import at.htl.model.course.Room;
import at.htl.model.enrollment.Enrollment;
import at.htl.model.member.Member;
import at.htl.model.member.Trainer;
import jakarta.persistence.PersistenceException;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class EnrollmentServiceTest {

    @Mock
    EnrollmentRepository enrollmentRepository;

    @InjectMocks
    EnrollmentService enrollmentService;

    private final LocalDateTime start = LocalDateTime.of(2027, 1, 4, 18, 0);
    private final CourseSession session = new CourseSession(
            new Course("Yoga", "Test", 60),
            new Trainer("Tina", "Trainer", "tina@test.at", LocalDate.of(1990, 1, 1), "Yoga"),
            new Room("Raum 1", 20),
            start, start.plusHours(1), 2);
    private final Member member = new Member("Max", "Muster", "max@test.at", LocalDate.of(2000, 1, 1),
            "M-00001", LocalDate.of(2026, 1, 1));

    private void sessionAndMemberExist() {
        when(enrollmentRepository.findSession(10L)).thenReturn(Optional.of(session));
        when(enrollmentRepository.findMember(1L)).thenReturn(Optional.of(member));
    }

    @Test
    void book_valid_persistsAndFlushes() {
        sessionAndMemberExist();
        when(enrollmentRepository.exists(1L, 10L)).thenReturn(false);
        when(enrollmentRepository.hasContractActiveOn(1L, start.toLocalDate())).thenReturn(true);
        when(enrollmentRepository.countBySession(10L)).thenReturn(1L);

        enrollmentService.book(10L, new BookEnrollmentDto(1L));

        var order = inOrder(enrollmentRepository);
        order.verify(enrollmentRepository).persist(any(Enrollment.class));
        order.verify(enrollmentRepository).flush();
    }

    @Test
    void book_alreadyEnrolled_throwsBusinessException() {
        sessionAndMemberExist();
        when(enrollmentRepository.exists(1L, 10L)).thenReturn(true);

        assertThrows(BusinessException.class, () -> enrollmentService.book(10L, new BookEnrollmentDto(1L)));
        verify(enrollmentRepository, never()).persist(any());
    }

    @Test
    void book_duplicateRejectedByDatabase_exceptionIsPassedOn() {
        sessionAndMemberExist();
        when(enrollmentRepository.exists(1L, 10L)).thenReturn(false);
        when(enrollmentRepository.hasContractActiveOn(1L, start.toLocalDate())).thenReturn(true);
        when(enrollmentRepository.countBySession(10L)).thenReturn(0L);
        doThrow(new PersistenceException("duplicate key")).when(enrollmentRepository).flush();

        assertThrows(PersistenceException.class, () -> enrollmentService.book(10L, new BookEnrollmentDto(1L)));
    }

    @Test
    void book_inactiveMember_throwsBusinessException() {
        member.setActive(false);
        sessionAndMemberExist();
        when(enrollmentRepository.exists(1L, 10L)).thenReturn(false);

        assertThrows(BusinessException.class, () -> enrollmentService.book(10L, new BookEnrollmentDto(1L)));
        verify(enrollmentRepository, never()).persist(any());
    }

    @Test
    void book_noContractOnSessionDay_throwsBusinessException() {
        sessionAndMemberExist();
        when(enrollmentRepository.exists(1L, 10L)).thenReturn(false);
        when(enrollmentRepository.hasContractActiveOn(1L, start.toLocalDate())).thenReturn(false);

        assertThrows(BusinessException.class, () -> enrollmentService.book(10L, new BookEnrollmentDto(1L)));
        verify(enrollmentRepository, never()).persist(any());
    }

    @Test
    void book_fullSession_throwsBusinessException() {
        sessionAndMemberExist();
        when(enrollmentRepository.exists(1L, 10L)).thenReturn(false);
        when(enrollmentRepository.hasContractActiveOn(1L, start.toLocalDate())).thenReturn(true);
        when(enrollmentRepository.countBySession(10L)).thenReturn(2L);

        assertThrows(BusinessException.class, () -> enrollmentService.book(10L, new BookEnrollmentDto(1L)));
        verify(enrollmentRepository, never()).persist(any());
    }

    @Test
    void book_unknownSession_throwsNotFound() {
        when(enrollmentRepository.findSession(10L)).thenReturn(Optional.empty());

        assertThrows(NotFoundException.class, () -> enrollmentService.book(10L, new BookEnrollmentDto(1L)));
    }

    @Test
    void cancel_existingEnrollment_removesIt() {
        sessionAndMemberExist();
        Enrollment enrollment = new Enrollment(member, session, start.minusDays(1));
        when(enrollmentRepository.findById(1L, 10L)).thenReturn(Optional.of(enrollment));

        enrollmentService.cancel(10L, 1L);

        verify(enrollmentRepository).remove(enrollment);
    }

    @Test
    void cancel_notEnrolled_throwsNotFound() {
        sessionAndMemberExist();
        when(enrollmentRepository.findById(1L, 10L)).thenReturn(Optional.empty());

        assertThrows(NotFoundException.class, () -> enrollmentService.cancel(10L, 1L));
    }
}
