IF DB_ID('faturas_b2b') IS NULL
    CREATE DATABASE faturas_b2b;

-- Modelagem relacional - criacao das tabelas do fluxo de tesouraria
USE faturas_b2b;


IF OBJECT_ID('dbo.contas_receber', 'U') IS NULL
CREATE TABLE dbo.contas_receber(
	id INT IDENTITY(1,1) CONSTRAINT PK_contas_receber PRIMARY KEY,
	documento_cliente VARCHAR(14) NOT NULL,
	valor_titulo DECIMAL(18,2) NOT NULL,
	valor_pago_acumulado DECIMAL(18,2) NOT NULL,
	data_vencimento DATE NOT NULL,
	status VARCHAR(20) NOT NULL DEFAULT 'ABERTO'
		CONSTRAINT CK_contas_receber_status CHECK (status IN ('ABERTO', 'PAGO_PARCIAL', 'PAGO', 'CANCELADO'))
);

IF OBJECT_ID('dbo.pagamentos_recebidos', 'U') IS NULL
CREATE TABLE dbo.pagamentos_recebidos(
	id INT IDENTITY(1,1) CONSTRAINT PK_pagamentos_recebidos PRIMARY KEY,
	conta_receber_id INT NOT NULL 
		CONSTRAINT FK_pagamentos_recebidos_contas_receber FOREIGN KEY REFERENCES dbo.contas_receber(id),
	valor_compensado DECIMAL(18,2) NOT NULL,
	data_compensado DATE NOT NULL,
	processado BIT NOT NULL DEFAULT 0
);

IF OBJECT_ID('dbo.historico_conciliacao', 'U') IS NULL
CREATE TABLE dbo.historico_conciliacao(
	id INT IDENTITY(1,1) CONSTRAINT PK_historico_conciliacao PRIMARY KEY,
	conta_receber_id INT NOT NULL
        CONSTRAINT FK_historico_conciliacao_contas_receber FOREIGN KEY REFERENCES dbo.contas_receber(id),
	status_anterior VARCHAR(20) NOT NULL,
	status_novo VARCHAR(20) NOT NULL,
	valor_movimentado DECIMAL(18,2) NOT NULL,
	data_processamento DATETIME2 NOT NULL DEFAULT SYSDATETIME()
);
