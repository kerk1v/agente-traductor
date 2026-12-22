package com.kerk1v.traductor.servicio;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import jakarta.ws.rs.ProcessingException;
import jakarta.ws.rs.WebApplicationException;

import org.eclipse.microprofile.rest.client.inject.RestClient;
import org.jboss.logging.Logger;

import com.kerk1v.traductor.api.Consumo;
import com.kerk1v.traductor.api.Metricas;
import com.kerk1v.traductor.api.TextosBilingues;
import com.kerk1v.traductor.gemini.EsquemaRespuesta;
import com.kerk1v.traductor.gemini.GeminiClient;
import com.kerk1v.traductor.gemini.GeminiRequest;
import com.kerk1v.traductor.gemini.GeminiResponse;
import com.kerk1v.traductor.gemini.ResultadoGemini;

import tools.jackson.core.JacksonException;
import tools.jackson.databind.ObjectMapper;

/**
 * Habla con Gemini: construye el prompt, invoca el modelo con salida JSON estructurada,
 * reintenta fallos transitorios y convierte la respuesta en traducciones.
 */
@ApplicationScoped
public class GeminiTraductor {

    private static final Logger LOG = Logger.getLogger(GeminiTraductor.class);

    static final int MAX_NOMBRE = 200;
    static final int MIN_LONGITUD_TICKET = 20;
    static final int MAX_LONGITUD_TICKET = 80;

    private static final String INSTRUCCION_SISTEMA = """
            Eres un traductor profesional especializado en nombres de productos de supermercado \
            (gran consumo).
            Traduces del español al catalán y al euskera (euskara batua), con la terminología natural de la \
            distribución minorista en Cataluña y en el País Vasco.

            Reglas:
            1. "completa" debe ser la traducción fiel e íntegra del nombre del producto: no omitas ni añadas \
            información y mantenlo como nombre de producto, no como frase.
            2. Conserva literalmente marcas, cifras, unidades, porcentajes, códigos E y denominaciones legales.
            3. Usa la terminología correcta de producto (tipo de producto, variante, sabor, formato o cantidad) en cada idioma.
            4. "ticket" es una versión abreviada y sensata para la línea de un tique de TPV (caja): en MAYÚSCULAS, \
            en una sola línea, sin punto final y con una longitud máxima de __MAX_TICKET__ caracteres en cada idioma.
               Debe conservar lo esencial para identificar el producto en el tique: tipo de producto, marca, variante \
            y formato o cantidad. Prioriza mantener la marca y abrevia los otros términos. Aprovecha siempre al máximo el espacio disponible para "ticket"
               No inventes abreviaturas incomprensibles.
            5. Devuelve únicamente el JSON solicitado, sin comentarios ni texto adicional.
            """;

    private final GeminiClient cliente;
    private final GeminiConfig config;
    private final ObjectMapper mapper;

    /** Respuesta de Gemini junto con el número de intentos realizados. */
    private record Invocacion(GeminiResponse respuesta, int intentos) {
    }

    @Inject
    public GeminiTraductor(@RestClient GeminiClient cliente, GeminiConfig config, ObjectMapper mapper) {
        this.cliente = cliente;
        this.config = config;
        this.mapper = mapper;
    }

    public ResultadoTraduccion traducir(String nombre, int longitudMaximaTicket) {
        String apiKey = config.apiKey().orElse("");
        if (apiKey.isBlank()) {
            throw new GeminiException(503,
                    "El servicio no está configurado: falta la API key de Gemini (variable de entorno GEMINI_API_KEY).");
        }

        String modelo = normalizarModelo(config.model());
        if (modelo.isBlank()) {
            throw new GeminiException(503, "El servicio no está configurado: GEMINI_MODEL está vacío.");
        }

        GeminiRequest peticion = construirPeticion(nombre, longitudMaximaTicket);
        long inicioGemini = System.nanoTime();
        Invocacion invocacion = invocarConReintentos(modelo, apiKey, peticion);
        long tiempoGeminiMs = (System.nanoTime() - inicioGemini) / 1_000_000;
        GeminiResponse respuesta = invocacion.respuesta();
        String texto = extraerTexto(respuesta);

        ResultadoGemini resultado;
        try {
            resultado = mapper.readValue(texto, ResultadoGemini.class);
        } catch (JacksonException e) {
            LOG.warnf("Gemini devolvió un texto que no es el JSON esperado (modelo=%s): %s", modelo, e.getMessage());
            throw new GeminiException(502, "Gemini devolvió una respuesta que no es un JSON válido.");
        }
        validarTraducciones(resultado);

        Consumo consumo = consumoDe(respuesta);
        Metricas metricas = new Metricas(tiempoGeminiMs, invocacion.intentos());
        LOG.infof("Traducción generada con %s; Gemini respondió en %d ms (%d intento(s), tokens=%s)",
                modelo, tiempoGeminiMs, invocacion.intentos(), consumo != null ? consumo.tokensTotales() : "n/d");

        return new ResultadoTraduccion(resultado.completa(), resultado.ticket(), modelo, consumo, metricas);
    }

