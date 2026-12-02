package br.com.locadora.dao;

import br.com.locadora.conn.ConnectionFactory;
import br.com.locadora.exception.DataAccessException;
import br.com.locadora.model.Veiculo;

import java.sql.*;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/** DAO da tabela {@code veiculo}. */
public class VeiculoDao implements DAO<Veiculo> {

    private final ConnectionFactory connectionFactory;

    public VeiculoDao(ConnectionFactory connectionFactory) {
        this.connectionFactory = connectionFactory;
    }

    public void criarTabela() {
        String sql = """
                CREATE TABLE IF NOT EXISTS veiculo (
                    id            BIGINT AUTO_INCREMENT PRIMARY KEY,
                    placa         CHAR(7)       NOT NULL UNIQUE,
                    marca         VARCHAR(60)   NOT NULL,
                    modelo        VARCHAR(60)   NOT NULL,
                    ano           INT           NOT NULL,
                    valor_diaria  DECIMAL(10,2) NOT NULL
                )
                """;
        executar(sql);
    }

    @Override
    public void inserir(Veiculo veiculo) {
        String sql = """
                INSERT INTO veiculo (placa, marca, modelo, ano, valor_diaria)
                VALUES (?, ?, ?, ?, ?)
                """;
        try (Connection con = connectionFactory.getConnection();
             PreparedStatement ps = con.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setString(1, veiculo.getPlaca());
            ps.setString(2, veiculo.getMarca());
            ps.setString(3, veiculo.getModelo());
            ps.setInt(4, veiculo.getAno());
            ps.setBigDecimal(5, veiculo.getValorDiaria());
            ps.executeUpdate();
            try (ResultSet chaves = ps.getGeneratedKeys()) {
                chaves.next();
                veiculo.setId(chaves.getLong(1));
            }
        } catch (SQLException e) {
            throw new DataAccessException("Erro ao inserir veículo", e);
        }
    }

    @Override
    public Optional<Veiculo> buscarPorId(Long id) {
        String sql = """
                SELECT id, placa, marca, modelo, ano, valor_diaria
                  FROM veiculo
                 WHERE id = ?
                """;
        return consultar(sql, id).stream().findFirst();
    }

    @Override
    public List<Veiculo> listarTodos() {
        String sql = """
                SELECT id, placa, marca, modelo, ano, valor_diaria
                  FROM veiculo
                 ORDER BY marca, modelo
                """;
        return consultar(sql);
    }

    @Override
    public boolean atualizar(Veiculo v) {
        String sql = """
                UPDATE veiculo
                   SET placa = ?, marca = ?, modelo = ?, ano = ?, valor_diaria = ?
                 WHERE id = ?
                """;
        return executar(sql, v.getPlaca(), v.getMarca(), v.getModelo(), v.getAno(), v.getValorDiaria(),
                v.getId()) > 0;
    }

    @Override
    public boolean remover(Long id) {
        String sql = """
                DELETE FROM veiculo
                 WHERE id = ?
                """;
        return executar(sql, id) > 0;
    }

    public Optional<Veiculo> buscarPorPlaca(String placa) {
        String sql = """
                SELECT id, placa, marca, modelo, ano, valor_diaria
                  FROM veiculo
                 WHERE placa = ?
                """;
        return consultar(sql, placa).stream().findFirst();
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

    private List<Veiculo> consultar(String sql, Object... parametros) {
        try (Connection con = connectionFactory.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {
            for (int i = 0; i < parametros.length; i++) {
                ps.setObject(i + 1, parametros[i]);
            }
            try (ResultSet rs = ps.executeQuery()) {
                List<Veiculo> veiculos = new ArrayList<>();
                while (rs.next()) {
                    veiculos.add(new Veiculo(
                            rs.getLong("id"),
                            rs.getString("placa"),
                            rs.getString("marca"),
                            rs.getString("modelo"),
                            rs.getInt("ano"),
                            rs.getBigDecimal("valor_diaria")));
                }
                return veiculos;
            }
        } catch (SQLException e) {
            throw new DataAccessException("Erro ao consultar: " + sql, e);
        }
    }
}
