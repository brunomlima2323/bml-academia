package com.bml.academia.repository;

import com.bml.academia.entity.ExecucaoTreino;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDateTime;

import java.util.List;
import java.util.Optional;

public interface ExecucaoTreinoRepository extends JpaRepository<ExecucaoTreino, Long> {

    /** Sessão em andamento do aluno (iniciada e não finalizada), se houver. */
    Optional<ExecucaoTreino> findFirstByAlunoIdAndConcluidaEmIsNullOrderByIniciadaEmDesc(Long alunoId);

    /** Última sessão finalizada do aluno: define o próximo treino do rodízio. */
    Optional<ExecucaoTreino> findFirstByAlunoIdAndConcluidaEmIsNotNullOrderByConcluidaEmDesc(Long alunoId);

    /** Sessões de um treino (usado para desvinculá-las quando o treino é removido). */
    List<ExecucaoTreino> findByTreinoId(Long treinoId);

    // ---- histórico e progresso (Etapa 8)

    /** Treinos finalizados do aluno (a ordenação vem do Pageable). */
    Page<ExecucaoTreino> findByAlunoIdAndConcluidaEmIsNotNull(Long alunoId, Pageable pageable);

    Optional<ExecucaoTreino> findByIdAndAlunoId(Long id, Long alunoId);

    long countByAlunoIdAndConcluidaEmIsNotNull(Long alunoId);

    /** Datas de conclusão do aluno a partir de um momento (para o gráfico semanal e a sequência de semanas). */
    @Query("select e.concluidaEm from ExecucaoTreino e where e.aluno.id = :alunoId and e.concluidaEm >= :desde")
    List<LocalDateTime> listarConclusoesDesde(@Param("alunoId") Long alunoId, @Param("desde") LocalDateTime desde);

    /** Treinos finalizados (por todos os alunos) num intervalo [inicio, fim). Usado no painel do admin. */
    long countByConcluidaEmGreaterThanEqualAndConcluidaEmLessThan(LocalDateTime inicio, LocalDateTime fim);
}
