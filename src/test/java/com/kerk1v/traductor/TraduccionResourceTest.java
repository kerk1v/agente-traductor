package com.kerk1v.traductor;

import static io.restassured.RestAssured.given;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.emptyOrNullString;
import static org.hamcrest.Matchers.equalTo;
import static org.hamcrest.Matchers.hasItem;
import static org.hamcrest.Matchers.greaterThanOrEqualTo;
import static org.hamcrest.Matchers.not;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;

import jakarta.inject.Inject;

import org.eclipse.microprofile.rest.client.inject.RestClient;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import com.kerk1v.traductor.gemini.GeminiRequest;
import com.kerk1v.traductor.gemini.GeminiResponse;

import io.quarkus.test.junit.QuarkusTest;
import io.restassured.http.ContentType;

@QuarkusTest
class TraduccionResourceTest {

    private static final String RUTA = "/api/v1/traducciones";

    private static final String JSON_GEMINI_VALIDO = """
            {"completa":{"catalan":"Llet sencera UHT Pascual 1L","euskera":"Pascual UHT esne osoa 1L"},"ticket":{"catalan":"LLET SENCERA UHT PASCUAL 1L","euskera":"PASCUAL UHT ESNE OSOA 1L"}}""";

    private static final String PETICION_VALIDA = """
            {"nombre":"  Leche entera UHT Pascual 1L  "}""";

    @Inject
    @RestClient
    GeminiClientFalso gemini;

    @BeforeEach
    void reiniciar() {
        gemini.reiniciar();
    }

    @Test
    void traduceNombreCompletoYTicket() {
        gemini.responderConJson(JSON_GEMINI_VALIDO);

        given().contentType(ContentType.JSON).body(PETICION_VALIDA)
                .when().post(RUTA)
                .then()
                .statusCode(200)
                .body("nombre", equalTo("Leche entera UHT Pascual 1L"))
                .body("traduccionCompleta.catalan", equalTo("Llet sencera UHT Pascual 1L"))
                .body("traduccionCompleta.euskera", equalTo("Pascual UHT esne osoa 1L"))
                .body("traduccionTicket.catalan", equalTo("LLET SENCERA UHT PASCUAL 1L"))
                .body("traduccionTicket.euskera", equalTo("PASCUAL UHT ESNE OSOA 1L"))
                .body("modelo", equalTo("gemini-3.5-flash-lite"))
                .body("consumo.tokensEntrada", equalTo(120))
                .body("consumo.tokensSalida", equalTo(180))
                .body("consumo.tokensTotales", equalTo(300))
                .body("metricas.intentos", equalTo(1))
                .body("metricas.tiempoGeminiMs", greaterThanOrEqualTo(0));

        assertEquals(1, gemini.llamadas());
        GeminiClientFalso.Llamada llamada = gemini.llamada(0);
        assertEquals("gemini-3.5-flash-lite", llamada.modelo());
        assertEquals("clave-de-prueba", llamada.apiKey());

        GeminiRequest peticion = llamada.peticion();
        assertEquals("application/json", peticion.generationConfig().responseMimeType());
        assertEquals(0.2, peticion.generationConfig().temperature());

        String sistema = peticion.systemInstruction().parts().get(0).text();
        assertTrue(sistema.contains("catalán"));
        assertTrue(sistema.contains("euskera"));
        assertTrue(sistema.contains("40 caracteres"), "El prompt debe indicar la longitud máxima por defecto del ticket");
        assertTrue(sistema.toUpperCase().contains("MAYÚSCULAS"), "El ticket debe pedirse en mayúsculas");

        String usuario = peticion.contents().get(0).parts().get(0).text();
        assertTrue(usuario.contains("Leche entera UHT Pascual 1L"));
        assertTrue(usuario.contains("40 caracteres"));
        assertFalse(usuario.contains("Descripción"), "Solo se envía el nombre del producto, no una descripción");

        var propiedades = peticion.generationConfig().responseSchema().properties();
        assertTrue(propiedades.containsKey("completa"));
        assertTrue(propiedades.containsKey("ticket"));
        assertTrue(propiedades.get("ticket").properties().containsKey("catalan"));
        assertTrue(propiedades.get("ticket").properties().containsKey("euskera"));
        assertEquals(List.of("completa", "ticket"), peticion.generationConfig().responseSchema().required());
    }

