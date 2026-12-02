package br.com.locadora.facade;

import br.com.locadora.dto.ClienteDTO;
import br.com.locadora.dto.LocacaoDTO;
import br.com.locadora.dto.VeiculoDTO;
import br.com.locadora.exception.RegraNegocioException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

/** Exercita todas as camadas (Facade → Service → Repository → DAO) sobre um H2 em memória. */
class LocadoraFacadeTest {

    private static final LocalDate HOJE = LocalDate.of(2026, 10, 20);
    private static final String CPF = "529.982.247-25";

    private LocadoraFacade facade;

    @BeforeEach
    void setUp() {
        facade = new LocadoraFacade("jdbc:h2:mem:" + UUID.randomUUID() + ";DB_CLOSE_DELAY=-1");
    }

    @Test
    void crudDeCliente() {
        ClienteDTO ana = facade.cadastrarCliente(new ClienteDTO(null, "Ana Souza", CPF, null, null));
        assertEquals("52998224725", ana.cpf());

        facade.atualizarCliente(new ClienteDTO(ana.id(), "Ana Lima", CPF, "81 9999-0000", null));
        assertEquals("Ana Lima", facade.consultarClientePorCpf(CPF).nome());
        assertEquals(1, facade.pesquisarClientesPorNome("lima").size());

        assertThrows(RegraNegocioException.class,
                () -> facade.cadastrarCliente(new ClienteDTO(null, "Outra", CPF, null, null)));
        assertThrows(RegraNegocioException.class,
                () -> facade.cadastrarCliente(new ClienteDTO(null, "CPF ruim", "123.456.789-00", null, null)));

        facade.removerCliente(ana.id());
        assertTrue(facade.consultarClientes().isEmpty());
    }

    @Test
    void crudDeVeiculo() {
        VeiculoDTO gol = facade.cadastrarVeiculo(veiculo(null, "bra-2e19", "150.00"));
        assertEquals("BRA2E19", gol.placa());

        facade.atualizarVeiculo(veiculo(gol.id(), "BRA2E19", "160.00"));
        assertEquals(new BigDecimal("160.00"), facade.consultarVeiculoPorPlaca("BRA2E19").valorDiaria());

        assertThrows(RegraNegocioException.class, () -> facade.cadastrarVeiculo(veiculo(null, "BRA2E19", "10")));
        assertThrows(RegraNegocioException.class, () -> facade.cadastrarVeiculo(veiculo(null, "AB-123", "10")));

        facade.removerVeiculo(gol.id());
        assertTrue(facade.consultarVeiculos().isEmpty());
    }

    @Test
    void fluxoDeLocacao() {
        facade.cadastrarCliente(new ClienteDTO(null, "Ana Souza", CPF, null, null));
        facade.cadastrarVeiculo(veiculo(null, "ABC1234", "120.00"));
        facade.cadastrarVeiculo(veiculo(null, "BRA2E19", "150.00"));

        // Alugar: valor pela data prevista; veículo fica indisponível
        LocacaoDTO locacao = facade.alugarVeiculo(CPF, "ABC-1234", HOJE, HOJE.plusDays(3));
        assertEquals("ATIVA", locacao.status());
        assertEquals(new BigDecimal("360.00"), locacao.valorTotal());
        assertFalse(facade.consultarVeiculoPorPlaca("ABC1234").disponivel());
        assertThrows(RegraNegocioException.class,
                () -> facade.alugarVeiculo(CPF, "ABC1234", HOJE, HOJE.plusDays(1)));

        // Atualizar: troca de veículo libera o anterior
        LocacaoDTO trocada = facade.atualizarLocacao(locacao.id(), CPF, "BRA2E19", HOJE, HOJE.plusDays(2));
        assertEquals(new BigDecimal("300.00"), trocada.valorTotal());
        assertTrue(facade.consultarVeiculoPorPlaca("ABC1234").disponivel());

//        // Devolver: finaliza e recalcula pela data efetiva
//        LocacaoDTO devolvida = facade.devolverVeiculo(locacao.id(), HOJE.plusDays(4));
//        assertEquals("FINALIZADA", devolvida.status());
//        assertEquals(new BigDecimal("600.00"), facade.consultarLocacao(locacao.id()).valorTotal());
//        assertEquals(2, facade.consultarVeiculosDisponiveis().size());
//        assertTrue(facade.consultarLocacoesAtivas().isEmpty());
//        assertEquals(1, facade.consultarLocacoesDoCliente(CPF).size());
//        assertThrows(RegraNegocioException.class,
//                () -> facade.atualizarLocacao(locacao.id(), CPF, "BRA2E19", HOJE, HOJE.plusDays(5)));

        // Cliente com locação não pode ser removido
        Long anaId = facade.consultarClientePorCpf(CPF).id();
        assertThrows(RegraNegocioException.class, () -> facade.removerCliente(anaId));
        facade.removerLocacao(locacao.id());
        facade.removerCliente(anaId);
    }

    @Test
    void validaDatasDaLocacao() {
        facade.cadastrarCliente(new ClienteDTO(null, "Ana Souza", CPF, null, null));
        facade.cadastrarVeiculo(veiculo(null, "ABC1234", "120.00"));

        assertThrows(RegraNegocioException.class,
                () -> facade.alugarVeiculo(CPF, "ABC1234", HOJE, HOJE.minusDays(1)));
        LocacaoDTO mesmoDia = facade.alugarVeiculo(CPF, "ABC1234", HOJE, HOJE);
        assertEquals(new BigDecimal("120.00"), mesmoDia.valorTotal());
    }

    private static VeiculoDTO veiculo(Long id, String placa, String diaria) {
        return new VeiculoDTO(id, placa, "VW", "Gol", 2023, new BigDecimal(diaria), true);
    }
}
