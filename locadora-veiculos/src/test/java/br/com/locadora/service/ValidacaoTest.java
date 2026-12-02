package br.com.locadora.service;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ValidacaoTest {

    @Test
    void cpf() {
        assertTrue(ClienteService.isCpfValido("529.982.247-25"));
        assertTrue(ClienteService.isCpfValido("11144477735"));
        assertFalse(ClienteService.isCpfValido("529.982.247-26"));
        assertFalse(ClienteService.isCpfValido("111.111.111-11"));
        assertFalse(ClienteService.isCpfValido("123"));
        assertFalse(ClienteService.isCpfValido(null));
    }

    @Test
    void placa() {
        assertTrue(VeiculoService.isPlacaValida("ABC-1234"));
        assertTrue(VeiculoService.isPlacaValida("abc1234"));
        assertTrue(VeiculoService.isPlacaValida("BRA2E19"));
        assertFalse(VeiculoService.isPlacaValida("AB12345"));
        assertFalse(VeiculoService.isPlacaValida("BRA2E1"));
        assertFalse(VeiculoService.isPlacaValida(null));
    }
}
