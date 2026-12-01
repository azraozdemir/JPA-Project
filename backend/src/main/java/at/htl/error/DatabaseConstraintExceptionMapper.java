package at.htl.error;

import jakarta.persistence.PersistenceException;
import jakarta.ws.rs.core.Response;
import jakarta.ws.rs.ext.ExceptionMapper;
import jakarta.ws.rs.ext.Provider;
import org.hibernate.exception.ConstraintViolationException;
import org.jboss.logging.Logger;

/**
 * Verletzung eines Datenbank-Constraints (Primärschlüssel, Unique, Fremdschlüssel, Not Null) → 409.
 * Andere Datenbankfehler bleiben 500.
 */
@Provider
public class DatabaseConstraintExceptionMapper implements ExceptionMapper<PersistenceException> {

    private static final Logger LOG = Logger.getLogger(DatabaseConstraintExceptionMapper.class);

    @Override
    public Response toResponse(PersistenceException exception) {
        ConstraintViolationException violation = findConstraintViolation(exception);
        if (violation != null) {
            String constraint = violation.getConstraintName();
            String message = constraint == null
                    ? "Datenbank-Constraint verletzt"
                    : "Datenbank-Constraint verletzt: " + constraint;
            return ErrorResponses.of(409, message);
        }
        LOG.error("Unerwarteter Datenbankfehler", exception);
        return ErrorResponses.of(500, "Interner Datenbankfehler");
    }

    static ConstraintViolationException findConstraintViolation(Throwable exception) {
        for (Throwable t = exception; t != null; t = t.getCause()) {
            if (t instanceof ConstraintViolationException violation) {
                return violation;
            }
        }
        return null;
    }
}
