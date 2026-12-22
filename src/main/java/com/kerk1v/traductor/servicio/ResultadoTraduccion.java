package com.kerk1v.traductor.servicio;

import com.kerk1v.traductor.api.Consumo;
import com.kerk1v.traductor.api.Metricas;
import com.kerk1v.traductor.api.TextosBilingues;

/**
 * Resultado interno de una traducción generada por Gemini.
 */
public record ResultadoTraduccion(TextosBilingues completa,
                                  TextosBilingues ticket,
                                  String modelo,
                                  Consumo consumo,
                                  Metricas metricas) {
}