    @Test
    void respetaLongitudMaximaTicketPersonalizada() {
        gemini.responderConJson(JSON_GEMINI_VALIDO);

        given().contentType(ContentType.JSON)
                .body("""
                        {"nombre":"Leche entera UHT 1L","longitudMaximaTicket":30}""")
                .when().post(RUTA)
                .then()
                .statusCode(200);

        String sistema = gemini.llamada(0).peticion().systemInstruction().parts().get(0).text();
        assertTrue(sistema.contains("30 caracteres"));
        String usuario = gemini.llamada(0).peticion().contents().get(0).parts().get(0).text();
        assertTrue(usuario.contains("30 caracteres"));
    }

    @Test
    void ignoraCamposDesconocidosEnLaPeticion() {
        gemini.responderConJson(JSON_GEMINI_VALIDO);

        given().contentType(ContentType.JSON)
                .body("""
                        {"nombre":"Leche entera UHT 1L","campoQueNoExiste":"x"}""")
                .when().post(RUTA)
                .then()
                .statusCode(200);
    }

    @Test
    void ignoraDescripcionSiSeEnviaYSoloUsaElNombre() {
        gemini.responderConJson(JSON_GEMINI_VALIDO);

        given().contentType(ContentType.JSON)
                .body("""
                        {"nombre":"Leche entera UHT 1L","descripcion":"Texto de descripcion que no debe usarse"}""")
                .when().post(RUTA)
                .then()
                .statusCode(200)
                .body("nombre", equalTo("Leche entera UHT 1L"));

        String usuario = gemini.llamada(0).peticion().contents().get(0).parts().get(0).text();
        assertTrue(usuario.contains("Leche entera UHT 1L"));
        assertFalse(usuario.contains("Texto de descripcion"), "La descripción no debe enviarse a Gemini");
    }

    @Test
    void rechazaPeticionSinNombre() {
        given().contentType(ContentType.JSON).body("{}")
                .when().post(RUTA)
                .then()
                .statusCode(400)
                .body("error", equalTo("Petición inválida"))
                .body("detalles", hasItem(containsString("nombre")));

        assertEquals(0, gemini.llamadas());
    }

    @Test
    void rechazaPeticionQueSoloTraeDescripcion() {
        given().contentType(ContentType.JSON)
                .body("{\"descripcion\":\"Leche entera UHT Pascual 1L. Ingredientes: leche de vaca.\"}")
                .when().post(RUTA)
                .then()
                .statusCode(400)
                .body("error", equalTo("Petición inválida"))
                .body("detalles", hasItem(containsString("nombre")));

        assertEquals(0, gemini.llamadas());
    }

    @Test
    void rechazaNombreEnBlanco() {
        given().contentType(ContentType.JSON).body("{\"nombre\":\"   \"}")
                .when().post(RUTA)
                .then()
                .statusCode(400)
                .body("error", equalTo("Petición inválida"))
                .body("detalles", hasItem(containsString("nombre")));

        assertEquals(0, gemini.llamadas());
    }

    @Test
    void rechazaNombreDemasiadoLargo() {
        given().contentType(ContentType.JSON)
                .body("{\"nombre\":\"" + "n".repeat(201) + "\"}")
                .when().post(RUTA)
                .then()
                .statusCode(400)
                .body("detalles", hasItem(containsString("200")));

        assertEquals(0, gemini.llamadas());
    }

