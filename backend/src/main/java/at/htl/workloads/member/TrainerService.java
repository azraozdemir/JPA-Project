package at.htl.workloads.member;

import at.htl.error.BusinessException;
import at.htl.error.NotFoundException;
import at.htl.model.member.Trainer;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.transaction.Transactional;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;

import java.time.LocalDateTime;
import java.util.List;

@ApplicationScoped
public class TrainerService {

    private final TrainerRepository trainerRepository;
    private final PersonRepository personRepository;

    public TrainerService(TrainerRepository trainerRepository, PersonRepository personRepository) {
        this.trainerRepository = trainerRepository;
        this.personRepository = personRepository;
    }

    public List<TrainerDto> findAll() {
        return trainerRepository.findAllActive().stream()
                .map(TrainerDto::from)
                .toList();
    }

    public TrainerDto findById(@NotNull Long id) {
        return TrainerDto.from(getTrainer(id));
    }

    @Transactional
    public TrainerDto create(@Valid @NotNull TrainerInputDto dto) {
        String email = normalizeEmail(dto.email());
        ensureEmailFree(email, null);
        Trainer trainer = new Trainer(dto.firstName().trim(), dto.lastName().trim(), email, dto.birthDate(),
                dto.specialization());
        trainerRepository.persist(trainer);
        return TrainerDto.from(trainer);
    }

    @Transactional
    public TrainerDto update(@NotNull Long id, @Valid @NotNull TrainerInputDto dto) {
        Trainer trainer = getTrainer(id);
        String email = normalizeEmail(dto.email());
        ensureEmailFree(email, id);
        trainer.setFirstName(dto.firstName().trim());
        trainer.setLastName(dto.lastName().trim());
        trainer.setEmail(email);
        trainer.setBirthDate(dto.birthDate());
        trainer.setSpecialization(dto.specialization());
        trainerRepository.flush();
        return TrainerDto.from(trainer);
    }

    @Transactional
    public void delete(@NotNull Long id) {
        Trainer trainer = getTrainer(id);
        if (trainerRepository.hasFutureSessions(id, LocalDateTime.now())) {
            throw new BusinessException("Trainer leitet zukünftige Kurstermine und kann nicht gelöscht werden");
        }
        if (trainerRepository.hasSessions(id)) {
            trainer.setActive(false);
        } else {
            trainerRepository.remove(trainer);
        }
    }

    private Trainer getTrainer(Long id) {
        return trainerRepository.findById(id).orElseThrow(() -> NotFoundException.of("Trainer", id));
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
}
