package br.com.locadora.dao;

import br.com.locadora.conn.ConnectionFactory;
import br.com.locadora.exception.DataAccessException;
import br.com.locadora.model.Cliente;

import java.sql.*;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/** DAO da tabela {@code cliente}. */
public class ClienteDao implements DAO<Cliente> {

    private final ConnectionFactory connectionFactory;

    public ClienteDao(ConnectionFactory connectionFactory) {
        this.connectionFactory = connectionFactory;
    }

    public void criarTabela() {
        String sql = """
                CREATE TABLE IF NOT EXISTS cliente (
                    id        BIGINT AUTO_INCREMENT PRIMARY KEY,
                    nome      VARCHAR(120) NOT NULL,
                    cpf       CHAR(11)     NOT NULL UNIQUE,
                    telefone  VARCHAR(20),
                    email     VARCHAR(120)
                )
                """;
        executar(sql);
    }

    @Override
    public void inserir(Cliente cliente) {
        String sql = """
                INSERT INTO cliente (nome, cpf, telefone, email)
                VALUES (?, ?, ?, ?)
                """;
        try (Connection con = connectionFactory.getConnection();
             PreparedStatement ps = con.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setString(1, cliente.getNome());
            ps.setString(2, cliente.getCpf());
            ps.setString(3, cliente.getTelefone());
            ps.setString(4, cliente.getEmail());
            ps.executeUpdate();
            try (ResultSet chaves = ps.getGeneratedKeys()) {
                chaves.next();
                cliente.setId(chaves.getLong(1));
            }
        } catch (SQLException e) {
            throw new DataAccessException("Erro ao inserir cliente", e);
        }
    }

    @Override
    public Optional<Cliente> buscarPorId(Long id) {
        String sql = """
                SELECT id, nome, cpf, telefone, email
                  FROM cliente
                 WHERE id = ?
                """;
        return consultar(sql, id).stream().findFirst();
    }

    @Override
    public List<Cliente> listarTodos() {
        String sql = """
                SELECT id, nome, cpf, telefone, email
                  FROM cliente
                 ORDER BY nome
                """;
        return consultar(sql);
    }

    @Override
    public boolean atualizar(Cliente c) {
        String sql = """
                UPDATE cliente
                   SET nome = ?, cpf = ?, telefone = ?, email = ?
                 WHERE id = ?
                """;
        return executar(sql, c.getNome(), c.getCpf(), c.getTelefone(), c.getEmail(), c.getId()) > 0;
    }

    @Override
    public boolean remover(Long id) {
        String sql = """
                DELETE FROM cliente
                 WHERE id = ?
                """;
        return executar(sql, id) > 0;
    }

    public Optional<Cliente> buscarPorCpf(String cpf) {
        String sql = """
                SELECT id, nome, cpf, telefone, email
                  FROM cliente
                 WHERE cpf = ?
                """;
        return consultar(sql, cpf).stream().findFirst();
    }

    public List<Cliente> buscarPorNome(String trechoNome) {
        String sql = """
                SELECT id, nome, cpf, telefone, email
                  FROM cliente
                 WHERE LOWER(nome) LIKE LOWER(?)
                 ORDER BY nome
                """;
        return consultar(sql, "%" + trechoNome + "%");
    }

    private int executar(String sql, Object... parametros) {
        try (Connection con = connectionFactory.getConnection(); PreparedStatement ps = con.prepareStatement(sql)) {
            for (int i = 0; i < parametros.length; i++) {
                ps.setObject(i + 1, parametros[i]);
            }
            return ps.executeUpdate();
        } catch (SQLException e) {
            throw new DataAccessException("Erro ao executar: " + sql, e);
        }
    }

    private List<Cliente> consultar(String sql, Object... parametros) {
        try (Connection con = connectionFactory.getConnection(); PreparedStatement ps = con.prepareStatement(sql)) {
            for (int i = 0; i < parametros.length; i++) {
                ps.setObject(i + 1, parametros[i]);
            }
            try (ResultSet rs = ps.executeQuery()) {
                List<Cliente> clientes = new ArrayList<>();
                while (rs.next()) {
                    clientes.add(new Cliente(
                            rs.getLong("id"),
                            rs.getString("nome"),
                            rs.getString("cpf"),
                            rs.getString("telefone"),
                            rs.getString("email")));
                }
                return clientes;
            }
        } catch (SQLException e) {
            throw new DataAccessException("Erro ao consultar: " + sql, e);
        }
    }
}
