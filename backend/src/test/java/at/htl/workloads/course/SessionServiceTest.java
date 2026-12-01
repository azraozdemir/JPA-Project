 package at.htl.workloads.course;

import at.htl.error.BusinessException;
import at.htl.error.NotFoundException;
import at.htl.model.course.Course;
import at.htl.model.course.CourseSession;
import at.htl.model.course.Room;
import at.htl.model.member.Trainer;
import at.htl.workloads.member.TrainerRepository;
import jakarta.ws.rs.BadRequestException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class SessionServiceTest {

    private static final LocalDateTime START = LocalDateTime.of(2030, 1, 10, 10, 0);
    private static final LocalDateTime END = START.plusHours(1);

    @Mock
    SessionRepository sessionRepository;
    @Mock
    CourseRepository courseRepository;
    @Mock
    RoomRepository roomRepository;
    @Mock
    TrainerRepository trainerRepository;

    @InjectMocks
    SessionService sessionService;

    private Room room;
    private Trainer trainer;

    @BeforeEach
    void setUp() {
        room = new Room("Yoga-Raum", 10);
        trainer = new Trainer("Tom", "Coach", "tom@test.at", null, null);
    }

    private void stubExistingEntities() {
        when(courseRepository.findById(1L)).thenReturn(Optional.of(new Course("Yoga", null, 60)));
        when(roomRepository.findByIdForUpdate(2L)).thenReturn(Optional.of(room));
        when(trainerRepository.findByIdForUpdate(3L)).thenReturn(Optional.of(trainer));
    }

    private CreateSessionDto dto(int maxParticipants) {
        return new CreateSessionDto(1L, 3L, 2L, START, END, maxParticipants);
    }

    @Test
    void create_freeRoomAndTrainer_persistsSession() {
        stubExistingEntities();
        SessionDto expected = new SessionDto(7L, 1L, "Yoga", 3L, "Tom Coach", 2L, "Yoga-Raum", START, END, 8, 0, 8);
        when(sessionRepository.findSessionById(any())).thenReturn(Optional.of(expected));

        SessionDto created = sessionService.create(dto(8));

        verify(sessionRepository).persist(any(CourseSession.class));
        assertEquals(expected, created);
    }

    @Test
    void create_roomBusy_throwsBusinessException() {
        stubExistingEntities();
        when(sessionRepository.roomIsBusy(any(), any(), any())).thenReturn(true);

        assertThrows(BusinessException.class, () -> sessionService.create(dto(8)));
        verify(sessionRepository, never()).persist(any());
    }

    @Test
    void create_trainerBusy_throwsBusinessException() {
        stubExistingEntities();
        when(sessionRepository.roomIsBusy(any(), any(), any())).thenReturn(false);
        when(sessionRepository.trainerIsBusy(any(), any(), any())).thenReturn(true);

        assertThrows(BusinessException.class, () -> sessionService.create(dto(8)));
        verify(sessionRepository, never()).persist(any());
    }

    @Test
    void create_inactiveTrainer_throwsBusinessException() {
        stubExistingEntities();
        trainer.setActive(false);

        assertThrows(BusinessException.class, () -> sessionService.create(dto(8)));
        verify(sessionRepository, never()).persist(any());
    }

    @Test
    void create_moreParticipantsThanRoomCapacity_throwsBusinessException() {
        stubExistingEntities();

        assertThrows(BusinessException.class, () -> sessionService.create(dto(11)));
        verify(sessionRepository, never()).persist(any());
    }

    @Test
    void create_unknownCourse_throwsNotFound() {
        when(courseRepository.findById(1L)).thenReturn(Optional.empty());

        assertThrows(NotFoundException.class, () -> sessionService.create(dto(8)));
    }

    @Test
    void findSessions_convertsDatesToInclusiveDayRange() {
        when(sessionRepository.findSessions(any(), any())).thenReturn(List.of());

        sessionService.findSessions(LocalDate.of(2030, 1, 10), LocalDate.of(2030, 1, 12));

        verify(sessionRepository).findSessions(LocalDateTime.of(2030, 1, 10, 0, 0), LocalDateTime.of(2030, 1, 13, 0, 0));
    }

    @Test
    void findSessions_fromAfterTo_throwsBadRequest() {
        assertThrows(BadRequestException.class,
                () -> sessionService.findSessions(LocalDate.of(2030, 1, 12), LocalDate.of(2030, 1, 10)));
    }
}
