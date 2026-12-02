package br.com.locadora.service;

import br.com.locadora.exception.RegraNegocioException;
import br.com.locadora.model.Veiculo;
import br.com.locadora.repository.LocacaoRepository;
import br.com.locadora.repository.VeiculoRepository;

import java.math.BigDecimal;
import java.util.List;
import java.util.Objects;

/** Casos de uso: Cadastrar, Atualizar, Remover e Consultar veículos. */
public class VeiculoService implements Service<Veiculo> {

    /*
     * Placa no formato antigo (ABC1234) ou Mercosul (ABC1D23). As duas alternativas são separadas por "|":
     *   [A-Z]{3}[0-9]{4}             → 3 letras maiúsculas seguidas de 4 dígitos.          Ex.: ABC1234
     *   [A-Z]{3}[0-9][A-Z][0-9]{2}   → 3 letras, 1 dígito, 1 letra e 2 dígitos (Mercosul). Ex.: BRA2E19
     * [A-Z] aceita uma letra maiúscula; [0-9], um dígito; {n} repete o item anterior n vezes.
     */
    private static final String REGEX_PLACA = "[A-Z]{3}[0-9]{4}|[A-Z]{3}[0-9][A-Z][0-9]{2}";

    private final VeiculoRepository veiculoRepository;
    private final LocacaoRepository locacaoRepository;

    public VeiculoService(VeiculoRepository veiculoRepository, LocacaoRepository locacaoRepository) {
        this.veiculoRepository = veiculoRepository;
        this.locacaoRepository = locacaoRepository;
    }

    @Override
    public Veiculo inserir(Veiculo veiculo) {
        validar(veiculo);
        return veiculoRepository.inserir(veiculo);
    }

    @Override
    public Veiculo buscarPorId(Long id) {
        return veiculoRepository.buscarPorId(id)
                .orElseThrow(() -> new RegraNegocioException("Veículo não encontrado: " + id));
    }

    @Override
    public List<Veiculo> listarTodos() {
        return veiculoRepository.listarTodos();
    }

    @Override
    public Veiculo atualizar(Veiculo veiculo) {
        validar(veiculo);
        if (!veiculoRepository.atualizar(veiculo)) {
            throw new RegraNegocioException("Veículo não encontrado: " + veiculo.getId());
        }
        return veiculo;
    }

    @Override
    public void remover(Long id) {
        if (locacaoRepository.existeLocacaoDoVeiculo(id)) {
            throw new RegraNegocioException("Veículo possui locações e não pode ser removido");
        }
        if (!veiculoRepository.remover(id)) {
            throw new RegraNegocioException("Veículo não encontrado: " + id);
        }
    }

    /** «include» Validar dados do veículo (placa). Executado ao inserir e ao atualizar. */
    private void validar(Veiculo veiculo) {
        if (!isPlacaValida(veiculo.getPlaca())) {
            throw new RegraNegocioException("Placa inválida (use ABC1234 ou ABC1D23): " + veiculo.getPlaca());
        }
        veiculo.setPlaca(normalizarPlaca(veiculo.getPlaca()));
        if (veiculo.getMarca() == null || veiculo.getMarca().isBlank()
                || veiculo.getModelo() == null || veiculo.getModelo().isBlank()) {
            throw new RegraNegocioException("Marca e modelo são obrigatórios");
        }
        if (veiculo.getValorDiaria() == null || veiculo.getValorDiaria().compareTo(BigDecimal.ZERO) <= 0) {
            throw new RegraNegocioException("Valor da diária deve ser maior que zero");
        }

        veiculoRepository.buscarPorPlaca(veiculo.getPlaca())
                .filter(outro -> !Objects.equals(outro.getId(), veiculo.getId()))
                .ifPresent(outro -> {
                    throw new RegraNegocioException("Já existe veículo com a placa " + veiculo.getPlaca());
                });
    }

    public Veiculo buscarPorPlaca(String placa) {
        return veiculoRepository.buscarPorPlaca(normalizarPlaca(placa))
                .orElseThrow(() -> new RegraNegocioException("Veículo não encontrado com a placa " + placa));
    }

    /** «include» Verificar disponibilidade do veículo, a partir de Consultar veículos (RF24, RN16). */
    public boolean estaDisponivel(Long veiculoId) {
        return !locacaoRepository.existeLocacaoAtivaDoVeiculo(veiculoId, null);
    }

    static boolean isPlacaValida(String placa) {
        // String.matches exige que a placa INTEIRA case com REGEX_PLACA (não basta conter o padrão).
        // A placa é normalizada antes, para "abc-1234" ser validada como "ABC1234".
        return placa != null && normalizarPlaca(placa).matches(REGEX_PLACA);
    }

    /** "abc-1234" → "ABC1234" */
    private static String normalizarPlaca(String placa) {
        // [\s-] casa um caractere de espaço em branco (\s: espaço, tab, quebra de linha) ou um hífen.
        // replaceAll troca cada ocorrência por "", removendo-as; depois tudo vira maiúsculo.
        // Em Java a barra precisa ser escapada: "\\s" na string vira \s na regex.
        return placa == null ? null : placa.replaceAll("[\\s-]", "").toUpperCase();
    }
}
