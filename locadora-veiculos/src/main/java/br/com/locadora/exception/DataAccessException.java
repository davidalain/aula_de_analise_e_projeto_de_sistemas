package br.com.locadora.exception;

/** Erro de acesso ao banco, encapsulando a SQLException (checked) do JDBC. */
public class DataAccessException extends RuntimeException {

    public DataAccessException(String mensagem, Throwable causa) {
        super(mensagem, causa);
    }
}
