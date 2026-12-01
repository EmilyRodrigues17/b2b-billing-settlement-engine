package com.eflabs.billing.domain;

import java.math.BigDecimal;
import java.math.RoundingMode;

public record CalculoEncargosResult(
        long diasAtraso,
        BigDecimal valorMulta,
        BigDecimal valorJuros,
        BigDecimal taxaAdministrativa,
        BigDecimal valorTotal
) {

    private static final BigDecimal ZERO_MONETARIO = BigDecimal.ZERO.setScale(2, RoundingMode.HALF_EVEN);

    public static CalculoEncargosResult semEncargos(BigDecimal valorOriginal) {
        return new CalculoEncargosResult(
                0L,
                ZERO_MONETARIO,
                ZERO_MONETARIO,
                ZERO_MONETARIO,
                valorOriginal.setScale(2, RoundingMode.HALF_EVEN)
        );
    }
}
