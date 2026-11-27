package br.com.navalha.infrastructure.persistence;

import br.com.navalha.application.port.UsuarioRepository;
import br.com.navalha.domain.Usuario;
import javax.sql.DataSource;
import java.sql.*;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;

/** Adaptador JDBC de usuários: só SQL e mapeamento. */
public final class JdbcUsuarioRepository implements UsuarioRepository {
    private final DataSource dataSource;

    public JdbcUsuarioRepository(DataSource dataSource) {
        this.dataSource = Objects.requireNonNull(dataSource);
    }

    @Override public Optional<Usuario> buscarPorLogin(String login) {
        String sql = "SELECT id, login, nome, senha_hash FROM usuario WHERE login = ?";
        try (Connection c = dataSource.getConnection(); PreparedStatement st = c.prepareStatement(sql)) {
            st.setString(1, login);
            try (ResultSet r = st.executeQuery()) {
                if (!r.next()) return Optional.empty();
                return Optional.of(new Usuario(UUID.fromString(r.getString("id")), r.getString("login"),
                        r.getString("nome"), r.getString("senha_hash")));
            }
        } catch (SQLException e) { throw new IllegalStateException("Falha ao consultar usuário no banco.", e); }
    }

    @Override public void salvar(Usuario u) {
        String sql = "INSERT INTO usuario (id, login, nome, senha_hash) VALUES (?, ?, ?, ?)";
        try (Connection c = dataSource.getConnection(); PreparedStatement st = c.prepareStatement(sql)) {
            st.setString(1, u.getId().toString());
            st.setString(2, u.getLogin());
            st.setString(3, u.getNome());
            st.setString(4, u.getSenhaHash());
            st.executeUpdate();
        } catch (SQLException e) { throw new IllegalStateException("Falha ao salvar usuário no banco.", e); }
    }
}
