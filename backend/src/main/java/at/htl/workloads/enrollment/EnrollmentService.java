package at.htl.workloads.enrollment;

import at.htl.error.BusinessException;
import at.htl.error.NotFoundException;
import at.htl.model.course.CourseSession;
import at.htl.model.enrollment.Enrollment;
import at.htl.model.member.Member;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.transaction.Transactional;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;

import java.time.LocalDateTime;
import java.util.List;

@ApplicationScoped
public class EnrollmentService {

    private final EnrollmentRepository enrollmentRepository;

    public EnrollmentService(EnrollmentRepository enrollmentRepository) {
        this.enrollmentRepository = enrollmentRepository;
    }

    @Transactional
    public EnrollmentDto book(@NotNull Long sessionId, @Valid @NotNull BookEnrollmentDto dto) {
        CourseSession session = getSession(sessionId);
        Member member = getMember(dto.memberId());

        if (enrollmentRepository.exists(dto.memberId(), sessionId)) {
            throw new BusinessException("Mitglied ist für diesen Termin bereits angemeldet");
        }
        if (!member.isActive()) {
            throw new BusinessException("Mitglied ist nicht aktiv");
        }
        if (!enrollmentRepository.hasContractActiveOn(dto.memberId(), session.getStartTime().toLocalDate())) {
            throw new BusinessException("Mitglied hat am Tag des Termins keinen aktiven Vertrag");
        }
        if (enrollmentRepository.countBySession(sessionId) >= session.getMaxParticipants()) {
            throw new BusinessException("Termin ist ausgebucht");
        }

        Enrollment enrollment = new Enrollment(member, session, LocalDateTime.now());
        enrollmentRepository.persist(enrollment);
        enrollmentRepository.flush();
        return EnrollmentDto.from(enrollment);
    }

    @Transactional
    public void cancel(@NotNull Long sessionId, @NotNull Long memberId) {
        getSession(sessionId);
        getMember(memberId);
        Enrollment enrollment = enrollmentRepository.findById(memberId, sessionId)
                .orElseThrow(() -> new NotFoundException(
                        "Mitglied " + memberId + " ist für Termin " + sessionId + " nicht angemeldet"));
        enrollmentRepository.remove(enrollment);
    }

    public List<MemberEnrollmentDto> findByMember(@NotNull Long memberId) {
        getMember(memberId);
        return enrollmentRepository.findByMember(memberId);
    }

    private CourseSession getSession(Long id) {
        return enrollmentRepository.findSession(id).orElseThrow(() -> NotFoundException.of("Kurstermin", id));
    }

    private Member getMember(Long id) {
        return enrollmentRepository.findMember(id).orElseThrow(() -> NotFoundException.of("Mitglied", id));
    }
}
