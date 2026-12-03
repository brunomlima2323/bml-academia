package com.bml.academia.repository;

import com.bml.academia.entity.Aluno;
import com.bml.academia.enums.Status;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface AlunoRepository extends JpaRepository<Aluno, Long> {

    /**
     * Listagem paginada com filtro opcional por nome/CPF e status.
     * O JOIN FETCH traz o usuário na mesma consulta (evita N+1 ao exibir o login na tabela).
     */
    @Query(value = """
            select a from Aluno a
              join fetch a.usuario
             where (:termo is null
                    or lower(a.nome) like lower(concat('%', :termo, '%'))
                    or a.cpf like concat('%', :termo, '%'))
               and (:status is null or a.status = :status)
            """,
            countQuery = """
            select count(a) from Aluno a
             where (:termo is null
                    or lower(a.nome) like lower(concat('%', :termo, '%'))
                    or a.cpf like concat('%', :termo, '%'))
               and (:status is null or a.status = :status)
            """)
    Page<Aluno> buscar(@Param("termo") String termo, @Param("status") Status status, Pageable pageable);

    // ------------------------------------------------------------------ dashboard

    long countByStatus(Status status);

    /**
     * Alunos ativos que ainda não têm nenhum treino na sequência (precisam de atenção do admin).
     * Os mais recentes primeiro; o Pageable limita quantos aparecem no painel.
     */
    @Query(value = """
            select a from Aluno a
              join fetch a.usuario
             where a.status = com.bml.academia.enums.Status.ATIVO
               and not exists (select 1 from ProgramacaoTreino p where p.aluno = a)
             order by a.dataMatricula desc, a.id desc
            """,
            countQuery = """
            select count(a) from Aluno a
             where a.status = com.bml.academia.enums.Status.ATIVO
               and not exists (select 1 from ProgramacaoTreino p where p.aluno = a)
            """)
    Page<Aluno> buscarAtivosSemTreino(Pageable pageable);

    /** Matrículas mais recentes (o Pageable define quantas). */
    @Query("select a from Aluno a join fetch a.usuario order by a.dataMatricula desc, a.id desc")
    List<Aluno> buscarMatriculasRecentes(Pageable pageable);

    // ------------------------------------------------------------------ consultas gerais

    @Query("select a from Aluno a join fetch a.usuario where a.id = :id")
    Optional<Aluno> findComUsuarioById(@Param("id") Long id);

    boolean existsByCpf(String cpf);

    boolean existsByCpfAndIdNot(String cpf, Long id);

    boolean existsByEmail(String email);

    boolean existsByEmailAndIdNot(String email, Long id);

    boolean existsByUsuarioUsername(String username);

    Optional<Aluno> findByUsuarioUsername(String username);
}
