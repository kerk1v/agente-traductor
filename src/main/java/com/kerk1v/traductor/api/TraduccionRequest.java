package com.kerk1v.traductor.api;

import org.eclipse.microprofile.openapi.annotations.media.Schema;

/**
 * Petición de traducción de una descripción de producto de supermercado en español.
 */
@Schema(description = "Descripción de un producto de supermercado en español que se quiere traducir")
public record TraduccionRequest(

        @Schema(description = "Descripción completa del producto en español (envase, ingredientes, conservación, etc.). Obligatoria; máximo 8000 caracteres.",
                example = "Leche entera UHT Pascual 1L. Ingredientes: leche entera de vaca (3,5% materia grasa). Conservación: ambiente. Una vez abierto, conservar en nevera y consumir en 3 días.")
        String descripcion,

        @Schema(description = "Nombre corto del producto, si se conoce. Se usa como contexto para la etiqueta del tique. Opcional; máximo 200 caracteres.",
                example = "Leche entera UHT Pascual 1L")
        String nombre,

        @Schema(description = "Longitud máxima deseada (20-80 caracteres) de la etiqueta abreviada para el tique de TPV. Si se omite se usa 40.",
                example = "40", defaultValue = "40")
        Integer longitudMaximaTicket) {
}
