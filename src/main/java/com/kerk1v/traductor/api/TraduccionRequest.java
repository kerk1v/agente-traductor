package com.kerk1v.traductor.api;

import org.eclipse.microprofile.openapi.annotations.media.Schema;

/**
 * Petición de traducción del nombre de un producto de supermercado en español.
 */
@Schema(description = "Nombre de un producto de supermercado en español que se quiere traducir")
public record TraduccionRequest(

        @Schema(description = "Nombre del producto en español. Obligatorio; máximo 200 caracteres.",
                example = "Leche entera UHT Pascual 1L")
        String nombre,

        @Schema(description = "Longitud máxima deseada (20-80 caracteres) de la etiqueta abreviada para el tique de TPV. Si se omite se usa 40.",
                example = "40", defaultValue = "40")
        Integer longitudMaximaTicket) {
}
