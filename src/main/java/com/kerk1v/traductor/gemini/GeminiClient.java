package com.kerk1v.traductor.gemini;

import java.util.List;

import org.eclipse.microprofile.rest.client.inject.RegisterRestClient;

import jakarta.ws.rs.Consumes;
import jakarta.ws.rs.HeaderParam;
import jakarta.ws.rs.POST;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.PathParam;
import jakarta.ws.rs.Produces;
import jakarta.ws.rs.core.MediaType;

/**
 * Cliente REST de la API de Google Gemini ({@code generateContent}).
 * La URL base se configura con {@code quarkus.rest-client.gemini-api.url}.
 */
@RegisterRestClient(configKey = "gemini-api")
@Path("/v1beta/models")
public interface GeminiClient {

    @POST
    @Path("/{modelo}:generateContent")
    @Consumes(MediaType.APPLICATION_JSON)
    @Produces(MediaType.APPLICATION_JSON)
    GeminiResponse generarContenido(@PathParam("modelo") String modelo,
                                    @HeaderParam("x-goog-api-key") String apiKey,
                                    GeminiRequest peticion);
}
