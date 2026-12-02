package br.com.locadora.service;

import br.com.locadora.exception.RegraNegocioException;

import java.util.List;

/** CRUD genérico da camada Service. */
public interface Service<T> {

    T inserir(T entidade);

    /** @throws RegraNegocioException se não existir */
    T buscarPorId(Long id);

    List<T> listarTodos();

    T atualizar(T entidade);

    void remover(Long id);
}
