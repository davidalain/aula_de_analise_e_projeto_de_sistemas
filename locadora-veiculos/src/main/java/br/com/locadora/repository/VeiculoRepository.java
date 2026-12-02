package br.com.locadora.repository;

import br.com.locadora.dao.VeiculoDao;
import br.com.locadora.model.Veiculo;

import java.util.List;
import java.util.Optional;

public class VeiculoRepository implements Repository<Veiculo> {

    private final VeiculoDao veiculoDao;

    public VeiculoRepository(VeiculoDao veiculoDao) {
        this.veiculoDao = veiculoDao;
    }

    @Override
    public Veiculo inserir(Veiculo veiculo) {
        veiculoDao.inserir(veiculo);
        return veiculo;
    }

    @Override
    public Optional<Veiculo> buscarPorId(Long id) {
        return veiculoDao.buscarPorId(id);
    }

    @Override
    public List<Veiculo> listarTodos() {
        return veiculoDao.listarTodos();
    }

    @Override
    public boolean atualizar(Veiculo veiculo) {
        return veiculoDao.atualizar(veiculo);
    }

    @Override
    public boolean remover(Long id) {
        return veiculoDao.remover(id);
    }

    public Optional<Veiculo> buscarPorPlaca(String placa) {
        return veiculoDao.buscarPorPlaca(placa);
    }

}
