# Motor de Cálculo de Encargos Financeiros

## Contexto do Problema

**O Desafio:** Em operações financeiras B2B, o cálculo de juros e multa por atraso varia conforme a faixa de risco creditício do cliente. Implementações baseadas em múltiplos blocos `if/else` dentro da camada de serviço geram alto acoplamento: toda vez que a área financeira cria uma nova política de cobrança, é preciso alterar código testado, aumentando o risco de regressão e erros de arredondamento monetário.

**A Solução:** Isolar as regras de cálculo utilizando Orientação a Objetos (padrão Strategy encapsulado em `Enum`), utilizar `BigDecimal` com arredondamento bancário (`RoundingMode.HALF_EVEN`) para evitar perda de centavos e cobrir 100% das regras de borda com testes unitários automatizados (JUnit 5).

## Estrutura de Pacotes

```text
src/main/java/com/eflabs/billing/
├── controller/
│   └── FaturaController.java
├── domain/
│   ├── PerfilRisco.java
│   └── CalculoEncargosResult.java
├── dto/
│   ├── CalculoEncargosRequest.java
│   └── CalculoEncargosResponse.java
└── service/
    └── CalculadoraEncargosService.java
```

## Contrato da API

**Endpoint:** `POST /api/v1/faturas/calcular-encargos`

**Request:**
```json
{
  "valorOriginal": 1000.00,
  "dataVencimento": "2026-11-10",
  "dataPagamento": "2026-11-20",
  "perfilRisco": "ALTO"
}
```

**Response:**
```json
{
  "diasAtraso": 10,
  "valorMulta": 50.00,
  "valorJuros": 15.00,
  "taxaAdministrativa": 15.00,
  "valorTotal": 1080.00
}
```

## Regras de Negócio

- Se `dataPagamento <= dataVencimento`: retorna `diasAtraso = 0`, `valorMulta = 0.00`, `valorJuros = 0.00`, `taxaAdministrativa = 0.00` e `valorTotal = valorOriginal`.
- **BAIXO**: multa fixa de 1% + juros simples de 0,033% ao dia.
- **MEDIO**: multa fixa de 2% + juros simples de 0,066% ao dia.
- **ALTO**: multa fixa de 5% + juros simples de 0,15% ao dia + taxa administrativa fixa de R$ 15,00.

## Como Executar os Testes

```bash
./mvnw test -Dtest=CalculadoraEncargosServiceTest
```
