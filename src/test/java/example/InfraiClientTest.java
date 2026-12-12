package example;

import com.sun.net.httpserver.HttpServer;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.time.ZonedDateTime;
import java.time.format.DateTimeFormatter;
import java.util.concurrent.atomic.AtomicInteger;

public final class InfraiClientTest {
    public static void main(String[] args) throws Exception {
        HttpServer server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        AtomicInteger uploads = new AtomicInteger();
        server.createContext("/v1/image/", exchange -> {
            String path = exchange.getRequestURI().getPath();
            String body = new String(exchange.getRequestBody().readAllBytes(), StandardCharsets.UTF_8);
            int status = 200;
            String reply;
            if (path.endsWith("upload") && uploads.getAndIncrement() == 0) {
                status = 429;
                exchange.getResponseHeaders().add("Retry-After", "0");
                reply = "{\"ok\": false,\"error\":{\"code\":\"RATE_LIMITED\"}}";
            } else if (path.endsWith("upload")) {
                reply = "{\"ok\": true,\"data\":{\"image_id\":\"img_uploaded\"}}";
            } else if (path.endsWith("crop") && body.contains("\"image\":\"img_uploaded\"")) {
                reply = "{\"ok\": true,\"data\":{\"image_id\":null,\"url\":\"https://example.test/cropped.png\"}}";
            } else if (path.endsWith("compress") && body.contains("\"image\":\"https://example.test/cropped.png\"")) {
                reply = "{\"ok\": true,\"data\":{\"url\":\"https://example.test/final.png\"}}";
            } else {
                status = 400;
                reply = "{\"ok\":false,\"error\":{\"code\":\"BAD_REFERENCE\"}}";
            }
            byte[] bytes = reply.getBytes(StandardCharsets.UTF_8);
            exchange.sendResponseHeaders(status, bytes.length);
            exchange.getResponseBody().write(bytes);
            exchange.close();
        });
        server.start();
        try {
            InfraiClient client = new InfraiClient("test-key", "http://127.0.0.1:" + server.getAddress().getPort());
            String uploaded = client.upload(new byte[]{1}, "avatar.png");
            String cropped = client.crop(uploaded, 0, 0, 1, 1);
            if (!client.compress(cropped).equals("https://example.test/final.png")) throw new AssertionError();
            if (uploads.get() != 2) throw new AssertionError("429 was not retried");
            if (InfraiClient.retryDelay("2", 0) != 2000) throw new AssertionError();
            if (InfraiClient.retryDelay("invalid", 1) != 500) throw new AssertionError();
            String date = ZonedDateTime.now(java.time.ZoneOffset.UTC).plusSeconds(10)
                    .format(DateTimeFormatter.RFC_1123_DATE_TIME);
            long delay = InfraiClient.retryDelay(date, 0);
            if (delay < 8000 || delay > 10000) throw new AssertionError("HTTP-date Retry-After");
            try {
                InfraiClient.imageReference("{\"ok\":true,\"data\":{}}");
                throw new AssertionError("missing reference accepted");
            } catch (java.io.IOException expected) { }
            System.out.println("Infrai client tests passed");
        } finally { server.stop(0); }
    }
}
