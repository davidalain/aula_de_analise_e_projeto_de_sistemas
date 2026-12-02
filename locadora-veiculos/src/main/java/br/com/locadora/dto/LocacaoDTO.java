package br.com.locadora.dto;

import java.math.BigDecimal;
import java.time.LocalDate;

public record LocacaoDTO(Long id, String clienteNome, String clienteCpf, String veiculoPlaca,
                         LocalDate dataInicio, LocalDate dataPrevistaDevolucao, LocalDate dataDevolucao,
                         BigDecimal valorTotal, String status) {
}
