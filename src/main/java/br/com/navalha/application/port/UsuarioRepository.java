package br.com.navalha.application.port;

import br.com.navalha.domain.Usuario;
import java.util.Optional;

/** Contrato de persistência de usuários; a infraestrutura implementa. */
public interface UsuarioRepository {
    Optional<Usuario> buscarPorLogin(String login);
    void salvar(Usuario usuario);
}
