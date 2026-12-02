package br.com.locadora.repository;

import java.util.List;
import java.util.Optional;

/** CRUD genérico da camada Repository. */
public interface Repository<T> {

    /** Insere a entidade e devolve-a com o id preenchido. */
    T inserir(T entidade);

    Optional<T> buscarPorId(Long id);

    List<T> listarTodos();

    /** @return {@code false} se a entidade não existir */
    boolean atualizar(T entidade);

    /** @return {@code false} se a entidade não existir */
    boolean remover(Long id);
}
