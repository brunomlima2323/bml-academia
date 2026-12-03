package com.bml.academia.repository;

import com.bml.academia.entity.Exercicio;
import com.bml.academia.enums.GrupoMuscular;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Optional;

public interface ExercicioRepository extends JpaRepository<Exercicio, Long> {

    /** Busca paginada com filtros opcionais: parte do nome e grupo muscular. */
    @Query("""
            select e from Exercicio e
             where (:termo is null or lower(e.nome) like lower(concat('%', :termo, '%')))
               and (:grupo is null or e.grupoMuscular = :grupo)
            """)
    Page<Exercicio> buscar(@Param("termo") String termo,
                           @Param("grupo") GrupoMuscular grupo,
                           Pageable pageable);

    /** Exercícios ainda sem GIF/imagem própria (exibem a imagem padrão). */
    @Query("select count(e) from Exercicio e where e.imagemUrl is null or trim(e.imagemUrl) = ''")
    long contarSemImagem();

    boolean existsByNomeIgnoreCase(String nome);

    boolean existsByNomeIgnoreCaseAndIdNot(String nome, Long id);

    Optional<Exercicio> findByNomeIgnoreCase(String nome);
}
