package at.htl.workloads.course;

import at.htl.error.BusinessException;
import at.htl.error.NotFoundException;
import at.htl.model.course.Room;
import jakarta.ws.rs.BadRequestException;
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

    @Test
    void create_withoutValidInput_throwsBadRequestAndPersistsNothing() {
        assertThrows(BadRequestException.class, () -> roomService.create(null));
        assertThrows(BadRequestException.class, () -> roomService.create(new CreateRoomDto(" ", 10)));
        assertThrows(BadRequestException.class, () -> roomService.create(new CreateRoomDto("Yoga", 0)));
        verify(roomRepository, never()).persist(any());
    }
}
