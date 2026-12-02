package br.com.locadora.dao;

import java.util.List;
import java.util.Optional;

/** CRUD genérico da camada DAO. Cada implementação escreve o SQL da sua tabela. */
public interface DAO<T> {

    /** Insere a entidade e preenche o id gerado pelo banco. */
    void inserir(T entidade);

    Optional<T> buscarPorId(Long id);

    List<T> listarTodos();

    /** @return {@code false} se nenhuma linha foi alterada */
    boolean atualizar(T entidade);

    /** @return {@code false} se nenhuma linha foi removida */
    boolean remover(Long id);
}