    @Test
    void rechazaLongitudTicketFueraDeRango() {
        given().contentType(ContentType.JSON)
                .body("{\"nombre\":\"Leche\",\"longitudMaximaTicket\":10}")
                .when().post(RUTA)
                .then()
                .statusCode(400)
                .body("detalles", hasItem(containsString("longitudMaximaTicket")));

        given().contentType(ContentType.JSON)
                .body("{\"nombre\":\"Leche\",\"longitudMaximaTicket\":81}")
                .when().post(RUTA)
                .then()
                .statusCode(400)
                .body("detalles", hasItem(containsString("longitudMaximaTicket")));

        assertEquals(0, gemini.llamadas());
    }

    @Test
    void rechazaJsonMalFormadoCon400Json() {
        given().contentType(ContentType.JSON).body("{esto no es json")
                .when().post(RUTA)
                .then()
                .statusCode(400)
                .body("error", containsString("Petición inválida"));
    }

    @Test
    void rechazaTipoDeContenidoNoSoportadoCon415Json() {
        given().contentType(ContentType.TEXT)
                .body("Leche entera UHT 1L")
                .when().post(RUTA)
                .then()
                .statusCode(415)
                .body("error", containsString("Content-Type"));
    }

    @Test
    void responde405EnMetodoNoPermitido() {
        given().when().get(RUTA)
                .then()
                .statusCode(405);
    }

    @Test
    void respondeJsonEnRutaDesconocida() {
        given().when().get("/api/v1/no-existe")
                .then()
                .statusCode(404)
                .body("error", containsString("no encontrado"));
    }

    @Test
    void reintentaAnte503Transitorio() {
        gemini.responderConError(503, "{\"error\":{\"code\":503,\"message\":\"high demand\",\"status\":\"UNAVAILABLE\"}}");
        gemini.responderConJson(JSON_GEMINI_VALIDO);

        given().contentType(ContentType.JSON).body(PETICION_VALIDA)
                .when().post(RUTA)
                .then()
                .statusCode(200)
                .body("traduccionTicket.catalan", equalTo("LLET SENCERA UHT PASCUAL 1L"))
                .body("metricas.intentos", equalTo(2));

        assertEquals(2, gemini.llamadas());
    }

    @Test
    void mideElTiempoDeRespuestaDeGemini() {
        gemini.retardoMs(120);
        gemini.responderConJson(JSON_GEMINI_VALIDO);

        long tiempoGeminiMs = given().contentType(ContentType.JSON).body(PETICION_VALIDA)
                .when().post(RUTA)
                .then()
                .statusCode(200)
                .body("metricas.intentos", equalTo(1))
                .extract().jsonPath().getLong("metricas.tiempoGeminiMs");

        assertTrue(tiempoGeminiMs >= 100,
                "metricas.tiempoGeminiMs debe reflejar la latencia simulada de 120 ms, fue " + tiempoGeminiMs);
    }

    @Test
    void devuelve503SiGeminiSigueSaturado() {
        gemini.responderConError(503, "{\"error\":{\"code\":503,\"message\":\"high demand\",\"status\":\"UNAVAILABLE\"}}");
        gemini.responderConError(503, "{\"error\":{\"code\":503,\"message\":\"high demand\",\"status\":\"UNAVAILABLE\"}}");

        given().contentType(ContentType.JSON).body(PETICION_VALIDA)
                .when().post(RUTA)
                .then()
                .statusCode(503)
                .header("Retry-After", equalTo("5"))
                .body("error", containsString("saturado"));

        assertEquals(2, gemini.llamadas());
    }

    @Test
    void noReintentaAnte400YDevuelve502() {
        gemini.responderConError(400, "{\"error\":{\"code\":400,\"message\":\"API key not valid. Please pass a valid API key.\",\"status\":\"INVALID_ARGUMENT\"}}");

        given().contentType(ContentType.JSON).body(PETICION_VALIDA)
                .when().post(RUTA)
                .then()
                .statusCode(502)
                .body("error", containsString("GEMINI_API_KEY"))
                .body("error", containsString("API key not valid"));

        assertEquals(1, gemini.llamadas());
    }

