package com.kerk1v.traductor.servicio;

import java.util.ArrayList;
import java.util.List;

import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;

import com.kerk1v.traductor.api.Consumo;
import com.kerk1v.traductor.api.SolicitudInvalidaException;
import com.kerk1v.traductor.api.TraduccionRequest;
import com.kerk1v.traductor.api.TraduccionResponse;

/**
 * Valida la petición y orquesta la traducción con Gemini.
 */
@ApplicationScoped
public class TraductorService {

    private final GeminiTraductor gemini;
    private final GeminiConfig config;

    @Inject
    public TraductorService(GeminiTraductor gemini, GeminiConfig config) {
        this.gemini = gemini;
        this.config = config;
    }

    public TraduccionResponse traducir(TraduccionRequest peticion) {
        List<String> errores = validar(peticion);
        if (!errores.isEmpty()) {
            throw new SolicitudInvalidaException(errores);
        }

        String nombre = peticion.nombre().strip();
        int longitudTicket = peticion.longitudMaximaTicket() != null
                ? peticion.longitudMaximaTicket()
                : config.ticketMaxLength();

        ResultadoTraduccion resultado = gemini.traducir(nombre, longitudTicket);

        Consumo consumo = resultado.consumo();
        return new TraduccionResponse(nombre, resultado.completa(), resultado.ticket(), resultado.modelo(), consumo,
                resultado.metricas());
    }

    private static List<String> validar(TraduccionRequest peticion) {
        List<String> errores = new ArrayList<>();
        if (peticion == null) {
            errores.add("El cuerpo de la petición es obligatorio y debe ser un objeto JSON.");
            return errores;
        }
        if (peticion.nombre() == null || peticion.nombre().isBlank()) {
            errores.add("El campo 'nombre' es obligatorio y no puede estar vacío.");
        } else if (peticion.nombre().strip().length() > GeminiTraductor.MAX_NOMBRE) {
            errores.add("El campo 'nombre' no puede superar los " + GeminiTraductor.MAX_NOMBRE + " caracteres.");
        }
        if (peticion.longitudMaximaTicket() != null
                && (peticion.longitudMaximaTicket() < GeminiTraductor.MIN_LONGITUD_TICKET
                        || peticion.longitudMaximaTicket() > GeminiTraductor.MAX_LONGITUD_TICKET)) {
            errores.add("El campo 'longitudMaximaTicket' debe estar entre "
                    + GeminiTraductor.MIN_LONGITUD_TICKET + " y " + GeminiTraductor.MAX_LONGITUD_TICKET + ".");
        }
        return errores;
    }
}