    /**
     * Quita el prefijo opcional "models/" para que GEMINI_MODEL admita ambas formas.
     */
    public static String normalizarModelo(String modelo) {
        if (modelo == null) {
            return "";
        }
        return modelo.strip().replaceFirst("^models/", "");
    }

    private GeminiRequest construirPeticion(String nombre, int longitudMaximaTicket) {
        GeminiRequest.GeminiContent sistema = new GeminiRequest.GeminiContent(
                null,
                List.of(new GeminiRequest.GeminiPart(
                        INSTRUCCION_SISTEMA.replace("__MAX_TICKET__", String.valueOf(longitudMaximaTicket)))));

        StringBuilder prompt = new StringBuilder();
        prompt.append("Nombre del producto en español:\n\"\"\"\n")
                .append(nombre)
                .append("\n\"\"\"\n");
        prompt.append("Longitud máxima de cada etiqueta de ticket: ")
                .append(longitudMaximaTicket)
                .append(" caracteres.\n");
        prompt.append("Devuelve el JSON con las claves \"completa\" y \"ticket\", cada una con \"catalan\" y \"euskera\".");

        GeminiRequest.GeminiContent usuario = new GeminiRequest.GeminiContent(
                "user", List.of(new GeminiRequest.GeminiPart(prompt.toString())));

        Map<String, EsquemaRespuesta> textos = new LinkedHashMap<>();
        textos.put("catalan", EsquemaRespuesta.cadena());
        textos.put("euskera", EsquemaRespuesta.cadena());
        EsquemaRespuesta bilingue = EsquemaRespuesta.objeto(textos, "catalan", "euskera");

        Map<String, EsquemaRespuesta> raiz = new LinkedHashMap<>();
        raiz.put("completa", bilingue);
        raiz.put("ticket", bilingue);
        EsquemaRespuesta esquema = EsquemaRespuesta.objeto(raiz, "completa", "ticket");

        GeminiRequest.GenerationConfig generacion = new GeminiRequest.GenerationConfig(
                config.temperature(), "application/json", esquema);

        return new GeminiRequest(List.of(usuario), sistema, generacion);
    }

    private Invocacion invocarConReintentos(String modelo, String apiKey, GeminiRequest peticion) {
        int intentos = 1 + Math.max(0, config.retries());
        int ultimoStatus = -1;
        WebApplicationException ultimoError = null;

        for (int intento = 1; intento <= intentos; intento++) {
            try {
                return new Invocacion(cliente.generarContenido(modelo, apiKey, peticion), intento);
            } catch (WebApplicationException e) {
                ultimoError = e;
                ultimoStatus = e.getResponse() != null ? e.getResponse().getStatus() : -1;
                if (esTransitorio(ultimoStatus) && intento < intentos) {
                    LOG.warnf("Gemini respondió HTTP %d (intento %d/%d); reintentando", ultimoStatus, intento, intentos);
                    esperar(intento);
                    continue;
                }
                break;
            } catch (ProcessingException e) {
                if (intento < intentos) {
                    LOG.warnf("Fallo de conexión con Gemini (intento %d/%d): %s; reintentando",
                            intento, intentos, e.getMessage());
                    esperar(intento);
                    continue;
                }
                throw new GeminiException(504,
                        "No se pudo contactar con la API de Gemini (tiempo de espera agotado o error de conexión).");
            }
        }
        throw mapearError(ultimoStatus, ultimoError, modelo, intentos);
    }

