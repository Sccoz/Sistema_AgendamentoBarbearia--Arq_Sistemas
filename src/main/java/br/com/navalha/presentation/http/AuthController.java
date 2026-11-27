package br.com.navalha.presentation.http;

import br.com.navalha.application.dto.SessaoAutenticada;
import br.com.navalha.application.exception.*;
import br.com.navalha.application.service.AutenticacaoService;
import com.sun.net.httpserver.*;
import java.io.IOException;
import java.util.Map;
import java.util.Optional;

/** Rotas /api/auth/*: cadastro, login, logout e usuário atual. Não acessa repositórios. */
public final class AuthController implements HttpHandler {
    static final String COOKIE = "navalha_sessao";
    private static final int MAX_AGE = 8 * 60 * 60;
    private final AutenticacaoService service;

    public AuthController(AutenticacaoService service) { this.service = service; }

    @Override public void handle(HttpExchange exchange) throws IOException {
        try {
            String path = exchange.getRequestURI().getPath();
            String method = exchange.getRequestMethod();
            if (path.equals("/api/auth/login") && method.equals("POST")) {
                Map<String, String> f = HttpUtil.formulario(exchange);
                abrir(exchange, 200, service.entrar(f.get("login"), f.get("senha")));
            } else if (path.equals("/api/auth/cadastro") && method.equals("POST")) {
                Map<String, String> f = HttpUtil.formulario(exchange);
                abrir(exchange, 201, service.cadastrar(f.get("nome"), f.get("login"), f.get("senha")));
            } else if (path.equals("/api/auth/logout") && method.equals("POST")) {
                service.sair(HttpUtil.cookie(exchange, COOKIE));
                exchange.getResponseHeaders().add("Set-Cookie", COOKIE + "=; Path=/; HttpOnly; SameSite=Strict; Max-Age=0");
                exchange.sendResponseHeaders(204, -1);
            } else if (path.equals("/api/auth/me") && method.equals("GET")) {
                Optional<SessaoAutenticada> s = service.autenticar(HttpUtil.cookie(exchange, COOKIE));
                if (s.isPresent()) HttpUtil.respond(exchange, 200, json(s.get()));
                else HttpUtil.respond(exchange, 401, HttpUtil.mensagem("Faça login para continuar."));
            } else HttpUtil.respond(exchange, 404, HttpUtil.mensagem("Rota ou método não disponível."));
        } catch (RegraNegocioException e) {
            HttpUtil.respond(exchange, 400, HttpUtil.mensagem(e.getMessage()));
        } catch (NaoAutenticadoException e) {
            HttpUtil.respond(exchange, 401, HttpUtil.mensagem(e.getMessage()));
        } catch (TentativasExcedidasException e) {
            HttpUtil.respond(exchange, 429, HttpUtil.mensagem(e.getMessage()));
        } catch (Exception e) {
            e.printStackTrace();
            HttpUtil.respond(exchange, 500, HttpUtil.mensagem("Erro interno ao processar a solicitação."));
        } finally { exchange.close(); }
    }

    private void abrir(HttpExchange exchange, int status, SessaoAutenticada s) throws IOException {
        // HttpOnly: o JavaScript da página não lê o token. SameSite=Strict reduz risco de CSRF.
        exchange.getResponseHeaders().add("Set-Cookie",
                COOKIE + "=" + s.token + "; Path=/; HttpOnly; SameSite=Strict; Max-Age=" + MAX_AGE);
        HttpUtil.respond(exchange, status, json(s));
    }

    private String json(SessaoAutenticada s) {
        return "{\"nome\":" + JsonPresenter.quote(s.nome) + ",\"login\":" + JsonPresenter.quote(s.login) + "}";
    }
}
