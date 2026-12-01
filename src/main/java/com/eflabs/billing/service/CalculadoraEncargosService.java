package com.eflabs.billing.service;

import com.eflabs.billing.domain.CalculoEncargosResult;
import com.eflabs.billing.domain.PerfilRisco;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.Objects;

@Service
public class CalculadoraEncargosService {

    public CalculoEncargosResult calcular(
            BigDecimal valorOriginal,
            LocalDate dataVencimento,
            LocalDate dataPagamento,
            PerfilRisco perfilRisco
    ) {
        validarParametros(valorOriginal, dataVencimento, dataPagamento, perfilRisco);

        long diasAtraso = Math.max(0L, ChronoUnit.DAYS.between(dataVencimento, dataPagamento));
        return perfilRisco.calcularEncargos(valorOriginal, diasAtraso);
    }

    private void validarParametros(
            BigDecimal valorOriginal,
            LocalDate dataVencimento,
            LocalDate dataPagamento,
            PerfilRisco perfilRisco
    ) {
        if (valorOriginal == null || valorOriginal.compareTo(BigDecimal.ZERO) <= 0) {
            throw new IllegalArgumentException("O valor original deve ser maior que zero");
        }
        Objects.requireNonNull(dataVencimento, "A data de vencimento é obrigatória");
        Objects.requireNonNull(dataPagamento, "A data de pagamento é obrigatória");
        Objects.requireNonNull(perfilRisco, "O perfil de risco é obrigatório");
    }
}
