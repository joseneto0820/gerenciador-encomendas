CREATE TABLE clientes (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    nome VARCHAR(255) NOT NULL,
    telefone VARCHAR(255) NOT NULL,
    email VARCHAR(255),
    data_cadastro DATETIME(6) NOT NULL
);

CREATE TABLE encomendas (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    data_criacao DATETIME(6) NOT NULL,
    prazo_entrega DATE NOT NULL,
    valor_total DECIMAL(19, 2) NOT NULL CHECK (valor_total >= 0),
    status ENUM('RECEBIDA', 'EM_ANALISE', 'AGUARDANDO_MATERIAL', 'EM_PRODUCAO', 'PRONTA',
                'SAIU_PARA_ENTREGA', 'ENTREGUE', 'CANCELADA') NOT NULL,
    observacoes VARCHAR(1000),
    cliente_id BIGINT NOT NULL,
    CONSTRAINT fk_encomenda_cliente FOREIGN KEY (cliente_id) REFERENCES clientes (id)
);

CREATE TABLE itens_encomenda (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    nome_produto VARCHAR(255) NOT NULL,
    descricao_personalizacao VARCHAR(255),
    quantidade INT NOT NULL CHECK (quantidade > 0),
    valor_unitario DECIMAL(19, 2) NOT NULL CHECK (valor_unitario > 0),
    encomenda_id BIGINT NOT NULL,
    CONSTRAINT fk_item_encomenda FOREIGN KEY (encomenda_id) REFERENCES encomendas (id)
);

CREATE TABLE alteracoes_encomenda (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    descricao VARCHAR(1000) NOT NULL,
    data_alteracao DATETIME(6) NOT NULL,
    responsavel VARCHAR(255) NOT NULL,
    encomenda_id BIGINT NOT NULL,
    CONSTRAINT fk_alteracao_encomenda FOREIGN KEY (encomenda_id) REFERENCES encomendas (id)
);

CREATE TABLE pagamentos (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    valor DECIMAL(19, 2) NOT NULL CHECK (valor > 0),
    data_pagamento DATETIME(6) NOT NULL,
    forma_pagamento ENUM('PIX', 'DINHEIRO', 'CARTAO', 'TRANSFERENCIA') NOT NULL,
    observacao VARCHAR(255),
    encomenda_id BIGINT NOT NULL,
    CONSTRAINT fk_pagamento_encomenda FOREIGN KEY (encomenda_id) REFERENCES encomendas (id)
);
