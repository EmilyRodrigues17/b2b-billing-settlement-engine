# Sistema Financeiro de Faturas B2B (Billing)

## Visão Geral do Sistema

Este repositório reúne dois módulos complementares do mesmo fluxo financeiro de faturas B2B, cada um com uma responsabilidade distinta:

1. **Regra de Cobrança (Java / Spring Boot):** calcula quanto o cliente precisa pagar em caso de atraso de uma fatura (valor original + multa + juros + taxa administrativa, conforme a faixa de risco).
2. **Fechamento Contábil e Baixa em Lote (SQL Server):** pega esses títulos a receber (`contas_receber`), cruza com os pagamentos compensados (`pagamentos_recebidos`), atualiza o status para `PAGO` ou `PAGO_PARCIAL` de forma atômica e registra a trilha de auditoria (`historico_conciliacao`).

---

## 1. Motor de Cálculo de Encargos Financeiros (Java)

### Contexto do Problema

**O Desafio:** Em operações financeiras B2B, o cálculo de juros e multa por atraso varia conforme a faixa de risco creditício do cliente. Implementações baseadas em múltiplos blocos `if/else` dentro da camada de serviço geram alto acoplamento: toda vez que a área financeira cria uma nova política de cobrança, é preciso alterar código testado, aumentando o risco de regressão e erros de arredondamento monetário.

**A Solução:** Isolar as regras de cálculo utilizando Orientação a Objetos (padrão Strategy encapsulado em `Enum`), utilizar `BigDecimal` com arredondamento bancário (`RoundingMode.HALF_EVEN`) para evitar perda de centavos e cobrir 100% das regras de borda com testes unitários automatizados (JUnit 5).

### Estrutura de Pacotes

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

### Contrato da API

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

### Regras de Negócio

- Se `dataPagamento <= dataVencimento`: retorna `diasAtraso = 0`, `valorMulta = 0.00`, `valorJuros = 0.00`, `taxaAdministrativa = 0.00` e `valorTotal = valorOriginal`.
- **BAIXO**: multa fixa de 1% + juros simples de 0,033% ao dia.
- **MEDIO**: multa fixa de 2% + juros simples de 0,066% ao dia.
- **ALTO**: multa fixa de 5% + juros simples de 0,15% ao dia + taxa administrativa fixa de R$ 15,00.

### Como Executar os Testes

```bash
./mvnw test -Dtest=CalculadoraEncargosServiceTest
```

---

## 2. Fechamento Contábil e Baixa em Lote (SQL Server + Stored Procedure)

### Contexto do Problema

**O Desafio:** Sistemas corporativos financeiros frequentemente processam lotes noturnos de liquidação cruzando títulos a receber com pagamentos compensados. Se ocorrer uma falha no meio do processamento (ex: timeout, dado inválido ou falha de restrição) sem controle transacional rigoroso, o sistema pode marcar um título como `PAGO` sem registrar o histórico de conciliação — gerando furo contábil.

**A Solução:** Implementar uma Stored Procedure transacional no SQL Server (`dbo.sp_processar_baixa_diaria`) que processa apenas títulos elegíveis até a data de corte (`@DataCorte`), agrupa múltiplos pagamentos de um mesmo título no dia, diferencia baixas totais (`PAGO`) de parciais (`PAGO_PARCIAL`), grava trilha de auditoria via cláusula `OUTPUT` e garante atomicidade total com `BEGIN TRANSACTION`, `TRY/CATCH` e `ROLLBACK`.

### Estrutura dos Scripts

```text
database-sqlserver/
├── 01_schema.sql                      # Criação do banco faturas_b2b e tabelas (contas_receber, pagamentos_recebidos, historico_conciliacao)
├── 02_sp_processar_baixa_diaria.sql   # Stored Procedure transacional dbo.sp_processar_baixa_diaria
└── 03_seed_and_test.sql               # Massa de testes com 4 cenários reais + validação automática
```

### Cenários Validados (`03_seed_and_test.sql`)

- **Caso 1:** Título de R$ 500,00 com pagamento único de R$ 500,00 → status `PAGO`.
- **Caso 2:** Título de R$ 1.000,00 com dois pagamentos no mesmo dia (R$ 400,00 + R$ 600,00) → agrupamento soma R$ 1.000,00 e marca `PAGO`.
- **Caso 3:** Título de R$ 800,00 com pagamento de R$ 300,00 → status `PAGO_PARCIAL`.
- **Caso 4:** Pagamento com `data_compensado` futura (maior que `@DataCorte`) → permanece intacto (`processado = 0`, título `ABERTO`).

### Como Executar com Docker

1. Copie o arquivo de variáveis de ambiente e ajuste a senha se desejar:
   ```bash
   cp .env.example .env
   ```
2. Suba o SQL Server e execute a inicialização automática dos scripts (`01`, `02` e `03`):
   ```bash
   docker compose up -d
   ```
3. Confira o resultado da validação dos 4 cenários:
   ```bash
   docker logs billing-sqlserver-init
   ```
