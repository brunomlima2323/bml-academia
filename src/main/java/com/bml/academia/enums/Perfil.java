package com.bml.academia.enums;

import java.util.EnumSet;
import java.util.Set;

/**
 * Perfis de acesso ao sistema.
 * No Spring Security viram as authorities ROLE_ADMIN, ROLE_INSTRUTOR e ROLE_ALUNO.
 * <ul>
 *   <li>ADMIN: tudo na área da equipe (/admin/**), inclusive cadastrar outros administradores e instrutores.</li>
 *   <li>INSTRUTOR: área da equipe, exceto a tela "Equipe" (cadastra alunos e monta treinos).</li>
 *   <li>ALUNO: somente a própria área (/aluno/**).</li>
 * </ul>
 */
public enum Perfil {

    ADMIN("Administrador"),
    INSTRUTOR("Instrutor"),
    ALUNO("Aluno");

    /** Perfis da equipe da academia (quem usa a área /admin). */
    public static final Set<Perfil> EQUIPE = EnumSet.of(ADMIN, INSTRUTOR);

    private final String descricao;

    Perfil(String descricao) {
        this.descricao = descricao;
    }

    public String getDescricao() {
        return descricao;
    }

    public boolean isEquipe() {
        return EQUIPE.contains(this);
    }
}
