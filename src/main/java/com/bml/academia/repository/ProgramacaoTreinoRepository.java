package com.bml.academia.repository;

import com.bml.academia.entity.ProgramacaoTreino;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

public interface ProgramacaoTreinoRepository extends JpaRepository<ProgramacaoTreino, Long> {

    /** Sequência de treinos do aluno, com o Treino na mesma consulta. */
    @Query("select p from ProgramacaoTreino p join fetch p.treino where p.aluno.id = :alunoId order by p.ordem")
    List<ProgramacaoTreino> listarPorAluno(@Param("alunoId") Long alunoId);

    boolean existsByAlunoId(Long alunoId);
}
