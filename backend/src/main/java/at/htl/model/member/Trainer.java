package at.htl.model.member;

import jakarta.persistence.Entity;

import java.time.LocalDate;

@Entity
public class Trainer extends Person {

    private String specialization;

    protected Trainer() {
    }

    public Trainer(String firstName, String lastName, String email, LocalDate birthDate,
                   String specialization) {
        super(firstName, lastName, email, birthDate);
        this.specialization = specialization;
    }

    public String getSpecialization() {
        return specialization;
    }

    public void setSpecialization(String specialization) {
        this.specialization = specialization;
    }
}
