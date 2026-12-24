package server;

import com.sun.net.httpserver.HttpExchange;

import java.io.IOException;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;

public class ResponseSender {
    public static void send(HttpExchange exchange, int statusCode, String message) throws IOException {
        byte[] bytes = message.getBytes(StandardCharsets.UTF_8); // чтобы русские буквы не превращались в кракозябры
        exchange.getResponseHeaders().set("Content-Type", "application/json; charset=utf-8"); // говорим клиенту, что внутри лежим json с кодировкой
        exchange.sendResponseHeaders(statusCode, bytes.length); // Ответ от сервера к клиенту
        // поток вывода ответа
        try (OutputStream os = exchange.getResponseBody()) {
            os.write(bytes);
        }
        exchange.close();
    }
}
