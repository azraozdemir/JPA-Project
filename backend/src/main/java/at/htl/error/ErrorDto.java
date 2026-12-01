package at.htl.error;

/**
 * Einheitliches Fehlerformat aller Endpoints: {@code { "status": <Code>, "message": "<Text>" }}.
 */
public record ErrorDto(int status, String message) {
}
