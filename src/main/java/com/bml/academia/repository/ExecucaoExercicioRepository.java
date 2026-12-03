package com.bml.academia.repository;

import com.bml.academia.entity.ExecucaoExercicio;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.Set;

public interface ExecucaoExercicioRepository extends JpaRepository<ExecucaoExercicio, Long> {

    /** Ids das séries já marcadas na sessão (para pintar os exercícios concluídos). */
    @Query("select x.serie.id from ExecucaoExercicio x where x.execucao.id = :execucaoId and x.serie is not null")
    Set<Long> listarSeriesMarcadas(@Param("execucaoId") Long execucaoId);

    Optional<ExecucaoExercicio> findByExecucaoIdAndSerieId(Long execucaoId, Long serieId);

    long countByExecucaoId(Long execucaoId);

    /** O exercício aparece no histórico de alguém (não pode ser excluído). */
    boolean existsByExercicioId(Long exercicioId);

    /** Registros de uma série (desvinculados quando ela é removida do treino). */
    List<ExecucaoExercicio> findBySerieId(Long serieId);

    /** Registros de todas as séries de um treino (desvinculados quando o treino é removido). */
    List<ExecucaoExercicio> findBySerieTreinoId(Long treinoId);

    /** Exercícios feitos numa sessão, com o Exercicio na mesma consulta, na ordem em que foram marcados. */
    @Query("select x from ExecucaoExercicio x join fetch x.exercicio where x.execucao.id = :execucaoId order by x.concluidoEm, x.id")
    List<ExecucaoExercicio> listarPorExecucao(@Param("execucaoId") Long execucaoId);

    /** Quantidade de exercícios feitos em cada sessão: linhas [execucaoId (Long), total (Long)]. */
    @Query("select x.execucao.id, count(x) from ExecucaoExercicio x where x.execucao.id in :ids group by x.execucao.id")
    List<Object[]> contarPorExecucao(@Param("ids") Collection<Long> ids);
}
