package com.eflabs.billing.dto;

import com.eflabs.billing.domain.PerfilRisco;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

import java.math.BigDecimal;
import java.time.LocalDate;

public record CalculoEncargosRequest(
        @NotNull(message = "O valor original é obrigatório")
        @Positive(message = "O valor original deve ser maior que zero")
        BigDecimal valorOriginal,

        @NotNull(message = "A data de vencimento é obrigatória")
        LocalDate dataVencimento,

        @NotNull(message = "A data de pagamento é obrigatória")
        LocalDate dataPagamento,

        @NotNull(message = "O perfil de risco é obrigatório")
        PerfilRisco perfilRisco
) {
}
