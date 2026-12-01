package com.eflabs.billing.dto;

import com.eflabs.billing.domain.CalculoEncargosResult;

import java.math.BigDecimal;

public record CalculoEncargosResponse(
        long diasAtraso,
        BigDecimal valorMulta,
        BigDecimal valorJuros,
        BigDecimal taxaAdministrativa,
        BigDecimal valorTotal
) {

    public static CalculoEncargosResponse from(CalculoEncargosResult result) {
        return new CalculoEncargosResponse(
                result.diasAtraso(),
                result.valorMulta(),
                result.valorJuros(),
                result.taxaAdministrativa(),
                result.valorTotal()
        );
    }
}
