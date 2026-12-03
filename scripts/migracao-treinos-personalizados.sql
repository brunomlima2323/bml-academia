-- =====================================================================================
-- Migração: treinos personalizados por aluno (modelos + cópias)
--
-- Para bancos criados ANTES desta mudança. Bancos novos não precisam deste script.
--
-- Como usar:
--   1. Suba a nova versão da aplicação uma vez (o Hibernate cria as colunas aluno_id e origem_id).
--   2. Rode este script no console H2 (/h2-console, perfil dev) ou com o org.h2.tools.Shell.
--   O script pode ser executado mais de uma vez sem duplicar dados.
-- =====================================================================================

-- 1) O nome do treino deixa de ser único na tabela toda: agora é único entre os modelos
--    e entre os treinos de cada aluno (regra conferida pela aplicação).
--    O nome da restrição é gerado pelo Hibernate a partir de tabela + coluna, por isso é fixo.
ALTER TABLE treino DROP CONSTRAINT IF EXISTS UKNQ5BUKBQY743S9EF9M5B6H8F5;

-- 2) Para cada aluno que tinha um modelo na programação, cria a cópia do aluno.
INSERT INTO treino (nome, descricao, identificador, data_criacao, status, aluno_id, origem_id)
SELECT t.nome, t.descricao, t.identificador, CURRENT_DATE, t.status, p.aluno_id, t.id
  FROM programacao_treino p
  JOIN treino t ON t.id = p.treino_id
 WHERE t.aluno_id IS NULL
   AND NOT EXISTS (SELECT 1 FROM treino c WHERE c.origem_id = t.id AND c.aluno_id = p.aluno_id);

-- 3) Copia os exercícios (séries) do modelo para cada cópia ainda sem exercícios.
INSERT INTO serie (treino_id, exercicio_id, series, repeticoes, peso_sugerido, descanso_segundos, ordem, observacoes)
SELECT c.id, s.exercicio_id, s.series, s.repeticoes, s.peso_sugerido, s.descanso_segundos, s.ordem, s.observacoes
  FROM serie s
  JOIN treino c ON c.origem_id = s.treino_id
 WHERE NOT EXISTS (SELECT 1 FROM serie x WHERE x.treino_id = c.id);

-- 4) A programação do aluno passa a apontar para a cópia dele, e não mais para o modelo.
UPDATE programacao_treino p
   SET treino_id = (SELECT c.id FROM treino c WHERE c.origem_id = p.treino_id AND c.aluno_id = p.aluno_id)
 WHERE p.treino_id IN (SELECT id FROM treino WHERE aluno_id IS NULL);
