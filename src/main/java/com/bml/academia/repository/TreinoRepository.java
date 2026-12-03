package com.bml.academia.repository;

import com.bml.academia.dto.ModeloUsoDTO;
import com.bml.academia.dto.TreinoResumoDTO;
import com.bml.academia.entity.Treino;
import com.bml.academia.enums.Status;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface TreinoRepository extends JpaRepository<Treino, Long> {

    /**
     * Listagem paginada dos MODELOS, já com a quantidade de exercícios e de alunos
     * que receberam uma cópia. As contagens são subconsultas na MESMA query (sem N+1).
     * O termo procura no nome ou, exatamente, no identificador (ex.: "B").
     */
    @Query(value = """
            select new com.bml.academia.dto.TreinoResumoDTO(
                   t.id, t.identificador, t.nome, t.descricao, t.status, t.dataCriacao,
                   (select count(s) from Serie s where s.treino = t),
                   (select count(c) from Treino c where c.origem = t))
              from Treino t
             where t.aluno is null
               and (:termo is null
                    or lower(t.nome) like lower(concat('%', :termo, '%'))
                    or lower(t.identificador) = lower(:termo))
               and (:status is null or t.status = :status)
            """,
            countQuery = """
            select count(t) from Treino t
             where t.aluno is null
               and (:termo is null
                    or lower(t.nome) like lower(concat('%', :termo, '%'))
                    or lower(t.identificador) = lower(:termo))
               and (:status is null or t.status = :status)
            """)
    Page<TreinoResumoDTO> buscarModelos(@Param("termo") String termo,
                                        @Param("status") Status status,
                                        Pageable pageable);

    /** Treino com o dono e o modelo de origem na mesma consulta (para o detalhe). */
    @Query("select t from Treino t left join fetch t.aluno left join fetch t.origem where t.id = :id")
    Optional<Treino> buscarCompleto(@Param("id") Long id);

    List<Treino> findByAlunoIsNullAndStatusOrderByIdentificadorAscNomeAsc(Status status);

    /** Cópias de um modelo, com o aluno dono na mesma consulta. */
    @Query("select t from Treino t join fetch t.aluno a where t.origem.id = :modeloId order by a.nome")
    List<Treino> listarCopias(@Param("modeloId") Long modeloId);

    // Nome único entre os modelos...
    boolean existsByAlunoIsNullAndNomeIgnoreCase(String nome);

    boolean existsByAlunoIsNullAndNomeIgnoreCaseAndIdNot(String nome, Long id);

    // ...e entre os treinos de um mesmo aluno
    boolean existsByAlunoIdAndNomeIgnoreCase(Long alunoId, String nome);

    boolean existsByAlunoIdAndNomeIgnoreCaseAndIdNot(Long alunoId, String nome, Long id);

    // ------------------------------------------------------------------ dashboard

    long countByAlunoIsNullAndStatus(Status status);

    /** Modelos com mais alunos (cópias), do mais usado para o menos usado; o Pageable limita a lista. */
    @Query("""
            select new com.bml.academia.dto.ModeloUsoDTO(t.id, t.identificador, t.nome, count(c))
              from Treino c
              join c.origem t
             group by t.id, t.identificador, t.nome
             order by count(c) desc, t.identificador, t.nome
            """)
    List<ModeloUsoDTO> buscarModelosMaisUsados(Pageable pageable);

    /** Cópias de um modelo (sem carregar o aluno), usado ao excluir o modelo. */
    List<Treino> findByOrigemId(Long modeloId);
}
