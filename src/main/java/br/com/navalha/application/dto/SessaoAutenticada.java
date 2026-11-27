package br.com.navalha.application.dto;

/** Resultado de login/cadastro: token da sessão e dados públicos do usuário. */
public final class SessaoAutenticada {
    public final String token;
    public final String login;
    public final String nome;

    public SessaoAutenticada(String token, String login, String nome) {
        this.token = token; this.login = login; this.nome = nome;
    }
}
