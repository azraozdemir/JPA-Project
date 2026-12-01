package at.htl.workloads.course;

import at.htl.error.BusinessException;
import at.htl.error.NotFoundException;
import at.htl.model.course.Room;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.transaction.Transactional;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;

import java.util.List;

/**
 * Vorlage für einen Service: Abhängigkeiten per <b>Konstruktor-Injection</b>, damit der Service
 * im Unit-Test ohne Quarkus mit Mockito erzeugt werden kann (#4). Geschäftsregeln werden hier
 * geprüft und als {@link BusinessException} (409) bzw. {@link NotFoundException} (404) gemeldet.
 * <p>
 * Eingaben werden auch hier per Bean Validation geprüft ({@code @Valid @NotNull} an den Parametern),
 * nicht nur in der Resource – so gelten die Regeln auch, wenn ein anderer Service diesen aufruft
 * (Verstoß → {@code ConstraintViolationException} → 400).
 */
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
        // Stufe 1: Geschäftsregel prüfen → verständliche 409-Meldung.
        // Stufe 2: Unique-Constraint auf room.name fängt gleichzeitige Anfragen ab
        //          (Constraint-Verletzung → 409 über DatabaseConstraintExceptionMapper).
        if (roomRepository.existsByName(dto.name())) {
            throw new BusinessException("Raum mit dem Namen '" + dto.name() + "' existiert bereits");
        }
        Room room = new Room(dto.name(), dto.capacity());
        roomRepository.persist(room);
        return RoomDto.from(room);
    }
}
