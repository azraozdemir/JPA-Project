package at.htl.workloads.course;

import at.htl.error.BusinessException;
import at.htl.error.NotFoundException;
import at.htl.model.course.Room;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.transaction.Transactional;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;

import java.util.List;

@ApplicationScoped
public class RoomService {

    private final RoomRepository roomRepository;

    public RoomService(RoomRepository roomRepository) {
        this.roomRepository = roomRepository;
    }

    public List<RoomDto> findAll() {
        return roomRepository.findAll().stream()
                .map(RoomDto::from)
                .toList();
    }

    public RoomDto findById(@NotNull Long id) {
        return roomRepository.findById(id)
                .map(RoomDto::from)
                .orElseThrow(() -> NotFoundException.of("Raum", id));
    }

    @Transactional
    public RoomDto create(@Valid @NotNull CreateRoomDto dto) {
       if (roomRepository.existsByName(dto.name())) {
            throw new BusinessException("Raum mit dem Namen '" + dto.name() + "' existiert bereits");
        }
        Room room = new Room(dto.name(), dto.capacity());
        roomRepository.persist(room);
        return RoomDto.from(room);
    }
}
