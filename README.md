# agente-traductor

Servicio web [Quarkus 4.0](https://quarkus.io/) que recibe la descripción completa de un producto
de supermercado en español y devuelve:

- la **traducción completa** en **catalán** y en **euskera** (euskara batua), y
- una **traducción abreviada y sensata para el tique de TPV** (una línea, mayúsculas, longitud limitada)
  en catalán y en euskera.

La traducción la genera Google **Gemini Flash** mediante su API `generateContent`, con salida JSON
estructurada (`responseSchema`) para que la respuesta sea siempre parseable.

## API

| Método | Ruta | Descripción |
|--------|------|-------------|
| `POST` | `/api/v1/traducciones` | Traduce una descripción de producto |
| `GET`  | `/q/health` | Estado (liveness + readiness) |
| `GET`  | `/q/swagger-ui` | Documentación interactiva (Swagger UI) |
| `GET`  | `/q/openapi` | Especificación OpenAPI (YAML; `?format=json` para JSON) |

### Petición

`Content-Type: application/json`

```json
{
  "descripcion": "Leche entera UHT Pascual 1L. Ingredientes: leche entera de vaca (3,5% materia grasa). Conservación: ambiente. Una vez abierto, conservar en nevera (2-6 °C) y consumir en 3 días. Envasado en atmósfera protectora. Producto originario de España.",
  "nombre": "Leche entera UHT Pascual 1L",
  "longitudMaximaTicket": 40
}
```

| Campo | Obligatorio | Descripción |
|-------|-------------|-------------|
| `descripcion` | Sí | Descripción completa del producto en español. Máximo 8000 caracteres. |
| `nombre` | No | Nombre corto del producto; se usa como contexto para la etiqueta del tique. Máximo 200 caracteres. |
| `longitudMaximaTicket` | No | Longitud máxima deseada de la etiqueta del tique, entre 20 y 80 caracteres. Por defecto 40. |

### Respuesta (`200 OK`)

Ejemplo real de respuesta:

```json
{
  "descripcion": "Leche entera UHT Pascual 1L. Ingredientes: leche entera de vaca (3,5% materia grasa). Conservación: ambiente. Una vez abierto, conservar en nevera (2-6 °C) y consumir en 3 días. Envasado en atmósfera protectora. Producto originario de España.",
  "traduccionCompleta": {
    "catalan": "Llet sencera UHT Pascual 1L. Ingredients: llet sencera de vaca (3,5% matèria grassa). Conservació: ambient. Un cop obert, conservar a la nevera (2-6 °C) i consumir en 3 dies. Envasat en atmosfera protectora. Producte originari d'Espanya.",
    "euskera": "Pascual UHT esne osoa 1L. Osagaiak: behiaren esne osoa (% 3,5eko gantz-kopurua). Kontserbazioa: giro-tenperaturan. Behin irekita, hozkailuan gorde (2-6 °C) eta 3 eguneko epean kontsumitu. Atmosfera babestuan ontziratua. Espainiako jatorrizko produktua."
  },
  "traduccionTicket": {
    "catalan": "LLET SENCERA UHT PASCUAL 1L",
    "euskera": "PASCUAL ESNE OSOA UHT 1L"
  },
  "modelo": "gemini-3.5-flash-lite",
  "consumo": {
    "tokensEntrada": 447,
    "tokensSalida": 254,
    "tokensTotales": 701
  }
}
```

- `traduccionCompleta`: traducción fiel e íntegra de toda la descripción (etiqueta, ficha de producto, web).
- `traduccionTicket`: versión abreviada para la línea del tique de TPV: mayúsculas, una línea, sin punto
  final, con tipo de producto, marca, variante y formato/cantidad; omite ingredientes, conservación y
  textos promocionales.
- `modelo`: modelo de Gemini que ha respondido.
- `consumo`: tokens informados por Gemini (puede ser `null` si el proveedor no los devuelve).

La longitud del ticket es una instrucción del prompt: el modelo normalmente la respeta (en las pruebas
reales devolvió 24-36 caracteres con límite 40), pero el servicio **no trunca** el texto si el modelo se
pasa, para no cortar palabras a la mitad.

### Errores

Todos los errores devuelven JSON con la forma:

```json
{ "error": "Mensaje legible", "detalles": ["detalle adicional opcional"] }
```

| HTTP | Cuándo |
|------|--------|
| `400` | Falta `descripcion`, está en blanco, longitudes fuera de rango, JSON mal formado o cuerpo vacío |
| `404` | Ruta desconocida |
| `405` | Método HTTP no permitido |
| `415` | `Content-Type` distinto de `application/json` |
| `502` | Gemini rechazó la petición (clave inválida, modelo no disponible) o devolvió una respuesta no válida o incompleta |
| `503` | Falta `GEMINI_API_KEY`, o Gemini está saturado (429/503) tras los reintentos. Incluye cabecera `Retry-After: 5` |
| `504` | Tiempo de espera agotado o error de conexión con Gemini |

Ante errores transitorios de Gemini (`408`, `429`, `500`, `502`, `503`, `504`) el servicio reintenta
`GEMINI_RETRIES` veces con espera creciente.

## Configuración

Variables de entorno (copia `.env.example` a `.env` para desarrollo local):

| Variable | Por defecto | Descripción |
|----------|-------------|-------------|
| `GEMINI_API_KEY` | *(vacía)* | **Obligatoria** para traducir. API key de Google Gemini. Sin ella el servicio arranca, pero `/q/health/ready` está `DOWN` y `POST /api/v1/traducciones` responde `503`. |
| `GEMINI_MODEL` | `gemini-3.5-flash-lite` | Modelo de Gemini. Acepta `gemini-3.5-flash-lite` o `models/gemini-3.5-flash-lite`. |
| `GEMINI_BASE_URL` | `https://generativelanguage.googleapis.com` | URL base de la API de Gemini. |
| `GEMINI_TEMPERATURE` | `0.2` | Temperatura de generación. |
| `TICKET_MAX_LENGTH` | `40` | Longitud máxima del ticket cuando la petición no indica `longitudMaximaTicket`. |
| `GEMINI_RETRIES` | `1` | Reintentos adicionales ante errores transitorios. |
| `GEMINI_RETRY_DELAY_MS` | `750` | Espera base entre reintentos (se multiplica por el número de intento). |
| `PORT` | `8080` | Puerto HTTP. |

> **Nota sobre el modelo:** `gemini-2.5-flash` y `gemini-2.5-flash-lite` están disponibles en la API
> pero Google los rechaza para claves nuevas (`404: no longer available to new users`), por lo que el
> valor por defecto es `gemini-3.5-flash-lite`, que funciona con claves nuevas. Si tu proyecto tiene
> acceso a 2.5 Flash, define `GEMINI_MODEL=gemini-2.5-flash`; no hay que recompilar.

La API key se envía a Gemini en la cabecera `x-goog-api-key` y nunca se registra en logs ni se incluye
en las respuestas de error. `.env` está en `.gitignore`: no subas claves al repositorio.

## Cómo ejecutarlo

Requisitos: **JDK 21+** y **Maven 3.9+** (Quarkus 4.0 exige Java 21).

```bash
export GEMINI_API_KEY=tu-clave
# Opcional: export GEMINI_MODEL=gemini-3.5-flash-lite

# Modo desarrollo (recarga en caliente)
mvn quarkus:dev

# Empaquetar y ejecutar
mvn package
java -jar target/quarkus-app/quarkus-run.jar
```

Prueba rápida:

```bash
curl -sS -X POST http://localhost:8080/api/v1/traducciones \
  -H 'Content-Type: application/json' \
  -d '{"descripcion":"Leche entera UHT Pascual 1L. Ingredientes: leche entera de vaca (3,5% materia grasa).","nombre":"Leche entera UHT Pascual 1L"}'
```

### Docker

```bash
cp .env.example .env    # edita .env y pon tu GEMINI_API_KEY
docker compose up --build
```

O directamente:

```bash
docker build -t agente-traductor .
docker run --rm -p 8080:8080 -e GEMINI_API_KEY=tu-clave agente-traductor
```

## Pruebas

```bash
mvn test
```

La suite (25 pruebas) usa un cliente falso de Gemini (`GeminiClientFalso`), por lo que **no gasta
cuota ni necesita clave**: cubre la traducción completa y de ticket, la validación de la petición,
el prompt y el esquema JSON enviados a Gemini, los reintentos, el mapeo de errores (400/404/429/503),
las respuestas JSON de error (400/404/405/415) y la salud con y sin `GEMINI_API_KEY`.

Las pruebas reales contra Gemini se hicieron ejecutando el jar con una clave real y llamando al
endpoint (ver ejemplos de este README); no forman parte de `mvn test`.

## Estructura

```
src/main/java/com/kerk1v/traductor/
  api/        TraduccionResource, DTOs de petición/respuesta y mappers de error
  gemini/     Cliente REST de Gemini y DTOs del protocolo generateContent
  servicio/   GeminiTraductor (prompt, reintentos, parseo), TraductorService (validación),
              GeminiConfig y health check de configuración
src/test/java/com/kerk1v/traductor/
  GeminiClientFalso, TraduccionResourceTest, SinApiKeyTest
```

## Licencia

Sin licencia declarada por ahora.