    private static boolean esTransitorio(int status) {
        return status == 408 || status == 429 || status == 500 || status == 502 || status == 503 || status == 504;
    }

    private void esperar(int intento) {
        try {
            Thread.sleep(Math.max(0, config.retryDelayMs()) * intento);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new GeminiException(503, "La llamada a Gemini se interrumpió mientras se esperaba para reintentar.");
        }
    }

    private GeminiException mapearError(int status, WebApplicationException error, String modelo, int intentos) {
        String detalle = leerDetalle(error);
        String sufijo = (detalle == null || detalle.isBlank()) ? "" : " Detalle: " + detalle;
        return switch (status) {
            case 400, 401, 403 -> new GeminiException(502,
                    "Gemini rechazó la petición; revisa GEMINI_API_KEY y GEMINI_MODEL." + sufijo);
            case 404 -> new GeminiException(502,
                    "El modelo '" + modelo + "' no está disponible para esta API key." + sufijo);
            case 429, 503 -> new GeminiException(503,
                    "El servicio de Gemini está temporalmente saturado tras " + intentos
                            + " intento(s); inténtalo de nuevo en unos segundos.");
            default -> new GeminiException(502,
                    "La API de Gemini devolvió un error (HTTP " + status + ")." + sufijo);
        };
    }

    private String leerDetalle(WebApplicationException error) {
        if (error == null || error.getResponse() == null) {
            return null;
        }
        try {
            if (!error.getResponse().hasEntity()) {
                return null;
            }
            String cuerpo = error.getResponse().readEntity(String.class);
            if (cuerpo == null || cuerpo.isBlank()) {
                return null;
            }
            String limpio = cuerpo.replaceAll("\\s+", " ").strip();
            return limpio.length() > 300 ? limpio.substring(0, 300) + "…" : limpio;
        } catch (RuntimeException e) {
            return null;
        }
    }

    private String extraerTexto(GeminiResponse respuesta) {
        if (respuesta == null || respuesta.candidates() == null || respuesta.candidates().isEmpty()) {
            String motivo = respuesta != null && respuesta.promptFeedback() != null
                    ? respuesta.promptFeedback().blockReason()
                    : null;
            throw new GeminiException(502, "Gemini no devolvió ninguna respuesta"
                    + (motivo != null ? " (motivo: " + motivo + ")" : "") + ".");
        }

        GeminiResponse.Candidato candidato = respuesta.candidates().get(0);
        StringBuilder texto = new StringBuilder();
        if (candidato.content() != null && candidato.content().parts() != null) {
            for (GeminiResponse.Parte parte : candidato.content().parts()) {
                if (parte.text() != null && !Boolean.TRUE.equals(parte.thought())) {
                    texto.append(parte.text());
                }
            }
        }
        if (texto.toString().isBlank()) {
            throw new GeminiException(502, "Gemini devolvió una respuesta vacía (finishReason="
                    + candidato.finishReason() + ").");
        }
        return texto.toString();
    }

    private static void validarTraducciones(ResultadoGemini resultado) {
        if (resultado == null || resultado.completa() == null || resultado.ticket() == null) {
            throw new GeminiException(502, "Gemini devolvió una traducción incompleta (faltan 'completa' o 'ticket').");
        }
        exigirTexto(resultado.completa(), "completa");
        exigirTexto(resultado.ticket(), "ticket");
    }

    private static void exigirTexto(TextosBilingues textos, String bloque) {
        if (esVacio(textos.catalan()) || esVacio(textos.euskera())) {
            throw new GeminiException(502,
                    "Gemini devolvió una traducción incompleta: faltan textos en catalán o euskera en '" + bloque + "'.");
        }
    }

    private static boolean esVacio(String texto) {
        return texto == null || texto.isBlank();
    }

    private static Consumo consumoDe(GeminiResponse respuesta) {
        if (respuesta == null || respuesta.usageMetadata() == null) {
            return null;
        }
        GeminiResponse.UsageMetadata uso = respuesta.usageMetadata();
        return new Consumo(uso.promptTokenCount(), uso.candidatesTokenCount(), uso.totalTokenCount());
    }
}
