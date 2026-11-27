package br.com.navalha.application.service;

import br.com.navalha.application.dto.SessaoAutenticada;
import br.com.navalha.application.exception.*;
import br.com.navalha.application.port.SenhaHasher;
import br.com.navalha.application.port.UsuarioRepository;
import br.com.navalha.domain.Usuario;
import java.security.SecureRandom;
import java.time.*;
import java.util.*;

/** Casos de uso de autenticação: cadastro, login, sessão e logout. */
public final class AutenticacaoService {
    private static final Duration DURACAO_SESSAO = Duration.ofHours(8);
    private static final Duration BLOQUEIO = Duration.ofMinutes(5);
    private static final int MAX_FALHAS = 5;
    private static final int LIMITE_MAPAS = 1000;

    private static final class Sessao {
        final SessaoAutenticada dados; final Instant expira;
        Sessao(SessaoAutenticada dados, Instant expira) { this.dados = dados; this.expira = expira; }
    }
    private static final class Tentativas {
        int falhas; Instant ultima;
    }

    private final UsuarioRepository repository;
    private final SenhaHasher hasher;
    private final Clock clock;
    private final SecureRandom random = new SecureRandom();
    private final String hashFalso;
    private final Map<String, Sessao> sessoes = new HashMap<>();
    private final Map<String, Tentativas> tentativas = new HashMap<>();

    public AutenticacaoService(UsuarioRepository repository, SenhaHasher hasher, Clock clock) {
        this.repository = Objects.requireNonNull(repository);
        this.hasher = Objects.requireNonNull(hasher);
        this.clock = Objects.requireNonNull(clock);
        // Usado para gastar o mesmo tempo quando o usuário não existe.
        this.hashFalso = hasher.gerar("senha-inexistente");
    }

    /** Cria o usuário e já abre a sessão. */
    public SessaoAutenticada cadastrar(String nome, String login, String senha) {
        String n = texto(nome).replaceAll("\\s+", " ");
        String l = texto(login).toLowerCase(Locale.ROOT);
        String s = senha == null ? "" : senha;
        if (n.length() < 3 || n.length() > 80) throw regra("O nome deve ter de 3 a 80 caracteres.");
        if (!l.matches("[a-z0-9._-]{3,30}"))
            throw regra("O usuário deve ter de 3 a 30 caracteres: letras minúsculas, números, ponto, hífen ou sublinhado.");
        if (s.length() < 8 || s.length() > 72) throw regra("A senha deve ter de 8 a 72 caracteres.");
        String hash = hasher.gerar(s);
        synchronized (this) {
            if (repository.buscarPorLogin(l).isPresent()) throw regra("Este usuário já existe.");
            Usuario usuario = new Usuario(UUID.randomUUID(), l, n, hash);
            repository.salvar(usuario);
            return abrirSessao(usuario);
        }
    }

    public SessaoAutenticada entrar(String login, String senha) {
        String l = texto(login).toLowerCase(Locale.ROOT);
        String s = senha == null ? "" : senha;
        verificarBloqueio(l);
        Optional<Usuario> usuario = repository.buscarPorLogin(l);
        boolean confere = hasher.confere(s, usuario.isPresent() ? usuario.get().getSenhaHash() : hashFalso);
        if (!usuario.isPresent() || !confere) {
            registrarFalha(l);
            throw new NaoAutenticadoException("Usuário ou senha inválidos.");
        }
        limparFalhas(l);
        synchronized (this) { return abrirSessao(usuario.get()); }
    }

    public synchronized Optional<SessaoAutenticada> autenticar(String token) {
        if (token == null || token.isEmpty()) return Optional.empty();
        Sessao sessao = sessoes.get(token);
        if (sessao == null) return Optional.empty();
        if (!Instant.now(clock).isBefore(sessao.expira)) { sessoes.remove(token); return Optional.empty(); }
        return Optional.of(sessao.dados);
    }

    public synchronized void sair(String token) {
        if (token != null) sessoes.remove(token);
    }

    private SessaoAutenticada abrirSessao(Usuario usuario) {
        Instant agora = Instant.now(clock);
        if (sessoes.size() > LIMITE_MAPAS) {
            Iterator<Sessao> it = sessoes.values().iterator();
            while (it.hasNext()) if (!agora.isBefore(it.next().expira)) it.remove();
        }
        byte[] bytes = new byte[32];
        random.nextBytes(bytes);
        String token = Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
        SessaoAutenticada dados = new SessaoAutenticada(token, usuario.getLogin(), usuario.getNome());
        sessoes.put(token, new Sessao(dados, agora.plus(DURACAO_SESSAO)));
        return dados;
    }

    private synchronized void verificarBloqueio(String login) {
        Tentativas t = tentativas.get(login);
        if (t == null) return;
        Instant agora = Instant.now(clock);
        if (!agora.isBefore(t.ultima.plus(BLOQUEIO))) { tentativas.remove(login); return; }
        if (t.falhas >= MAX_FALHAS)
            throw new TentativasExcedidasException("Muitas tentativas. Aguarde alguns minutos e tente novamente.");
    }

    private synchronized void registrarFalha(String login) {
        Instant agora = Instant.now(clock);
        if (tentativas.size() > LIMITE_MAPAS) {
            Iterator<Tentativas> it = tentativas.values().iterator();
            while (it.hasNext()) if (!agora.isBefore(it.next().ultima.plus(BLOQUEIO))) it.remove();
        }
        Tentativas t = tentativas.get(login);
        if (t == null) { t = new Tentativas(); tentativas.put(login, t); }
        t.falhas++;
        t.ultima = agora;
    }

    private synchronized void limparFalhas(String login) { tentativas.remove(login); }
    private String texto(String valor) { return valor == null ? "" : valor.trim(); }
    private RegraNegocioException regra(String mensagem) { return new RegraNegocioException(mensagem); }
}
