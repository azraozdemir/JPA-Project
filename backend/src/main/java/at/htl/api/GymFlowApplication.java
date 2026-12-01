package at.htl.api;

import jakarta.ws.rs.ApplicationPath;
import jakarta.ws.rs.core.Application;
import org.eclipse.microprofile.openapi.annotations.OpenAPIDefinition;
import org.eclipse.microprofile.openapi.annotations.info.Info;

/**
 * Legt das gemeinsame Präfix {@code /api} für alle REST-Endpoints fest.
 * Resources geben ihren Pfad deshalb ohne {@code /api} an, z. B. {@code @Path("/rooms")}.
 */
@ApplicationPath("/api")
@OpenAPIDefinition(info = @Info(
        title = "GymFlow API",
        version = "1.0",
        description = "Fitnessstudio-Verwaltung (DBI JPA.05)"))
public class GymFlowApplication extends Application {
}
