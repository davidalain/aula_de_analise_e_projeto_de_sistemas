package br.com.locadora.service;

import br.com.locadora.exception.RegraNegocioException;
import br.com.locadora.model.Cliente;
import br.com.locadora.model.Locacao;
import br.com.locadora.model.StatusLocacao;
import br.com.locadora.model.Veiculo;
import br.com.locadora.repository.ClienteRepository;
import br.com.locadora.repository.LocacaoRepository;
import br.com.locadora.repository.VeiculoRepository;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.List;

/** Casos de uso: Alugar veículo, Atualizar locação, Devolver veículo, Remover e Consultar locações. */
public class LocacaoService implements Service<Locacao> {

    private final LocacaoRepository locacaoRepository;
    private final ClienteRepository clienteRepository;
    private final VeiculoRepository veiculoRepository;

    public LocacaoService(LocacaoRepository locacaoRepository, ClienteRepository clienteRepository,
                          VeiculoRepository veiculoRepository) {
        this.locacaoRepository = locacaoRepository;
        this.clienteRepository = clienteRepository;
        this.veiculoRepository = veiculoRepository;
    }

    /**
     * «include» Validar dados da locação e «include» Verificar disponibilidade do veículo.
     * Executado ao inserir (alugar) e ao atualizar.
     */
    private void validar(Locacao locacao) {
        if (locacao.getCliente() == null || clienteRepository.buscarPorId(locacao.getCliente().getId()).isEmpty()) {
            throw new RegraNegocioException("Cliente da locação não encontrado");
        }
        Veiculo veiculo = locacao.getVeiculo() == null ? null
                : veiculoRepository.buscarPorId(locacao.getVeiculo().getId()).orElse(null);
        if (veiculo == null) {
            throw new RegraNegocioException("Veículo da locação não encontrado");
        }
        locacao.setVeiculo(veiculo);
        if (locacao.getDataInicio() == null || locacao.getDataPrevistaDevolucao() == null) {
            throw new RegraNegocioException("Datas de início e de devolução prevista são obrigatórias");
        }
        if (locacao.getDataPrevistaDevolucao().isBefore(locacao.getDataInicio())) {
            throw new RegraNegocioException("Devolução prevista não pode ser anterior ao início");
        }
        // Verificar disponibilidade: ao atualizar, a própria locação não conta.
        if (locacaoRepository.existeLocacaoAtivaDoVeiculo(veiculo.getId(), locacao.getId())) {
            throw new RegraNegocioException("Veículo " + veiculo.getPlaca() + " já possui locação ativa");
        }
    }

    /** Alugar veículo. */
    @Override
    public Locacao inserir(Locacao locacao) {
        validar(locacao);
        locacao.setStatus(StatusLocacao.ATIVA);
        locacao.setDataDevolucao(null);
        locacao.setValorTotal(calcularValorTotal(locacao));
        return locacaoRepository.inserir(locacao);
    }

    @Override
    public Locacao buscarPorId(Long id) {
        return locacaoRepository.buscarPorId(id)
                .orElseThrow(() -> new RegraNegocioException("Locação não encontrada: " + id));
    }

    @Override
    public List<Locacao> listarTodos() {
        return locacaoRepository.listarTodos();
    }

    @Override
    public void remover(Long id) {
        if (!locacaoRepository.remover(id)) {
            throw new RegraNegocioException("Locação não encontrada: " + id);
        }
    }

    /** Atualizar locação: apenas locações ativas. */
    @Override
    public Locacao atualizar(Locacao locacao) {
        if (!buscarPorId(locacao.getId()).isAtiva()) {
            throw new RegraNegocioException("Locação finalizada não pode ser alterada");
        }
        validar(locacao);
        locacao.setStatus(StatusLocacao.ATIVA);
        locacao.setDataDevolucao(null);
        locacao.setValorTotal(calcularValorTotal(locacao));
        locacaoRepository.atualizar(locacao);
        return locacao;
    }

    public Locacao alugarVeiculo(Cliente cliente, Veiculo veiculo, LocalDate dataInicio, LocalDate dataPrevista) {
        return inserir(new Locacao(cliente, veiculo, dataInicio, dataPrevista));
    }

    /**
     * Devolver veículo: finaliza a locação, libera o veículo e recalcula o valor
     * pela data efetiva de devolução. «include» Calcular valor total.
     */
    public Locacao devolverVeiculo(Long locacaoId, LocalDate dataDevolucao) {
        Locacao locacao = buscarPorId(locacaoId);
        if (!locacao.isAtiva()) {
            throw new RegraNegocioException("Locação já foi finalizada");
        }
        if (dataDevolucao == null || dataDevolucao.isBefore(locacao.getDataInicio())) {
            throw new RegraNegocioException("Data de devolução inválida");
        }
        locacao.setDataDevolucao(dataDevolucao);
        locacao.setStatus(StatusLocacao.FINALIZADA);
        locacao.setValorTotal(calcularValorTotal(locacao));
        locacaoRepository.atualizar(locacao);
        return locacao;
    }

    public List<Locacao> listarPorCliente(Long clienteId) {
        return locacaoRepository.listarPorCliente(clienteId);
    }

    public List<Locacao> listarAtivas() {
        return locacaoRepository.listarPorStatus(StatusLocacao.ATIVA);
    }

    /**
     * «include» Calcular valor total da locação: diárias × valor da diária, mínimo de 1 diária.
     * Usa a data de devolução, se houver; senão, a data prevista.
     */
    public BigDecimal calcularValorTotal(Locacao locacao) {
        LocalDate fim = locacao.getDataDevolucao() != null
                ? locacao.getDataDevolucao()
                : locacao.getDataPrevistaDevolucao();
        long diarias = Math.max(1, ChronoUnit.DAYS.between(locacao.getDataInicio(), fim));
        return locacao.getVeiculo().getValorDiaria().multiply(BigDecimal.valueOf(diarias));
    }
}
