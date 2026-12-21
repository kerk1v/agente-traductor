package com.kerk1v.traductor.api;

import org.eclipse.microprofile.openapi.annotations.media.Schema;

/**
 * Texto traducido en los dos idiomas cooficiales solicitados.
 */
@Schema(description = "Texto traducido en catalán y en euskera")
public record TextosBilingues(

        @Schema(description = "Texto en catalán",
                example = "Llet sencera UHT Pascual 1L. Ingredients: llet sencera de vaca (3,5% matèria grassa).")
        String catalan,

        @Schema(description = "Texto en euskera (euskara batua)",
                example = "Pascual UHT esne osoa 1L. Osagaiak: behiaren esne osoa (3,5% gantza).")
        String euskera) {
}
