package br.com.locadora.service;

import br.com.locadora.exception.RegraNegocioException;
import br.com.locadora.model.Cliente;
import br.com.locadora.repository.ClienteRepository;
import br.com.locadora.repository.LocacaoRepository;

import java.util.List;
import java.util.Objects;

/** Casos de uso: Cadastrar, Atualizar, Remover e Consultar clientes. */
public class ClienteService implements Service<Cliente> {

    private final ClienteRepository clienteRepository;
    private final LocacaoRepository locacaoRepository;

    public ClienteService(ClienteRepository clienteRepository, LocacaoRepository locacaoRepository) {
        this.clienteRepository = clienteRepository;
        this.locacaoRepository = locacaoRepository;
    }

    @Override
    public Cliente inserir(Cliente cliente) {
        validar(cliente);
        return clienteRepository.inserir(cliente);
    }

    @Override
    public Cliente buscarPorId(Long id) {
        return clienteRepository.buscarPorId(id)
                .orElseThrow(() -> new RegraNegocioException("Cliente não encontrado: " + id));
    }

    @Override
    public List<Cliente> listarTodos() {
        return clienteRepository.listarTodos();
    }

    @Override
    public Cliente atualizar(Cliente cliente) {
        validar(cliente);
        if (!clienteRepository.atualizar(cliente)) {
            throw new RegraNegocioException("Cliente não encontrado: " + cliente.getId());
        }
        return cliente;
    }

    @Override
    public void remover(Long id) {
        if (locacaoRepository.existeLocacaoDoCliente(id)) {
            throw new RegraNegocioException("Cliente possui locações e não pode ser removido");
        }
        if (!clienteRepository.remover(id)) {
            throw new RegraNegocioException("Cliente não encontrado: " + id);
        }
    }

    /** «include» Validar dados do cliente (CPF). Executado ao inserir e ao atualizar. */
    private void validar(Cliente cliente) {
        if (cliente.getNome() == null || cliente.getNome().isBlank()) {
            throw new RegraNegocioException("Nome do cliente é obrigatório");
        }
        if (!isCpfValido(cliente.getCpf())) {
            throw new RegraNegocioException("CPF inválido: " + cliente.getCpf());
        }
        cliente.setCpf(somenteDigitos(cliente.getCpf()));

        clienteRepository.buscarPorCpf(cliente.getCpf())
                .filter(outro -> !Objects.equals(outro.getId(), cliente.getId()))
                .ifPresent(outro -> {
                    throw new RegraNegocioException("Já existe cliente com o CPF " + cliente.getCpf());
                });
    }

    public Cliente buscarPorCpf(String cpf) {
        return clienteRepository.buscarPorCpf(somenteDigitos(cpf))
                .orElseThrow(() -> new RegraNegocioException("Cliente não encontrado com o CPF " + cpf));
    }

    public List<Cliente> pesquisarPorNome(String trechoNome) {
        return clienteRepository.buscarPorNome(trechoNome.trim());
    }

    /** Valida os dois dígitos verificadores do CPF (módulo 11). */
    static boolean isCpfValido(String cpf) {
        String d = somenteDigitos(cpf);
        if (d == null || d.length() != 11 || d.chars().distinct().count() == 1) {
            return false;
        }
        return digitoVerificador(d, 9) == d.charAt(9) - '0'
                && digitoVerificador(d, 10) == d.charAt(10) - '0';
    }

    private static int digitoVerificador(String digitos, int quantidade) {
        int soma = 0;
        for (int i = 0; i < quantidade; i++) {
            soma += (digitos.charAt(i) - '0') * (quantidade + 1 - i);
        }
        int resto = soma % 11;
        return resto < 2 ? 0 : 11 - resto;
    }

    private static String somenteDigitos(String texto) {
        // \D casa qualquer caractere que NÃO seja dígito (o oposto de \d, que é [0-9]).
        // replaceAll remove todos eles: "529.982.247-25" → "52998224725".
        // Em Java a barra precisa ser escapada: "\\D" na string vira \D na regex.
        return texto == null ? null : texto.replaceAll("\\D", "");
    }
}
