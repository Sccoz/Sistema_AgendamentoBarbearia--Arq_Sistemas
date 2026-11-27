package br.com.navalha.presentation.http;

import br.com.navalha.application.exception.RegraNegocioException;
import com.sun.net.httpserver.HttpExchange;
import java.io.*;
import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;
import java.util.*;

/** Utilitários HTTP usados pelos handlers de autenticação. */
final class HttpUtil {
    private HttpUtil() { }

    static Map<String, String> formulario(HttpExchange exchange) throws IOException {
        String type = exchange.getRequestHeaders().getFirst("Content-Type");
        if (type == null || !type.split(";")[0].trim().equalsIgnoreCase("application/x-www-form-urlencoded"))
            throw new RegraNegocioException("Envie um formulário URL encoded.");
        ByteArrayOutputStream bytes = new ByteArrayOutputStream();
        byte[] buffer = new byte[1024]; int read;
        try (InputStream in = exchange.getRequestBody()) {
            while ((read = in.read(buffer)) != -1) {
                if (bytes.size() + read > 8192) throw new RegraNegocioException("Formulário excede o limite de 8 KB.");
                bytes.write(buffer, 0, read);
            }
        }
        Map<String, String> result = new HashMap<>();
        String raw = new String(bytes.toByteArray(), StandardCharsets.UTF_8);
        if (!raw.isEmpty()) for (String pair : raw.split("&")) {
            String[] parts = pair.split("=", 2);
            try {
                result.put(URLDecoder.decode(parts[0], "UTF-8"), parts.length == 2 ? URLDecoder.decode(parts[1], "UTF-8") : "");
            } catch (IllegalArgumentException e) { throw new RegraNegocioException("Parâmetros mal formatados."); }
        }
        return result;
    }

    static String cookie(HttpExchange exchange, String nome) {
        List<String> headers = exchange.getRequestHeaders().get("Cookie");
        if (headers == null) return null;
        for (String header : headers) for (String parte : header.split(";")) {
            String[] kv = parte.trim().split("=", 2);
            if (kv.length == 2 && kv[0].equals(nome)) return kv[1];
        }
        return null;
    }

    static void respond(HttpExchange e, int status, String json) throws IOException {
        byte[] bytes = json.getBytes(StandardCharsets.UTF_8);
        e.getResponseHeaders().set("Content-Type", "application/json; charset=utf-8");
        e.getResponseHeaders().set("Cache-Control", "no-store");
        e.sendResponseHeaders(status, bytes.length);
        e.getResponseBody().write(bytes);
    }

    static String mensagem(String texto) { return "{\"mensagem\":" + JsonPresenter.quote(texto) + "}"; }
}
