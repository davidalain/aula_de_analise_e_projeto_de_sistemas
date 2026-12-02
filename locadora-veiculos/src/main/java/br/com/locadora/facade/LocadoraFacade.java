package br.com.locadora.facade;

import br.com.locadora.conn.ConnectionFactory;
import br.com.locadora.dao.ClienteDao;
import br.com.locadora.dao.LocacaoDao;
import br.com.locadora.dao.VeiculoDao;
import br.com.locadora.dto.ClienteDTO;
import br.com.locadora.dto.LocacaoDTO;
import br.com.locadora.dto.VeiculoDTO;
import br.com.locadora.model.Cliente;
import br.com.locadora.model.Locacao;
import br.com.locadora.model.Veiculo;
import br.com.locadora.repository.ClienteRepository;
import br.com.locadora.repository.LocacaoRepository;
import br.com.locadora.repository.VeiculoRepository;
import br.com.locadora.service.ClienteService;
import br.com.locadora.service.LocacaoService;
import br.com.locadora.service.VeiculoService;

import java.time.LocalDate;
import java.util.List;

/**
 * Camada mais alta: um método por caso de uso do ator Atendente.
 * Recebe e devolve DTOs e combina serviços quando o caso de uso precisa
 * (ex.: Alugar veículo busca o cliente pelo CPF, o veículo pela placa e cria a
 * locação).
 */
public class LocadoraFacade {

    private final ClienteService clienteService;
    private final VeiculoService veiculoService;
    private final LocacaoService locacaoService;

    public LocadoraFacade() {
        this("jdbc:h2:mem:locadora;DB_CLOSE_DELAY=-1");
    }

    /** Monta as camadas DAO → Repository → Service e cria as tabelas. */
    public LocadoraFacade(String urlJdbc) {
        ConnectionFactory connectionFactory = new ConnectionFactory(urlJdbc);

        ClienteDao clienteDao = new ClienteDao(connectionFactory);
        VeiculoDao veiculoDao = new VeiculoDao(connectionFactory);
        LocacaoDao locacaoDao = new LocacaoDao(connectionFactory);

        clienteDao.criarTabela();
        veiculoDao.criarTabela();
        locacaoDao.criarTabela();

        ClienteRepository clienteRepository = new ClienteRepository(clienteDao);
        VeiculoRepository veiculoRepository = new VeiculoRepository(veiculoDao);
        LocacaoRepository locacaoRepository = new LocacaoRepository(locacaoDao, clienteDao, veiculoDao);

        this.clienteService = new ClienteService(clienteRepository, locacaoRepository);
        this.veiculoService = new VeiculoService(veiculoRepository, locacaoRepository);
        this.locacaoService = new LocacaoService(locacaoRepository, clienteRepository, veiculoRepository);
    }

    // ---------- Gestão de Clientes ----------

    public ClienteDTO cadastrarCliente(ClienteDTO dto) {
        Cliente cliente = new Cliente(null, dto.nome(), dto.cpf(), dto.telefone(), dto.email());
        return paraDto(clienteService.inserir(cliente));
    }

    public ClienteDTO atualizarCliente(ClienteDTO dto) {
        Cliente cliente = new Cliente(dto.id(), dto.nome(), dto.cpf(), dto.telefone(), dto.email());
        return paraDto(clienteService.atualizar(cliente));
    }

    public void removerCliente(Long id) {
        clienteService.remover(id);
    }

    public List<ClienteDTO> consultarClientes() {
        return clienteService.listarTodos()
                .stream()
                .map(LocadoraFacade::paraDto)
                .toList();
    }

    public ClienteDTO consultarClientePorCpf(String cpf) {
        return paraDto(clienteService.buscarPorCpf(cpf));
    }

    public List<ClienteDTO> pesquisarClientesPorNome(String trechoNome) {
        return clienteService.pesquisarPorNome(trechoNome)
                .stream()
                .map(LocadoraFacade::paraDto)
                .toList();
    }

