package com.eflabs.billing.service;

import com.eflabs.billing.domain.CalculoEncargosResult;
import com.eflabs.billing.domain.PerfilRisco;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDate;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class CalculadoraEncargosServiceTest {

    private CalculadoraEncargosService service;

    @BeforeEach
    void setUp() {
        service = new CalculadoraEncargosService();
    }

    @Test
    void deveRetornarZeroEncargosQuandoPagamentoEstiverEmDia() {
        CalculoEncargosResult resultado = service.calcular(
                new BigDecimal("1000.00"),
                LocalDate.of(2026, 11, 10),
                LocalDate.of(2026, 11, 10),
                PerfilRisco.ALTO
        );

        assertEquals(0L, resultado.diasAtraso());
        assertEquals(new BigDecimal("0.00"), resultado.valorMulta());
        assertEquals(new BigDecimal("0.00"), resultado.valorJuros());
        assertEquals(new BigDecimal("0.00"), resultado.taxaAdministrativa());
        assertEquals(new BigDecimal("1000.00"), resultado.valorTotal());
    }

    @Test
    void deveRetornarZeroEncargosQuandoPagamentoForAntecipado() {
        CalculoEncargosResult resultado = service.calcular(
                new BigDecimal("1000.00"),
                LocalDate.of(2026, 11, 10),
                LocalDate.of(2026, 11, 5),
                PerfilRisco.MEDIO
        );

        assertEquals(0L, resultado.diasAtraso());
        assertEquals(new BigDecimal("0.00"), resultado.valorMulta());
        assertEquals(new BigDecimal("0.00"), resultado.valorJuros());
        assertEquals(new BigDecimal("0.00"), resultado.taxaAdministrativa());
        assertEquals(new BigDecimal("1000.00"), resultado.valorTotal());
    }

    @Test
    void deveCalcularMultaEJurosCorretamenteParaPerfilBaixoRisco() {
        CalculoEncargosResult resultado = service.calcular(
                new BigDecimal("1000.00"),
                LocalDate.of(2026, 11, 10),
                LocalDate.of(2026, 11, 20),
                PerfilRisco.BAIXO
        );

        assertEquals(10L, resultado.diasAtraso());
        assertEquals(new BigDecimal("10.00"), resultado.valorMulta());
        assertEquals(new BigDecimal("3.30"), resultado.valorJuros());
        assertEquals(new BigDecimal("0.00"), resultado.taxaAdministrativa());
        assertEquals(new BigDecimal("1013.30"), resultado.valorTotal());
    }

    @Test
    void deveCalcularMultaEJurosCorretamenteParaPerfilMedioRisco() {
        CalculoEncargosResult resultado = service.calcular(
                new BigDecimal("1000.00"),
                LocalDate.of(2026, 11, 10),
                LocalDate.of(2026, 11, 20),
                PerfilRisco.MEDIO
        );

        assertEquals(10L, resultado.diasAtraso());
        assertEquals(new BigDecimal("20.00"), resultado.valorMulta());
        assertEquals(new BigDecimal("6.60"), resultado.valorJuros());
        assertEquals(new BigDecimal("0.00"), resultado.taxaAdministrativa());
        assertEquals(new BigDecimal("1026.60"), resultado.valorTotal());
    }

    @Test
    void deveCalcularMultaJurosETaxaAdminParaPerfilAltoRisco() {
        CalculoEncargosResult resultado = service.calcular(
                new BigDecimal("1000.00"),
                LocalDate.of(2026, 11, 10),
                LocalDate.of(2026, 11, 20),
                PerfilRisco.ALTO
        );

        assertEquals(10L, resultado.diasAtraso());
        assertEquals(new BigDecimal("50.00"), resultado.valorMulta());
        assertEquals(new BigDecimal("15.00"), resultado.valorJuros());
        assertEquals(new BigDecimal("15.00"), resultado.taxaAdministrativa());
        assertEquals(new BigDecimal("1080.00"), resultado.valorTotal());
    }

    @Test
    void deveLancarExcecaoQuandoValorOriginalForZeroOuNegativo() {
        LocalDate vencimento = LocalDate.of(2026, 11, 10);
        LocalDate pagamento = LocalDate.of(2026, 11, 20);

        assertThrows(IllegalArgumentException.class, () ->
                service.calcular(BigDecimal.ZERO, vencimento, pagamento, PerfilRisco.BAIXO)
        );

        assertThrows(IllegalArgumentException.class, () ->
                service.calcular(new BigDecimal("-100.00"), vencimento, pagamento, PerfilRisco.ALTO)
        );
    }
}
