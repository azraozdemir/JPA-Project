package at.htl.error;

/**
 * Die angefragte Ressource existiert nicht → 404.
 */
public class NotFoundException extends RuntimeException {

    public NotFoundException(String message) {
        super(message);
    }

    public static NotFoundException of(String entity, Object id) {
        return new NotFoundException(entity + " mit ID " + id + " existiert nicht");
    }
}
