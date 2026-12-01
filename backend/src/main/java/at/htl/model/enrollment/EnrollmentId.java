package at.htl.model.enrollment;

import jakarta.persistence.Embeddable;

import java.io.Serializable;
import java.util.Objects;

/**
 * Zusammengesetzter Schlüssel von {@link Enrollment}: {@code (member_id, session_id)}.
 * Die Werte werden über {@code @MapsId} aus den Beziehungen übernommen.
 */
@Embeddable
public class EnrollmentId implements Serializable {

    private Long memberId;

    private Long sessionId;

    protected EnrollmentId() {
    }

    public EnrollmentId(Long memberId, Long sessionId) {
        this.memberId = memberId;
        this.sessionId = sessionId;
    }

    public Long getMemberId() {
        return memberId;
    }

    public Long getSessionId() {
        return sessionId;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) {
            return true;
        }
        if (!(o instanceof EnrollmentId other)) {
            return false;
        }
        return Objects.equals(memberId, other.memberId)
                && Objects.equals(sessionId, other.sessionId);
    }

    @Override
    public int hashCode() {
        return Objects.hash(memberId, sessionId);
    }
}
