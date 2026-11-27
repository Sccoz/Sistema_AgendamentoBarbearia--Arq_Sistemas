package br.com.navalha.presentation.http;

import br.com.navalha.application.service.AutenticacaoService;
import com.sun.net.httpserver.Filter;
import com.sun.net.httpserver.HttpExchange;
import java.io.IOException;

/** Bloqueia a API de agendamentos para quem não tem sessão válida (401). */
public final class AuthFilter extends Filter {
    private final AutenticacaoService service;

    public AuthFilter(AutenticacaoService service) { this.service = service; }

    @Override public void doFilter(HttpExchange exchange, Chain chain) throws IOException {
        if (service.autenticar(HttpUtil.cookie(exchange, AuthController.COOKIE)).isPresent()) {
            chain.doFilter(exchange);
            return;
        }
        try { HttpUtil.respond(exchange, 401, HttpUtil.mensagem("Faça login para continuar.")); }
        finally { exchange.close(); }
    }

    @Override public String description() { return "Exige sessão autenticada"; }
}
