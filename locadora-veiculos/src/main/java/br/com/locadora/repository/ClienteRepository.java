package br.com.locadora.repository;

import br.com.locadora.dao.ClienteDao;
import br.com.locadora.model.Cliente;

import java.util.List;
import java.util.Optional;

public class ClienteRepository implements Repository<Cliente> {

    private final ClienteDao clienteDao;

    public ClienteRepository(ClienteDao clienteDao) {
        this.clienteDao = clienteDao;
    }

    @Override
    public Cliente inserir(Cliente cliente) {
        clienteDao.inserir(cliente);
        return cliente;
    }

    @Override
    public Optional<Cliente> buscarPorId(Long id) {
        return clienteDao.buscarPorId(id);
    }

    @Override
    public List<Cliente> listarTodos() {
        return clienteDao.listarTodos();
    }

    @Override
    public boolean atualizar(Cliente cliente) {
        return clienteDao.atualizar(cliente);
    }

    @Override
    public boolean remover(Long id) {
        return clienteDao.remover(id);
    }

    public Optional<Cliente> buscarPorCpf(String cpf) {
        return clienteDao.buscarPorCpf(cpf);
    }

    public List<Cliente> buscarPorNome(String trechoNome) {
        return clienteDao.buscarPorNome(trechoNome);
    }
}
