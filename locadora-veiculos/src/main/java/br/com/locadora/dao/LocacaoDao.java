package br.com.locadora.dao;

import br.com.locadora.conn.ConnectionFactory;
import br.com.locadora.exception.DataAccessException;
import br.com.locadora.model.Cliente;
import br.com.locadora.model.Locacao;
import br.com.locadora.model.StatusLocacao;
import br.com.locadora.model.Veiculo;

import java.sql.*;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * DAO da tabela {@code locacao}. Lê apenas esta tabela: cliente e veículo
 * vêm só com o id preenchido e são completados pelo LocacaoRepository.
 */
public class LocacaoDao implements DAO<Locacao> {

    private final ConnectionFactory connectionFactory;

    public LocacaoDao(ConnectionFactory connectionFactory) {
        this.connectionFactory = connectionFactory;
    }

    public void criarTabela() {
        String sql = """
                CREATE TABLE IF NOT EXISTS locacao (
                    id                       BIGINT AUTO_INCREMENT PRIMARY KEY,
                    cliente_id               BIGINT        NOT NULL REFERENCES cliente (id),
                    veiculo_id               BIGINT        NOT NULL REFERENCES veiculo (id),
                    data_inicio              DATE          NOT NULL,
                    data_prevista_devolucao  DATE          NOT NULL,
                    data_devolucao           DATE,
                    valor_total              DECIMAL(10,2) NOT NULL,
                    status                   VARCHAR(20)   NOT NULL
                )
                """;
        executar(sql);
    }

    @Override
    public void inserir(Locacao l) {
        String sql = """
                INSERT INTO locacao (cliente_id, veiculo_id, data_inicio, data_prevista_devolucao,
                                     data_devolucao, valor_total, status)
                VALUES (?, ?, ?, ?, ?, ?, ?)
                """;
        try (Connection con = connectionFactory.getConnection();
             PreparedStatement ps = con.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setLong(1, l.getCliente().getId());
            ps.setLong(2, l.getVeiculo().getId());
            ps.setObject(3, l.getDataInicio());
            ps.setObject(4, l.getDataPrevistaDevolucao());
            ps.setObject(5, l.getDataDevolucao());
            ps.setBigDecimal(6, l.getValorTotal());
            ps.setString(7, l.getStatus().name());
            ps.executeUpdate();
            try (ResultSet chaves = ps.getGeneratedKeys()) {
                chaves.next();
                l.setId(chaves.getLong(1));
            }
        } catch (SQLException e) {
            throw new DataAccessException("Erro ao inserir locação", e);
        }
    }

    @Override
    public Optional<Locacao> buscarPorId(Long id) {
        String sql = """
                SELECT id, cliente_id, veiculo_id, data_inicio, data_prevista_devolucao,
                       data_devolucao, valor_total, status
                  FROM locacao
                 WHERE id = ?
                """;
        return consultar(sql, id).stream().findFirst();
    }

    @Override
    public List<Locacao> listarTodos() {
        String sql = """
                SELECT id, cliente_id, veiculo_id, data_inicio, data_prevista_devolucao,
                       data_devolucao, valor_total, status
                  FROM locacao
                 ORDER BY data_inicio DESC, id DESC
                """;
        return consultar(sql);
    }

    @Override
    public boolean atualizar(Locacao l) {
        String sql = """
                UPDATE locacao
                   SET cliente_id = ?, veiculo_id = ?, data_inicio = ?, data_prevista_devolucao = ?,
                       data_devolucao = ?, valor_total = ?, status = ?
                 WHERE id = ?
                """;
        return executar(sql, l.getCliente().getId(), l.getVeiculo().getId(), l.getDataInicio(),
                l.getDataPrevistaDevolucao(), l.getDataDevolucao(), l.getValorTotal(), l.getStatus().name(),
                l.getId()) > 0;
    }

