BEGIN;

CREATE TABLE animal (
    codigo BIGSERIAL PRIMARY KEY,
    nome VARCHAR(100) NOT NULL,
    nome_tutor VARCHAR(120) NOT NULL,
    cpf_tutor VARCHAR(14) NOT NULL,
    contato_tutor VARCHAR(30) NOT NULL,
    especie_porte VARCHAR(30) NOT NULL, -- FELINO, CANINO_PEQUENO, CANINO_GRANDE, SILVESTRE
    situacao VARCHAR(20) NOT NULL DEFAULT 'ATIVO'
);

CREATE TABLE baia (
    codigo BIGSERIAL PRIMARY KEY,
    identificacao VARCHAR(30) NOT NULL UNIQUE,
    tipo VARCHAR(30) NOT NULL, -- COMUM, ISOLAMENTO, UTI
    ocupada BOOLEAN NOT NULL DEFAULT FALSE,
    situacao VARCHAR(20) NOT NULL DEFAULT 'ATIVO'
);

CREATE TABLE internacao (
    codigo BIGSERIAL PRIMARY KEY,
    cod_animal BIGINT NOT NULL REFERENCES animal(codigo),
    cod_baia BIGINT NOT NULL REFERENCES baia(codigo),
    veterinario_responsavel VARCHAR(120) NOT NULL,
    data_entrada DATE NOT NULL,
    hora_entrada TIME NOT NULL,
    data_saida DATE,
    hora_saida TIME,
    status VARCHAR(20) NOT NULL DEFAULT 'ATIVA', -- ATIVA, ALTA_MEDICA, OBITO
    valor_total_faturado NUMERIC(10, 2) DEFAULT 0.00
);

CREATE TABLE procedimento_realizado (
    codigo BIGSERIAL PRIMARY KEY,
    cod_internacao BIGINT NOT NULL REFERENCES internacao(codigo),
    tipo VARCHAR(30) NOT NULL, -- MEDICACAO, EXAME_IMAGEM, CIRURGIA
    descricao VARCHAR(200) NOT NULL,
    data_hora TIMESTAMP NOT NULL,
    valor_base NUMERIC(10, 2) NOT NULL
);

-- Dados fictícios; execute em um banco vazio.
INSERT INTO animal (nome, nome_tutor, cpf_tutor, contato_tutor, especie_porte) VALUES
('Luna', 'Ana Souza', '111.111.111-11', '34990000001', 'FELINO'),
('Thor', 'Bruno Lima', '222.222.222-22', '34990000002', 'CANINO_GRANDE'),
('Mel', 'Carla Reis', '333.333.333-33', '34990000003', 'CANINO_PEQUENO'),
('Kiwi', 'Daniel Alves', '444.444.444-44', '34990000004', 'SILVESTRE');

INSERT INTO baia (identificacao, tipo, ocupada) VALUES
('COM-01', 'COMUM', TRUE), ('UTI-01', 'UTI', FALSE),
('ISO-01', 'ISOLAMENTO', FALSE), ('COM-02', 'COMUM', FALSE);

-- Uma internação ativa e uma encerrada com dois dias de UTI.
INSERT INTO internacao (cod_animal, cod_baia, veterinario_responsavel, data_entrada, hora_entrada,
                       data_saida, hora_saida, status, valor_total_faturado) VALUES
(1, 1, 'Dra. Helena', CURRENT_DATE - 1, '09:00', NULL, NULL, 'ATIVA', 0.00),
(2, 2, 'Dr. Marcos', CURRENT_DATE - 4, '10:00', CURRENT_DATE - 2, '11:00', 'ALTA_MEDICA', 1085.00);

INSERT INTO procedimento_realizado (cod_internacao, tipo, descricao, data_hora, valor_base) VALUES
(1, 'MEDICACAO', 'Administracao de analgesico', (CURRENT_DATE - 1) + TIME '10:00', 50.00),
(2, 'EXAME_IMAGEM', 'Radiografia toracica', (CURRENT_DATE - 3) + TIME '14:00', 100.00);

COMMIT;