    @Test
    void devuelve502SiElModeloNoEstaDisponible() {
        gemini.responderConError(404, "{\"error\":{\"code\":404,\"message\":\"This model models/gemini-2.5-flash is no longer available to new users.\",\"status\":\"NOT_FOUND\"}}");

        given().contentType(ContentType.JSON).body(PETICION_VALIDA)
                .when().post(RUTA)
                .then()
                .statusCode(502)
                .body("error", containsString("no está disponible"))
                .body("error", containsString("gemini-3.5-flash-lite"));

        assertEquals(1, gemini.llamadas());
    }

    @Test
    void devuelve502SiGeminiDevuelveTextoNoJson() {
        gemini.responderConJson("Lo siento, no puedo ayudar con eso.");

        given().contentType(ContentType.JSON).body(PETICION_VALIDA)
                .when().post(RUTA)
                .then()
                .statusCode(502)
                .body("error", containsString("no es un JSON válido"));
    }

    @Test
    void devuelve502SiFaltaUnIdioma() {
        gemini.responderConJson("""
                {"completa":{"catalan":"Llet sencera","euskera":"Esne osoa"},"ticket":{"catalan":"LLET SENCERA","euskera":""}}""");

        given().contentType(ContentType.JSON).body(PETICION_VALIDA)
                .when().post(RUTA)
                .then()
                .statusCode(502)
                .body("error", containsString("incompleta"));
    }

    @Test
    void devuelve502SiGeminiNoDevuelveCandidatos() {
        gemini.responderCon(GeminiClientFalso.sinCandidatos("SAFETY"));

        given().contentType(ContentType.JSON).body(PETICION_VALIDA)
                .when().post(RUTA)
                .then()
                .statusCode(502)
                .body("error", containsString("SAFETY"));
    }

    @Test
    void ignoraPartesDeRazonamientoThought() {
        GeminiResponse respuesta = GeminiClientFalso.respuestaConPartes(
                new GeminiResponse.Parte("Pensando cómo traducirlo...", true),
                new GeminiResponse.Parte(JSON_GEMINI_VALIDO, null));
        gemini.responderCon(respuesta);

        given().contentType(ContentType.JSON).body(PETICION_VALIDA)
                .when().post(RUTA)
                .then()
                .statusCode(200)
                .body("traduccionCompleta.catalan", not(emptyOrNullString()))
                .body("traduccionTicket.euskera", equalTo("PASCUAL UHT ESNE OSOA 1L"));
    }

    @Test
    void informaDelConsumoAusenteComoNull() {
        GeminiResponse sinConsumo = new GeminiResponse(
                List.of(new GeminiResponse.Candidato(
                        new GeminiResponse.Contenido("model",
                                List.of(new GeminiResponse.Parte(JSON_GEMINI_VALIDO, null))),
                        "STOP", 0)),
                null, null, "gemini-3.5-flash-lite", "respuesta-prueba");
        gemini.responderCon(sinConsumo);

        given().contentType(ContentType.JSON).body(PETICION_VALIDA)
                .when().post(RUTA)
                .then()
                .statusCode(200)
                .body("consumo", equalTo(null));
    }

    @Test
    void readinessYLiveEstanUp() {
        given().when().get("/q/health/ready")
                .then()
                .statusCode(200)
                .body("status", equalTo("UP"))
                .body("checks.name", hasItem("gemini-configuracion"))
                .body("checks.find { it.name == 'gemini-configuracion' }.data.modelo", equalTo("gemini-3.5-flash-lite"));

        given().when().get("/q/health/live")
                .then()
                .statusCode(200)
                .body("status", equalTo("UP"));
    }
}
