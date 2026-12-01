package com.eflabs.billing.controller;

import com.eflabs.billing.domain.CalculoEncargosResult;
import com.eflabs.billing.dto.CalculoEncargosRequest;
import com.eflabs.billing.dto.CalculoEncargosResponse;
import com.eflabs.billing.service.CalculadoraEncargosService;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/faturas")
public class FaturaController {

    private final CalculadoraEncargosService calculadoraEncargosService;

    public FaturaController(CalculadoraEncargosService calculadoraEncargosService) {
        this.calculadoraEncargosService = calculadoraEncargosService;
    }

    @PostMapping("/calcular-encargos")
    public ResponseEntity<CalculoEncargosResponse> calcularEncargos(
            @Valid @RequestBody CalculoEncargosRequest request
    ) {
        CalculoEncargosResult resultado = calculadoraEncargosService.calcular(
                request.valorOriginal(),
                request.dataVencimento(),
                request.dataPagamento(),
                request.perfilRisco()
        );
        return ResponseEntity.ok(CalculoEncargosResponse.from(resultado));
    }
}
