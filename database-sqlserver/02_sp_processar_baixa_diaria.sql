CREATE PROCEDURE dbo.sp_processar_baixa_diaria
    @DataCorte DATE = NULL
AS
BEGIN
    SET NOCOUNT ON;

    -- 1. Validação inicial
    IF @DataCorte IS NULL
        SET @DataCorte = CAST(GETDATE() AS DATE);

    BEGIN TRY
        -- 2. Abertura de Transação
        BEGIN TRANSACTION;

        -- 3. Captura exata dos pagamentos elegíveis
        CREATE TABLE #PagamentosElegiveis (
            pagamento_id INT PRIMARY KEY,
            conta_receber_id INT NOT NULL,
            valor_compensado DECIMAL(18,2) NOT NULL
        );

        INSERT INTO #PagamentosElegiveis (pagamento_id, conta_receber_id, valor_compensado)
        SELECT 
            pr.id,
            pr.conta_receber_id,
            pr.valor_compensado
        FROM dbo.pagamentos_recebidos pr
        INNER JOIN dbo.contas_receber cr ON cr.id = pr.conta_receber_id
        WHERE pr.processado = 0
          AND pr.data_compensado <= @DataCorte
          AND cr.status <> 'CANCELADO';

        -- Tabela Temporária (#LoteElegivel) agrupada por título
        CREATE TABLE #LoteElegivel (
            conta_receber_id INT PRIMARY KEY,
            valor_lote DECIMAL(18,2) NOT NULL
        );

        INSERT INTO #LoteElegivel (conta_receber_id, valor_lote)
        SELECT 
            conta_receber_id,
            SUM(valor_compensado)
        FROM #PagamentosElegiveis
        GROUP BY conta_receber_id;

        IF NOT EXISTS (SELECT 1 FROM #LoteElegivel)
        BEGIN
            COMMIT TRANSACTION;
            RETURN;
        END

        -- Tabela intermediária em memória para contornar a restrição de FK do OUTPUT INTO
        DECLARE @AuditoriaLote TABLE (
            conta_receber_id INT,
            status_anterior VARCHAR(20),
            status_novo VARCHAR(20),
            valor_movimentado DECIMAL(18,2)
        );

        -- 4. Atualização e captura atômica via OUTPUT
        UPDATE cr
        SET 
            cr.valor_pago_acumulado = ISNULL(cr.valor_pago_acumulado, 0) + lote.valor_lote,
            cr.status = CASE 
                            WHEN (ISNULL(cr.valor_pago_acumulado, 0) + lote.valor_lote) >= cr.valor_titulo THEN 'PAGO'
                            ELSE 'PAGO_PARCIAL'
                        END
        OUTPUT 
            deleted.id,
            deleted.status,
            inserted.status,
            lote.valor_lote
        INTO @AuditoriaLote (
            conta_receber_id,
            status_anterior,
            status_novo,
            valor_movimentado
        )
        FROM dbo.contas_receber cr
        INNER JOIN #LoteElegivel lote ON cr.id = lote.conta_receber_id;

        -- Gravação final na tabela de histórico (dentro da mesma transação)
        INSERT INTO dbo.historico_conciliacao (
            conta_receber_id,
            status_anterior,
            status_novo,
            valor_movimentado
        )
        SELECT 
            conta_receber_id,
            status_anterior,
            status_novo,
            valor_movimentado
        FROM @AuditoriaLote;

        -- 5. Baixa exata dos Pagamentos elegíveis
        UPDATE pr
        SET pr.processado = 1
        FROM dbo.pagamentos_recebidos pr
        INNER JOIN #PagamentosElegiveis pe ON pr.id = pe.pagamento_id;

        -- 6. Commit da transação
        COMMIT TRANSACTION;
    END TRY
    BEGIN CATCH
        IF @@TRANCOUNT > 0
            ROLLBACK TRANSACTION;

        THROW;
    END CATCH
END;