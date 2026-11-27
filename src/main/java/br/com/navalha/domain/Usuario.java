package br.com.navalha.domain;

import java.util.Objects;
import java.util.UUID;

/** Usuário do sistema. Guarda apenas o hash da senha, nunca a senha. */
public final class Usuario {
    private final UUID id;
    private final String login;
    private final String nome;
    private final String senhaHash;

    public Usuario(UUID id, String login, String nome, String senhaHash) {
        this.id = Objects.requireNonNull(id);
        this.login = Objects.requireNonNull(login);
        this.nome = Objects.requireNonNull(nome);
        this.senhaHash = Objects.requireNonNull(senhaHash);
    }
    public UUID getId() { return id; }
    public String getLogin() { return login; }
    public String getNome() { return nome; }
    public String getSenhaHash() { return senhaHash; }
}
