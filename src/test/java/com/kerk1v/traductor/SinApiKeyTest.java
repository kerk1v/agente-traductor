package com.kerk1v.traductor;

import static io.restassured.RestAssured.given;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.equalTo;
import static org.hamcrest.Matchers.hasItem;

import java.util.Map;

import org.junit.jupiter.api.Test;

import io.quarkus.test.junit.QuarkusTest;
import io.quarkus.test.junit.QuarkusTestProfile;
import io.quarkus.test.junit.TestProfile;
import io.restassured.http.ContentType;

/**
 * Con GEMINI_API_KEY vacía el servicio arranca igualmente, pero readiness queda DOWN y la
 * traducción responde 503 con un mensaje claro.
 */
@QuarkusTest
@TestProfile(SinApiKeyTest.Perfil.class)
class SinApiKeyTest {

    public static class Perfil implements QuarkusTestProfile {
        @Override
        public Map<String, String> getConfigOverrides() {
            return Map.of("gemini.api-key", "");
        }
    }

    @Test
    void readinessDownSinApiKey() {
        given().when().get("/q/health/ready")
                .then()
                .statusCode(503)
                .body("status", equalTo("DOWN"))
                .body("checks.name", hasItem("gemini-configuracion"))
                .body("checks.find { it.name == 'gemini-configuracion' }.data.motivo", containsString("GEMINI_API_KEY"));
    }

    @Test
    void liveUpSinApiKey() {
        given().when().get("/q/health/live")
                .then()
                .statusCode(200)
                .body("status", equalTo("UP"));
    }

    @Test
    void traduccionDevuelve503SinApiKey() {
        given().contentType(ContentType.JSON)
                .body("{\"descripcion\":\"Leche entera UHT 1L\"}")
                .when().post("/api/v1/traducciones")
                .then()
                .statusCode(503)
                .header("Retry-After", equalTo("5"))
                .body("error", containsString("GEMINI_API_KEY"));
    }
}
