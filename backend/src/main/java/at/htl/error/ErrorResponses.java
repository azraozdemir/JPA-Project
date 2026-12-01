package at.htl.error;

import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.Response;

/**
 * Baut die JSON-Antwort im einheitlichen Fehlerformat.
 */
final class ErrorResponses {

    private ErrorResponses() {
    }

    static Response of(int status, String message) {
        return Response.status(status)
                .type(MediaType.APPLICATION_JSON)
                .entity(new ErrorDto(status, message))
                .build();
    }
}