    // ---------- Gestão de Veículos ----------

    public VeiculoDTO cadastrarVeiculo(VeiculoDTO dto) {
        Veiculo veiculo = new Veiculo(null, dto.placa(), dto.marca(), dto.modelo(), dto.ano(), dto.valorDiaria());
        return paraDto(veiculoService.inserir(veiculo));
    }

    public VeiculoDTO atualizarVeiculo(VeiculoDTO dto) {
        Veiculo veiculo = new Veiculo(dto.id(), dto.placa(), dto.marca(), dto.modelo(), dto.ano(), dto.valorDiaria());
        return paraDto(veiculoService.atualizar(veiculo));
    }

    public void removerVeiculo(Long id) {
        veiculoService.remover(id);
    }

    public List<VeiculoDTO> consultarVeiculos() {
        return veiculoService.listarTodos()
                .stream()
                .map(this::paraDto)
                .toList();
    }

    public VeiculoDTO consultarVeiculoPorPlaca(String placa) {
        return paraDto(veiculoService.buscarPorPlaca(placa));
    }

    // ---------- Gestão de Locações ----------

    public LocacaoDTO alugarVeiculo(String cpf, String placa, LocalDate dataInicio, LocalDate dataPrevista) {
        Cliente cliente = clienteService.buscarPorCpf(cpf);
        Veiculo veiculo = veiculoService.buscarPorPlaca(placa);
        return paraDto(locacaoService.alugarVeiculo(cliente, veiculo, dataInicio, dataPrevista));
    }

    public LocacaoDTO atualizarLocacao(Long id, String cpf, String placa, LocalDate dataInicio,
            LocalDate dataPrevista) {
        Locacao locacao = new Locacao(clienteService.buscarPorCpf(cpf), veiculoService.buscarPorPlaca(placa),
                dataInicio, dataPrevista);
        locacao.setId(id);
        return paraDto(locacaoService.atualizar(locacao));
    }

    public LocacaoDTO devolverVeiculo(Long locacaoId, LocalDate dataDevolucao) {
        return paraDto(locacaoService.devolverVeiculo(locacaoId, dataDevolucao));
    }

    public void removerLocacao(Long id) {
        locacaoService.remover(id);
    }

    public List<LocacaoDTO> consultarLocacoes() {
        return locacaoService.listarTodos()
                .stream()
                .map(LocadoraFacade::paraDto)
                .toList();
    }

    public LocacaoDTO consultarLocacao(Long id) {
        return paraDto(locacaoService.buscarPorId(id));
    }

    public List<LocacaoDTO> consultarLocacoesDoCliente(String cpf) {
        Cliente cliente = clienteService.buscarPorCpf(cpf);
        return locacaoService.listarPorCliente(cliente.getId())
                .stream()
                .map(LocadoraFacade::paraDto)
                .toList();
    }

    public List<LocacaoDTO> consultarLocacoesAtivas() {
        return locacaoService.listarAtivas()
                .stream()
                .map(LocadoraFacade::paraDto)
                .toList();
    }

    // ---------- Conversões entidade → DTO ----------

    private static ClienteDTO paraDto(Cliente c) {
        return new ClienteDTO(c.getId(), c.getNome(), c.getCpf(), c.getTelefone(), c.getEmail());
    }

    private VeiculoDTO paraDto(Veiculo v) {
        return new VeiculoDTO(v.getId(), v.getPlaca(), v.getMarca(), v.getModelo(), v.getAno(), v.getValorDiaria(),
                veiculoService.estaDisponivel(v.getId()));
    }

    private static LocacaoDTO paraDto(Locacao l) {
        return new LocacaoDTO(l.getId(), l.getCliente().getNome(), l.getCliente().getCpf(), l.getVeiculo().getPlaca(),
                l.getDataInicio(), l.getDataPrevistaDevolucao(), l.getDataDevolucao(), l.getValorTotal(),
                l.getStatus().name());
    }
}
