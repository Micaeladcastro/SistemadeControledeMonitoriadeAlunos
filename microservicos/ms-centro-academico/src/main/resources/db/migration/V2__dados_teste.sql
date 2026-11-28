-- Dados de teste do cenario (os mesmos do monolito).
-- ies_id 1 = UCSAL e 2 = PUC-Rio (ids gerados no banco do ms-ies).
INSERT INTO centro_academico (sigla, nome, email, telefone, coordenador, ies_id, ies_sigla, status) VALUES
 ('CCET', 'Escola de Engenharias e Ciencias Tecnologicas', 'ccet@ucsal.br',  '(71) 3203-8801', 'Coordenador(a) CCET', 1, 'UCSAL',   'ATIVO'),
 ('CTC',  'Centro Tecnico Cientifico',                     'ctc@puc-rio.br', '(21) 3527-1100', 'Coordenador(a) CTC',  2, 'PUC-Rio', 'ATIVO');
