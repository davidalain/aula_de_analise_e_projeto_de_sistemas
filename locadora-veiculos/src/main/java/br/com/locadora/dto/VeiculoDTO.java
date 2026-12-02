package br.com.locadora.dto;

import java.math.BigDecimal;

/** {@code disponivel} é calculado pela Facade e ignorado no cadastro/atualização. */
public record VeiculoDTO(Long id, String placa, String marca, String modelo, int ano,
                         BigDecimal valorDiaria, boolean disponivel) {
}
