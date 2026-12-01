package at.htl.error;

/**
 * Verstoß gegen eine Geschäftsregel, z. B. doppelte E-Mail, Doppelbuchung oder
 * Änderung eines verwendeten Tarifs → 409.
 */
public class BusinessException extends RuntimeException {

    public BusinessException(String message) {
        super(message);
    }
}
