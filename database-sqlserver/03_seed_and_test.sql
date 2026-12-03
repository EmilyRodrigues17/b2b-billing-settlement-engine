USE faturas_b2b;

-- ============================================================================
-- 1. LIMPEZA DE DADOS DE TESTE (Garante idempotência ao rodar várias vezes)
-- ============================================================================
DELETE FROM dbo.historico_conciliacao;
DELETE FROM dbo.pagamentos_recebidos;
DELETE FROM dbo.contas_receber;

-- Reinicia os IDs (IDENTITY) para facilitar a leitura dos resultados (1, 2, 3, 4)
DBCC CHECKIDENT ('dbo.historico_conciliacao', RESEED, 0);
DBCC CHECKIDENT ('dbo.pagamentos_recebidos', RESEED, 0);
DBCC CHECKIDENT ('dbo.contas_receber', RESEED, 0);

-- ============================================================================
-- 2. MASSA DE TESTES (SEED)
-- Data de corte de referência para os testes: 2026-12-03
-- ============================================================================

-- Inserindo os 4 títulos em contas_receber (IDs gerados: 1, 2, 3 e 4)
INSERT INTO dbo.contas_receber (documento_cliente, valor_titulo, valor_pago_acumulado, status, data_vencimento)
VALUES 
    ('11122233344', 500.00,  0.00, 'ABERTO','2026-12-03'), -- ID 1 -> Caso 1: Pagamento único integral
    ('22233344455', 1000.00, 0.00, 'ABERTO','2026-12-03'), -- ID 2 -> Caso 2: Dois pagamentos no mesmo dia
    ('33344455566', 800.00,  0.00, 'ABERTO','2026-12-03'), -- ID 3 -> Caso 3: Pagamento parcial
    ('44455566677', 600.00,  0.00, 'ABERTO', DATEADD(DAY, 1, '2026-12-03')); -- ID 4 -> Caso 4: Pagamento futuro
    
-- Inserindo os pagamentos em pagamentos_recebidos
INSERT INTO dbo.pagamentos_recebidos (conta_receber_id, valor_compensado, data_compensado, processado)
VALUES
    -- Caso 1: Título 1 (R$ 500,00) -> Pagamento único de R$ 500,00 na data de corte
    (1, 500.00, '2026-12-03', 0),

    -- Caso 2: Título 2 (R$ 1.000,00) -> Duas transferências no mesmo dia (400 + 600)
    (2, 400.00,'2026-12-03', 0),
    (2, 600.00,'2026-12-03', 0),

    -- Caso 3: Título 3 (R$ 800,00) -> Pagamento parcial de R$ 300,00
    (3, 300.00, '2026-12-03', 0),

    -- Caso 4: Título 4 (R$ 600,00) -> Pagamento agendado/compensação futura (+1 dia)
    (4, 600.00, DATEADD(DAY, 1, '2026-12-03'), 0);

-- ============================================================================
-- 3. EXECUÇÃO DA PROCEDURE
-- ============================================================================
EXEC dbo.sp_processar_baixa_diaria @DataCorte = '2026-12-03';

-- ============================================================================
-- 4. VALIDAÇÃO DOS RESULTADOS
-- ============================================================================

-- A) Conferência dos Títulos (Contas a Receber)
SELECT 
    id AS titulo_id,
    valor_titulo,
    valor_pago_acumulado,
    status AS status_obtido,
    CASE id
        WHEN 1 THEN 'PAGO'
        WHEN 2 THEN 'PAGO'
        WHEN 3 THEN 'PAGO_PARCIAL'
        WHEN 4 THEN 'ABERTO'
    END AS status_esperado,
    CASE 
        WHEN (id = 1 AND status = 'PAGO' AND valor_pago_acumulado = 500.00)
          OR (id = 2 AND status = 'PAGO' AND valor_pago_acumulado = 1000.00)
          OR (id = 3 AND status = 'PAGO_PARCIAL' AND valor_pago_acumulado = 300.00)
          OR (id = 4 AND status = 'ABERTO' AND valor_pago_acumulado = 0.00)
        THEN 'OK'
        ELSE 'FALHOU'
    END AS resultado_teste
FROM dbo.contas_receber
ORDER BY id;

-- B) Conferência dos Pagamentos (Apenas o pagamento do Caso 4 deve continuar com processado = 0)
SELECT 
    id AS pagamento_id,
    conta_receber_id,
    valor_compensado,
    data_compensado,
    processado AS processado_obtido,
    CASE WHEN conta_receber_id = 4 THEN 0 ELSE 1 END AS processado_esperado
FROM dbo.pagamentos_recebidos
ORDER BY id;

-- C) Conferência da Auditoria (Deve conter exatamente 3 linhas: títulos 1, 2 e 3)
SELECT * 
FROM dbo.historico_conciliacao
ORDER BY id;