package at.htl.workloads.course;

import at.htl.error.BusinessException;
import at.htl.error.NotFoundException;
import at.htl.model.course.Room;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.transaction.Transactional;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import jakarta.ws.rs.BadRequestException;

import java.time.LocalDateTime;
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

    public List<RoomDto> findAvailable(LocalDateTime start, LocalDateTime end, Integer minCapacity) {
        if (start == null || end == null) {
            throw new BadRequestException("start und end sind Pflichtparameter");
        }
        if (!start.isBefore(end)) {
            throw new BadRequestException("start muss vor end liegen");
        }
        if (minCapacity != null && minCapacity < 0) {
            throw new BadRequestException("minCapacity darf nicht negativ sein");
        }
        return roomRepository.findAvailable(start, end, minCapacity != null ? minCapacity : 0).stream()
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
        if (dto == null || dto.name() == null || dto.name().isBlank() || dto.capacity() <= 0) {
            throw new BadRequestException("Ein Raum braucht einen Namen und eine Kapazität größer als 0");
        }
        if (roomRepository.existsByName(dto.name())) {
            throw new BusinessException("Raum mit dem Namen '" + dto.name() + "' existiert bereits");
        }
        Room room = new Room(dto.name(), dto.capacity());
        roomRepository.persist(room);
        return RoomDto.from(room);
    }
}
