package com.kerk1v.traductor.api;

import jakarta.inject.Inject;
import jakarta.ws.rs.Consumes;
import jakarta.ws.rs.POST;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.Produces;
import jakarta.ws.rs.core.MediaType;

import org.eclipse.microprofile.openapi.annotations.Operation;
import org.eclipse.microprofile.openapi.annotations.media.Content;
import org.eclipse.microprofile.openapi.annotations.media.Schema;
import org.eclipse.microprofile.openapi.annotations.responses.APIResponse;
import org.eclipse.microprofile.openapi.annotations.tags.Tag;

import com.kerk1v.traductor.servicio.TraductorService;

/**
 * Endpoint principal del servicio.
 */
@Path("/api/v1/traducciones")
@Produces(MediaType.APPLICATION_JSON)
@Consumes(MediaType.APPLICATION_JSON)
@Tag(name = "Traducciones", description = "Traducción de descripciones de productos de supermercado del español al catalán y al euskera")
public class TraduccionResource {

    private final TraductorService traductor;

    @Inject
    public TraduccionResource(TraductorService traductor) {
        this.traductor = traductor;
    }

    @POST
    @Operation(
            summary = "Traduce una descripción de producto de supermercado",
            description = "Recibe la descripción completa en español y devuelve la traducción completa y una versión "
                    + "abreviada para el tique de TPV, ambas en catalán y en euskera, usando Google Gemini Flash.")
    @APIResponse(responseCode = "200", description = "Traducción generada",
            content = @Content(schema = @Schema(implementation = TraduccionResponse.class)))
    @APIResponse(responseCode = "400", description = "Petición inválida (falta 'descripcion', longitudes fuera de rango, JSON mal formado)",
            content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    @APIResponse(responseCode = "502", description = "Error del proveedor de traducción (Gemini rechazó la petición o devolvió una respuesta no válida)",
            content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    @APIResponse(responseCode = "503", description = "Servicio no disponible: falta GEMINI_API_KEY o Gemini está saturado",
            content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    @APIResponse(responseCode = "504", description = "Tiempo de espera agotado llamando a Gemini",
            content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    public TraduccionResponse traducir(TraduccionRequest peticion) {
        return traductor.traducir(peticion);
    }
}
