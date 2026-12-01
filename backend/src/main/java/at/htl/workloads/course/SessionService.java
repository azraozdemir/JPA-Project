package at.htl.workloads.course;

import at.htl.error.BusinessException;
import at.htl.error.NotFoundException;
import at.htl.model.course.Course;
import at.htl.model.course.CourseSession;
import at.htl.model.course.Room;
import at.htl.model.member.Trainer;
import at.htl.workloads.member.TrainerRepository;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.transaction.Transactional;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import jakarta.ws.rs.BadRequestException;

import java.time.LocalDate;
import java.util.List;

@ApplicationScoped
public class SessionService {

    private final SessionRepository sessionRepository;
    private final CourseRepository courseRepository;
    private final RoomRepository roomRepository;
    private final TrainerRepository trainerRepository;

    public SessionService(SessionRepository sessionRepository, CourseRepository courseRepository,
                          RoomRepository roomRepository, TrainerRepository trainerRepository) {
        this.sessionRepository = sessionRepository;
        this.courseRepository = courseRepository;
        this.roomRepository = roomRepository;
        this.trainerRepository = trainerRepository;
    }

    public List<SessionDto> findSessions(LocalDate from, LocalDate to) {
        if (from != null && to != null && from.isAfter(to)) {
            throw new BadRequestException("from darf nicht nach to liegen");
        }
        return sessionRepository.findSessions(
                from != null ? from.atStartOfDay() : null,
                to != null ? to.plusDays(1).atStartOfDay() : null);
    }

    @Transactional
    public SessionDto create(@Valid @NotNull CreateSessionDto dto) {
        Course course = courseRepository.findById(dto.courseId())
                .orElseThrow(() -> NotFoundException.of("Kurs", dto.courseId()));
        // Raum und Trainer sperren, damit zwei gleichzeitige Anfragen nicht beide "frei" sehen
        Room room = roomRepository.findByIdForUpdate(dto.roomId())
                .orElseThrow(() -> NotFoundException.of("Raum", dto.roomId()));
        Trainer trainer = trainerRepository.findByIdForUpdate(dto.trainerId())
                .orElseThrow(() -> NotFoundException.of("Trainer", dto.trainerId()));

        if (!trainer.isActive()) {
            throw new BusinessException("Trainer ist deaktiviert und kann keine Kurstermine leiten");
        }
        if (dto.maxParticipants() > room.getCapacity()) {
            throw new BusinessException("maxParticipants (" + dto.maxParticipants()
                    + ") ist größer als die Kapazität des Raums (" + room.getCapacity() + ")");
        }
        if (sessionRepository.roomIsBusy(room.getId(), dto.startTime(), dto.endTime())) {
            throw new BusinessException("Raum '" + room.getName() + "' ist in diesem Zeitraum bereits belegt");
        }
        if (sessionRepository.trainerIsBusy(trainer.getId(), dto.startTime(), dto.endTime())) {
            throw new BusinessException("Trainer ist in diesem Zeitraum bereits bei einem anderen Termin eingeteilt");
        }

        CourseSession session = new CourseSession(course, trainer, room, dto.startTime(), dto.endTime(),
                dto.maxParticipants());
        sessionRepository.persist(session);
        return sessionRepository.findSessionById(session.getId()).orElseThrow();
    }
}
