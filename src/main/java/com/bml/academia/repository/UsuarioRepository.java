package com.bml.academia.repository;

import com.bml.academia.entity.Usuario;
import com.bml.academia.enums.Perfil;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

public interface UsuarioRepository extends JpaRepository<Usuario, Long> {

    Optional<Usuario> findByUsername(String username);

    boolean existsByUsername(String username);

    boolean existsByUsernameAndIdNot(String username, Long id);

    /** Usuários dos perfis informados (a equipe), em ordem alfabética do nome de exibição. */
    @Query("""
            select u from Usuario u
             where u.perfil in :perfis
             order by lower(coalesce(u.nome, u.username))
            """)
    List<Usuario> listarPorPerfis(@Param("perfis") Collection<Perfil> perfis);

    /** Busca restrita a alguns perfis: um id de aluno não "vaza" para as telas da equipe. */
    Optional<Usuario> findByIdAndPerfilIn(Long id, Collection<Perfil> perfis);
}
