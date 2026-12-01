package at.htl.workloads.member;

import at.htl.error.BusinessException;
import at.htl.error.NotFoundException;
import at.htl.model.member.Member;
import at.htl.model.member.Trainer;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class TrainerServiceTest {

    @Mock
    TrainerRepository trainerRepository;

    @Mock
    PersonRepository personRepository;

    @InjectMocks
    TrainerService trainerService;

    private static Trainer trainer() {
        return new Trainer("Tom", "Trainer", "tom@test.at", LocalDate.of(1990, 1, 1), "Yoga");
    }

    @Test
    void findAll_mapsActiveTrainers() {
        when(trainerRepository.findAllActive()).thenReturn(List.of(trainer()));

        List<TrainerDto> trainers = trainerService.findAll();

        assertEquals(1, trainers.size());
        assertEquals("Yoga", trainers.getFirst().specialization());
    }

    @Test
    void findById_unknownId_throwsNotFound() {
        when(trainerRepository.findById(42L)).thenReturn(Optional.empty());

        assertThrows(NotFoundException.class, () -> trainerService.findById(42L));
    }

    @Test
    void create_persistsTrainerWithNormalizedEmail() {
        when(personRepository.findByEmail("neu@test.at")).thenReturn(Optional.empty());

        TrainerDto created = trainerService.create(
                new TrainerInputDto("Neu", "Trainer", " Neu@Test.at", null, "Spinning"));

        ArgumentCaptor<Trainer> saved = ArgumentCaptor.forClass(Trainer.class);
        verify(trainerRepository).persist(saved.capture());
        assertEquals("neu@test.at", saved.getValue().getEmail());
        assertEquals("Spinning", saved.getValue().getSpecialization());
        assertTrue(created.active());
    }

    @Test
    void create_emailUsedByMember_throwsBusinessExceptionAndPersistsNothing() {
        // Member und Trainer teilen sich die E-Mail-Spalte in person
        Member member = mock(Member.class);
        when(member.getId()).thenReturn(5L);
        when(personRepository.findByEmail("doppelt@test.at")).thenReturn(Optional.of(member));

        assertThrows(BusinessException.class, () -> trainerService.create(
                new TrainerInputDto("Neu", "Trainer", "doppelt@test.at", null, null)));
        verify(trainerRepository, never()).persist(any());
    }

    @Test
    void update_changesSpecialization() {
        Trainer trainer = trainer();
        when(trainerRepository.findById(1L)).thenReturn(Optional.of(trainer));
        when(personRepository.findByEmail("tom@test.at")).thenReturn(Optional.empty());

        TrainerDto updated = trainerService.update(1L,
                new TrainerInputDto("Tom", "Trainer", "tom@test.at", null, "Pilates"));

        assertEquals("Pilates", trainer.getSpecialization());
        assertEquals("Pilates", updated.specialization());
    }

    @Test
    void delete_unknownId_throwsNotFound() {
        when(trainerRepository.findById(42L)).thenReturn(Optional.empty());

        assertThrows(NotFoundException.class, () -> trainerService.delete(42L));
    }

    @Test
    void delete_withoutSessions_removesTrainer() {
        Trainer trainer = trainer();
        when(trainerRepository.findById(1L)).thenReturn(Optional.of(trainer));
        when(trainerRepository.hasFutureSessions(eq(1L), any())).thenReturn(false);
        when(trainerRepository.hasSessions(1L)).thenReturn(false);

        trainerService.delete(1L);

        verify(trainerRepository).remove(trainer);
    }

    @Test
    void delete_onlyPastSessions_deactivatesTrainer() {
        Trainer trainer = trainer();
        when(trainerRepository.findById(1L)).thenReturn(Optional.of(trainer));
        when(trainerRepository.hasFutureSessions(eq(1L), any())).thenReturn(false);
        when(trainerRepository.hasSessions(1L)).thenReturn(true);

        trainerService.delete(1L);

        assertFalse(trainer.isActive());
        verify(trainerRepository, never()).remove(any());
    }

    @Test
    void delete_futureSessions_throwsBusinessException() {
        Trainer trainer = trainer();
        when(trainerRepository.findById(1L)).thenReturn(Optional.of(trainer));
        when(trainerRepository.hasFutureSessions(eq(1L), any())).thenReturn(true);

        assertThrows(BusinessException.class, () -> trainerService.delete(1L));
        assertTrue(trainer.isActive());
        verify(trainerRepository, never()).remove(any());
    }
}
