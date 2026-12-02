package br.com.locadora.repository;

import br.com.locadora.dao.ClienteDao;
import br.com.locadora.dao.LocacaoDao;
import br.com.locadora.dao.VeiculoDao;
import br.com.locadora.model.Locacao;
import br.com.locadora.model.StatusLocacao;

import java.util.List;
import java.util.Optional;

/**
 * A Locação envolve três tabelas (locacao, cliente, veiculo).
 * O repositório usa os três DAOs para entregar a locação completa.
 */
public class LocacaoRepository implements Repository<Locacao> {

    private final LocacaoDao locacaoDao;
    private final ClienteDao clienteDao;
    private final VeiculoDao veiculoDao;

    public LocacaoRepository(LocacaoDao locacaoDao, ClienteDao clienteDao, VeiculoDao veiculoDao) {
        this.locacaoDao = locacaoDao;
        this.clienteDao = clienteDao;
        this.veiculoDao = veiculoDao;
    }

    @Override
    public Locacao inserir(Locacao locacao) {
        locacaoDao.inserir(locacao);
        return locacao;
    }

    @Override
    public Optional<Locacao> buscarPorId(Long id) {
        return locacaoDao.buscarPorId(id).map(this::completar);
    }

    @Override
    public List<Locacao> listarTodos() {
        return locacaoDao.listarTodos().stream().map(this::completar).toList();
    }

    @Override
    public boolean atualizar(Locacao locacao) {
        return locacaoDao.atualizar(locacao);
    }

    @Override
    public boolean remover(Long id) {
        return locacaoDao.remover(id);
    }

    public List<Locacao> listarPorCliente(Long clienteId) {
        return locacaoDao.listarPorCliente(clienteId).stream().map(this::completar).toList();
    }

    public List<Locacao> listarPorStatus(StatusLocacao status) {
        return locacaoDao.listarPorStatus(status).stream().map(this::completar).toList();
    }

    public boolean existeLocacaoDoCliente(Long clienteId) {
        return locacaoDao.contarPorCliente(clienteId) > 0;
    }

    public boolean existeLocacaoDoVeiculo(Long veiculoId) {
        return locacaoDao.contarPorVeiculo(veiculoId) > 0;
    }

    /** @param locacaoIgnoradaId locação desconsiderada (a própria, ao atualizar); pode ser null */
    public boolean existeLocacaoAtivaDoVeiculo(Long veiculoId, Long locacaoIgnoradaId) {
        return locacaoDao.contarAtivasDoVeiculo(veiculoId, locacaoIgnoradaId) > 0;
    }

    /** O DAO devolve cliente e veículo só com o id; aqui eles são carregados por inteiro. */
    private Locacao completar(Locacao locacao) {
        locacao.setCliente(clienteDao.buscarPorId(locacao.getCliente().getId()).orElseThrow());
        locacao.setVeiculo(veiculoDao.buscarPorId(locacao.getVeiculo().getId()).orElseThrow());
        return locacao;
    }
}
