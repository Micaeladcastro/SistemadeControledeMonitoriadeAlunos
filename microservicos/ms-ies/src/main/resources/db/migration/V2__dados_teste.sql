-- Dados de teste do cenario (os mesmos do monolito).
-- Num banco novo, UCSAL recebe id 1 e PUC-Rio id 2; o ms-centro-academico usa esses ids.
INSERT INTO ies (sigla, nome, email, telefone, reitor, status) VALUES
 ('UCSAL',   'Universidade Catolica do Salvador',                 'contato@ucsal.br',   '(71) 3203-8800', 'Reitor UCSAL',   'ATIVO');
INSERT INTO ies (sigla, nome, email, telefone, reitor, status) VALUES
 ('PUC-Rio', 'Pontificia Universidade Catolica do Rio de Janeiro','contato@puc-rio.br', '(21) 3527-1001', 'Reitor PUC-Rio', 'ATIVO');

INSERT INTO pro_reitoria (ies_id, nome, nomeado, data_nomeacao) VALUES
 ((SELECT id FROM ies WHERE sigla='UCSAL'), 'Pro-Reitoria de Graduacao', 'Pro-Reitor(a) de Graduacao UCSAL', '2024-01-15'),
 ((SELECT id FROM ies WHERE sigla='UCSAL'), 'Pro-Reitoria de Pesquisa e Pos-Graduacao', 'Pro-Reitor(a) de Pesquisa UCSAL', '2024-01-15');
