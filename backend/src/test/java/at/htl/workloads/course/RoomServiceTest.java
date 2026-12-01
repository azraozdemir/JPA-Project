package at.htl.workloads.course;

import at.htl.error.BusinessException;
import at.htl.error.NotFoundException;
import at.htl.model.course.Room;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * VORLAGE Unit-Test (#4): testet einen Service ohne Quarkus und ohne Datenbank.
 * <ul>
 *   <li>{@code @ExtendWith(MockitoExtension.class)} – reines JUnit mit Mockito, <b>kein</b> {@code @QuarkusTest}</li>
 *   <li>{@code @Mock} für jedes Repository bzw. jeden anderen Service, den der Service im Konstruktor bekommt</li>
 *   <li>{@code @InjectMocks} erzeugt den Service über seinen Konstruktor
 *       (alternativ: {@code new RoomService(roomRepository)} in einer {@code @BeforeEach}-Methode)</li>
 *   <li><b>Keine</b> Quarkus-Mockito-Integration (deren Mock-Annotation für {@code @QuarkusTest} verwenden wir nicht)</li>
 * </ul>
 * Pro Test: Verhalten der Mocks mit {@code when(...)} festlegen, Service aufrufen,
 * Ergebnis prüfen und ggf. mit {@code verify(...)} kontrollieren, was ans Repository ging.
 */
@ExtendWith(MockitoExtension.class)
class RoomServiceTest {

    @Mock
    RoomRepository roomRepository;

    @InjectMocks
    RoomService roomService;

    @Test
    void findAll_mapsEntitiesToDtos() {
        when(roomRepository.findAll()).thenReturn(List.of(new Room("Yoga-Raum", 20)));

        List<RoomDto> rooms = roomService.findAll();

        assertEquals(1, rooms.size());
        assertEquals("Yoga-Raum", rooms.getFirst().name());
        assertEquals(20, rooms.getFirst().capacity());
    }

    @Test
    void findById_unknownId_throwsNotFound() {
        when(roomRepository.findById(42L)).thenReturn(Optional.empty());

        assertThrows(NotFoundException.class, () -> roomService.findById(42L));
    }

    @Test
    void create_newName_persistsRoom() {
        when(roomRepository.existsByName("Spinning")).thenReturn(false);

        RoomDto created = roomService.create(new CreateRoomDto("Spinning", 12));

        ArgumentCaptor<Room> saved = ArgumentCaptor.forClass(Room.class);
        verify(roomRepository).persist(saved.capture());
        assertEquals("Spinning", saved.getValue().getName());
        assertEquals(12, saved.getValue().getCapacity());
        assertEquals("Spinning", created.name());
    }

    @Test
    void create_duplicateName_throwsBusinessExceptionAndPersistsNothing() {
        when(roomRepository.existsByName("Spinning")).thenReturn(true);

        assertThrows(BusinessException.class,
                () -> roomService.create(new CreateRoomDto("Spinning", 12)));
        verify(roomRepository, never()).persist(any());
    }
}
