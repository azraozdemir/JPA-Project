package at.htl.workloads.member;

import at.htl.model.member.Trainer;

import java.time.LocalDate;

public record TrainerDto(
        Long id,
        String firstName,
        String lastName,
        String email,
        LocalDate birthDate,
        boolean active,
        String specialization) {

    public static TrainerDto from(Trainer trainer) {
        return new TrainerDto(trainer.getId(), trainer.getFirstName(), trainer.getLastName(), trainer.getEmail(),
                trainer.getBirthDate(), trainer.isActive(), trainer.getSpecialization());
    }
}
