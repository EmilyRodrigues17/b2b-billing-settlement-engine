package com.eflabs.billing.domain;

import java.math.BigDecimal;
import java.math.RoundingMode;

public enum PerfilRisco {

    BAIXO(new BigDecimal("0.01"), new BigDecimal("0.00033"), BigDecimal.ZERO),
    MEDIO(new BigDecimal("0.02"), new BigDecimal("0.00066"), BigDecimal.ZERO),
    ALTO(new BigDecimal("0.05"), new BigDecimal("0.0015"), new BigDecimal("15.00"));

    private final BigDecimal taxaMulta;
    private final BigDecimal taxaJurosDiaria;
    private final BigDecimal taxaAdministrativa;

    PerfilRisco(BigDecimal taxaMulta, BigDecimal taxaJurosDiaria, BigDecimal taxaAdministrativa) {
        this.taxaMulta = taxaMulta;
        this.taxaJurosDiaria = taxaJurosDiaria;
        this.taxaAdministrativa = taxaAdministrativa;
    }

    public CalculoEncargosResult calcularEncargos(BigDecimal valorOriginal, long diasAtraso) {
        if (diasAtraso <= 0) {
            return CalculoEncargosResult.semEncargos(valorOriginal);
        }

        BigDecimal valorMulta = valorOriginal
                .multiply(taxaMulta)
                .setScale(2, RoundingMode.HALF_EVEN);

        BigDecimal valorJuros = valorOriginal
                .multiply(taxaJurosDiaria)
                .multiply(BigDecimal.valueOf(diasAtraso))
                .setScale(2, RoundingMode.HALF_EVEN);

        BigDecimal taxaAdmin = taxaAdministrativa.setScale(2, RoundingMode.HALF_EVEN);

        BigDecimal valorTotal = valorOriginal
                .add(valorMulta)
                .add(valorJuros)
                .add(taxaAdmin)
                .setScale(2, RoundingMode.HALF_EVEN);

        return new CalculoEncargosResult(diasAtraso, valorMulta, valorJuros, taxaAdmin, valorTotal);
    }
}