    @Override
    public boolean remover(Long id) {
        String sql = """
                DELETE FROM locacao
                 WHERE id = ?
                """;
        return executar(sql, id) > 0;
    }

    public List<Locacao> listarPorCliente(Long clienteId) {
        String sql = """
                SELECT id, cliente_id, veiculo_id, data_inicio, data_prevista_devolucao,
                       data_devolucao, valor_total, status
                  FROM locacao
                 WHERE cliente_id = ?
                 ORDER BY data_inicio DESC, id DESC
                """;
        return consultar(sql, clienteId);
    }

    public List<Locacao> listarPorStatus(StatusLocacao status) {
        String sql = """
                SELECT id, cliente_id, veiculo_id, data_inicio, data_prevista_devolucao,
                       data_devolucao, valor_total, status
                  FROM locacao
                 WHERE status = ?
                 ORDER BY data_inicio DESC, id DESC
                """;
        return consultar(sql, status.name());
    }

    public long contarPorCliente(Long clienteId) {
        String sql = """
                SELECT COUNT(*)
                  FROM locacao
                 WHERE cliente_id = ?
                """;
        return contar(sql, clienteId);
    }

    public long contarPorVeiculo(Long veiculoId) {
        String sql = """
                SELECT COUNT(*)
                  FROM locacao
                 WHERE veiculo_id = ?
                """;
        return contar(sql, veiculoId);
    }

    /** {@code locacaoIgnoradaId} exclui uma locação da contagem (a própria, ao atualizar); pode ser null. */
    public long contarAtivasDoVeiculo(Long veiculoId, Long locacaoIgnoradaId) {
        String sql = """
                SELECT COUNT(*)
                  FROM locacao
                 WHERE veiculo_id = ?
                   AND status = 'ATIVA'
                   AND id <> COALESCE(?, -1)
                """;
        return contar(sql, veiculoId, locacaoIgnoradaId);
    }

    private int executar(String sql, Object... parametros) {
        try (Connection con = connectionFactory.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {
            for (int i = 0; i < parametros.length; i++) {
                ps.setObject(i + 1, parametros[i]);
            }
            return ps.executeUpdate();
        } catch (SQLException e) {
            throw new DataAccessException("Erro ao executar: " + sql, e);
        }
    }

    private long contar(String sql, Object... parametros) {
        try (Connection con = connectionFactory.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {
            for (int i = 0; i < parametros.length; i++) {
                ps.setObject(i + 1, parametros[i]);
            }
            try (ResultSet rs = ps.executeQuery()) {
                rs.next();
                return rs.getLong(1);
            }
        } catch (SQLException e) {
            throw new DataAccessException("Erro ao consultar: " + sql, e);
        }
    }

    private List<Locacao> consultar(String sql, Object... parametros) {
        try (Connection con = connectionFactory.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {
            for (int i = 0; i < parametros.length; i++) {
                ps.setObject(i + 1, parametros[i]);
            }
            try (ResultSet rs = ps.executeQuery()) {
                List<Locacao> locacoes = new ArrayList<>();
                while (rs.next()) {
                    Locacao l = new Locacao();
                    l.setId(rs.getLong("id"));
                    l.setCliente(new Cliente(rs.getLong("cliente_id"), null, null, null, null));
                    l.setVeiculo(new Veiculo(rs.getLong("veiculo_id"), null, null, null, 0, null));
                    l.setDataInicio(rs.getObject("data_inicio", LocalDate.class));
                    l.setDataPrevistaDevolucao(rs.getObject("data_prevista_devolucao", LocalDate.class));
                    l.setDataDevolucao(rs.getObject("data_devolucao", LocalDate.class));
                    l.setValorTotal(rs.getBigDecimal("valor_total"));
                    l.setStatus(StatusLocacao.valueOf(rs.getString("status")));
                    locacoes.add(l);
                }
                return locacoes;
            }
        } catch (SQLException e) {
            throw new DataAccessException("Erro ao consultar: " + sql, e);
        }
    }
}
