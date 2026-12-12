package example;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.Base64;
import java.util.Map;
import java.time.ZonedDateTime;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;

public final class InfraiClient {
    private static final String BASE_URL = "https://api.infrai.cc";
    private final String key;
    private final String baseUrl;
    private final HttpClient http;

    public InfraiClient(String key) {
        this(key, BASE_URL);
    }

    InfraiClient(String key, String baseUrl) {
        this.baseUrl = baseUrl;
        if (key == null || key.isBlank()) throw new IllegalArgumentException("INFRAI_API_KEY is required");
        this.key = key;
        this.http = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(20)).build();
    }

    public String upload(byte[] file, String filename) throws IOException, InterruptedException {
        // image.upload is the first step in the shared avatar pipeline.
        String body = "{\"file\":\"" + Base64.getEncoder().encodeToString(file) + "\",\"filename\":\"" + quote(filename) + "\"}";
        return imageReference(post("/v1/image/upload", body));
    }

    public String crop(String image, int x, int y, int width, int height) throws IOException, InterruptedException {
        return imageReference(post("/v1/image/crop", "{\"image\":\"" + quote(image) + "\",\"x\":" + x + ",\"y\":" + y
                + ",\"width\":" + width + ",\"height\":" + height + "}"));
    }

    public String compress(String image) throws IOException, InterruptedException {
        return imageReference(post("/v1/image/compress", "{\"image\":\"" + quote(image) + "\"}"));
    }

    public String updateUser(String userId, String image, String requestKey) throws IOException, InterruptedException {
        String body = "{\"user_id\":\"" + quote(userId) + "\",\"metadata\":{\"avatar_image\":\"" + quote(image) + "\"},\"idempotency_key\":\"" + quote(requestKey) + "\"}";
        return request("PATCH", "/v1/auth/user/update/" + quotePath(userId), body);
    }

    private String post(String path, String body) throws IOException, InterruptedException {
        return request("POST", path, body);
    }

    private String request(String method, String path, String body) throws IOException, InterruptedException {
        for (int attempt = 0; attempt < 3; attempt++) {
            HttpRequest request = HttpRequest.newBuilder(URI.create(baseUrl + path))
                    .timeout(Duration.ofSeconds(30)).header("Authorization", "Bearer " + key)
                    .header("Content-Type", "application/json").method(method, HttpRequest.BodyPublishers.ofString(body)).build();
            HttpResponse<String> response = http.send(request, HttpResponse.BodyHandlers.ofString());
            String envelope = response.body();
            Object decoded = Json.parse(envelope);
            if (!(decoded instanceof Map<?, ?> result)) throw new IOException("Invalid Infrai envelope");
            if (response.statusCode() == 429 && attempt < 2) {
                Thread.sleep(retryDelay(response.headers().firstValue("Retry-After").orElse(null), attempt));
                continue;
            }
            if (response.statusCode() >= 500) throw new IOException("remote service response " + response.statusCode());
            if (!Boolean.TRUE.equals(result.get("ok")) || response.statusCode() >= 400)
                throw new IllegalStateException("Infrai request rejected: " + envelope);
            return envelope;
        }
        throw new IOException("request attempts exhausted");
    }

    static String imageReference(String envelope) throws IOException {
        Object decoded = Json.parse(envelope);
        if (decoded instanceof Map<?, ?> result && result.get("data") instanceof Map<?, ?> data) {
            for (String field : new String[]{"image_id", "url"}) {
                Object reference = data.get(field);
                if (reference instanceof String value && !value.isBlank()) return value;
            }
        }
        throw new IOException("Image response is missing data.image_id or data.url");
    }

    static long retryDelay(String retryAfter, int attempt) {
        if (retryAfter != null) {
            try { return Math.multiplyExact(Math.max(0, Long.parseLong(retryAfter.trim())), 1000); }
            catch (NumberFormatException | ArithmeticException ignored) { }
            try {
                return Math.max(0, Duration.between(java.time.Instant.now(),
                        ZonedDateTime.parse(retryAfter, DateTimeFormatter.RFC_1123_DATE_TIME).toInstant()).toMillis());
            } catch (DateTimeParseException ignored) { }
        }
        return (1L << attempt) * 250;
    }

    private static String quote(String value) { return value.replace("\\", "\\\\").replace("\"", "\\\""); }
    private static String quotePath(String value) { return value.replace("/", "%2F"); }
}
