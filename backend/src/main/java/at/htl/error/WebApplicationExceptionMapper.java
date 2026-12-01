package at.htl.error;

import jakarta.ws.rs.WebApplicationException;
import jakarta.ws.rs.core.Response;
import jakarta.ws.rs.ext.ExceptionMapper;
import jakarta.ws.rs.ext.Provider;

/**
 * Fehler, die Quarkus REST selbst erzeugt (unbekannter Pfad, falsche HTTP-Methode,
 * ungültiges JSON, ungültiger Query-Parameter), ebenfalls im einheitlichen JSON-Format.
 */
@Provider
public class WebApplicationExceptionMapper implements ExceptionMapper<WebApplicationException> {

    @Override
    public Response toResponse(WebApplicationException exception) {
        int status = exception.getResponse().getStatus();
        return ErrorResponses.of(status, exception.getMessage());
    }
}
