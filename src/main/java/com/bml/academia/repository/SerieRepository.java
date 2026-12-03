package com.bml.academia.repository;

import com.bml.academia.entity.Serie;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

public interface SerieRepository extends JpaRepository<Serie, Long> {

    /** Exercícios do treino na ordem de execução, com o Exercicio na mesma consulta (evita N+1). */
    @Query("select s from Serie s join fetch s.exercicio where s.treino.id = :treinoId order by s.ordem")
    List<Serie> listarPorTreino(@Param("treinoId") Long treinoId);

    @Query("select coalesce(max(s.ordem), 0) from Serie s where s.treino.id = :treinoId")
    int maiorOrdem(@Param("treinoId") Long treinoId);

    /** Quantidade de exercícios de cada treino do aluno: linhas [treinoId (Long), total (Long)]. */
    @Query("select s.treino.id, count(s) from Serie s where s.treino.aluno.id = :alunoId group by s.treino.id")
    List<Object[]> contarPorTreinoDoAluno(@Param("alunoId") Long alunoId);

    boolean existsByTreinoIdAndExercicioId(Long treinoId, Long exercicioId);

    boolean existsByTreinoIdAndExercicioIdAndIdNot(Long treinoId, Long exercicioId, Long id);

    boolean existsByExercicioId(Long exercicioId);

    /** Remove de uma vez todas as séries do treino (usado ao excluir o treino). */
    @Modifying
    @Query("delete from Serie s where s.treino.id = :treinoId")
    int excluirPorTreino(@Param("treinoId") Long treinoId);
}
