-- Dados de teste do cenario (os mesmos do monolito). Num banco novo os ids ficam:
-- 1 ES, 2 DIR, 3 ADS (CA 1 = CCET/UCSAL) e 4 CC, 5 ECA (CA 2 = CTC/PUC-Rio).
INSERT INTO curso (sigla, descricao, coordenador, centro_academico_id, centro_academico_sigla, ies_sigla, status) VALUES
 ('ES',  'Bacharelado em Engenharia de Software',                'Coordenador(a) ES',  1, 'CCET', 'UCSAL',   'ATIVO');
INSERT INTO curso (sigla, descricao, coordenador, centro_academico_id, centro_academico_sigla, ies_sigla, status) VALUES
 ('DIR', 'Direito',                                              'Coordenador(a) DIR', 1, 'CCET', 'UCSAL',   'ATIVO');
INSERT INTO curso (sigla, descricao, coordenador, centro_academico_id, centro_academico_sigla, ies_sigla, status) VALUES
 ('ADS', 'Tecnologico em Analise e Desenvolvimento de Sistemas', 'Coordenador(a) ADS', 1, 'CCET', 'UCSAL',   'ATIVO');
INSERT INTO curso (sigla, descricao, coordenador, centro_academico_id, centro_academico_sigla, ies_sigla, status) VALUES
 ('CC',  'Ciencia da Computacao',                                'Coordenador(a) CC',  2, 'CTC',  'PUC-Rio', 'ATIVO');
INSERT INTO curso (sigla, descricao, coordenador, centro_academico_id, centro_academico_sigla, ies_sigla, status) VALUES
 ('ECA', 'Engenharia de Controle e Automacao',                   'Coordenador(a) ECA', 2, 'CTC',  'PUC-Rio', 'ATIVO');

INSERT INTO curso_turno (curso_id, turno)
SELECT id, 'MATUTINO' FROM curso UNION ALL
SELECT id, 'NOTURNO'  FROM curso;
