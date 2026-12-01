package at.htl.model.enrollment;

import at.htl.model.course.CourseSession;
import at.htl.model.member.Member;
import jakarta.persistence.Column;
import jakarta.persistence.EmbeddedId;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.MapsId;

import java.time.LocalDateTime;

/**
 * Anmeldung eines Mitglieds zu einem Kurstermin. Tabelle {@code gymflow.enrollment}.
 * Primärschlüssel {@code (member_id, session_id)}, beide zugleich Fremdschlüssel.
 * Der Primärschlüssel verhindert Doppelbuchungen in der Datenbank.
 * Neue Anmeldungen immer mit {@code persist()} speichern, nie mit {@code merge()}
 * ({@code merge()} würde eine bestehende Anmeldung überschreiben).
 */
@Entity
public class Enrollment {

    @EmbeddedId
    private EnrollmentId id;

    @MapsId("memberId")
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    private Member member;

    @MapsId("sessionId")
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    private CourseSession session;

    @Column(nullable = false)
    private LocalDateTime enrolledAt;

    protected Enrollment() {
    }

    public Enrollment(Member member, CourseSession session, LocalDateTime enrolledAt) {
        this.id = new EnrollmentId(member.getId(), session.getId());
        this.member = member;
        this.session = session;
        this.enrolledAt = enrolledAt;
    }

    public EnrollmentId getId() {
        return id;
    }

    public Member getMember() {
        return member;
    }

    public CourseSession getSession() {
        return session;
    }

    public LocalDateTime getEnrolledAt() {
        return enrolledAt;
    }
}
