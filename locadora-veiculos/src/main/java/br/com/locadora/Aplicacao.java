package br.com.locadora;

import br.com.locadora.dto.ClienteDTO;
import br.com.locadora.dto.LocacaoDTO;
import br.com.locadora.dto.VeiculoDTO;
import br.com.locadora.exception.RegraNegocioException;
import br.com.locadora.facade.LocadoraFacade;

import java.math.BigDecimal;
import java.time.LocalDate;

/** Demonstração dos casos de uso via Facade (o sistema ainda não tem UI). */
public class Aplicacao {

    public static void main(String[] args) {
        LocadoraFacade locadora = new LocadoraFacade();

        locadora.cadastrarCliente(new ClienteDTO(null, "Ana Souza", "529.982.247-25", "81 99999-0000", "ana@email.com"));
        locadora.cadastrarVeiculo(new VeiculoDTO(null, "ABC-1234", "Fiat", "Uno", 2020, new BigDecimal("120.00"), true));
        locadora.cadastrarVeiculo(new VeiculoDTO(null, "BRA2E19", "VW", "Gol", 2023, new BigDecimal("150.00"), true));

        LocalDate hoje = LocalDate.now();
        LocacaoDTO locacao = locadora.alugarVeiculo("52998224725", "ABC1234", hoje, hoje.plusDays(3));
        System.out.println("Locação criada: " + locacao);

        try {
            locadora.alugarVeiculo("52998224725", "ABC1234", hoje, hoje.plusDays(1));
        } catch (RegraNegocioException e) {
            System.out.println("Regra de negócio: " + e.getMessage());
        }

        locadora.consultarVeiculos().forEach(v -> System.out.println("Veículo: " + v));

        LocacaoDTO devolvida = locadora.devolverVeiculo(locacao.id(), hoje.plusDays(5));
        System.out.println("Devolvida com 5 diárias: " + devolvida.valorTotal() + " (" + devolvida.status() + ")");
    }
}
