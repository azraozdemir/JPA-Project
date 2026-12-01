package at.htl.error;

import jakarta.persistence.PersistenceException;
import jakarta.ws.rs.core.Response;
import org.hibernate.exception.ConstraintViolationException;
import org.junit.jupiter.api.Test;

import java.sql.SQLException;

import static org.junit.jupiter.api.Assertions.assertEquals;

class DatabaseConstraintExceptionMapperTest {

    private final DatabaseConstraintExceptionMapper mapper = new DatabaseConstraintExceptionMapper();

    @Test
    void duplicatePrimaryKey_returns409() {
        ConstraintViolationException duplicate = new ConstraintViolationException(
                "duplicate key", new SQLException("duplicate key"), "enrollment_pkey");

        Response response = mapper.toResponse(new PersistenceException("flush failed", duplicate));

        assertEquals(409, response.getStatus());
        ErrorDto body = (ErrorDto) response.getEntity();
        assertEquals(409, body.status());
    }
}
