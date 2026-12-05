package com.bml.academia.entity;

import com.bml.academia.enums.Perfil;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

/**
 * Conta de acesso ao sistema.
 * A senha é sempre armazenada como hash BCrypt e nunca sai da camada de segurança/serviço.
 * O nome é usado pela equipe (admin/instrutor); o aluno tem os dados pessoais na entidade Aluno.
 */
@Entity
@Table(name = "usuario")
public class Usuario {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true, length = 50)
    private String username;

    /** Hash BCrypt da senha (60 caracteres; folga para outros algoritmos). */
    @Column(nullable = false, length = 100)
    private String senha;

    /** Nome de exibição dos membros da equipe. Opcional (alunos e o admin inicial não têm). */
    @Column(length = 120)
    private String nome;

    /**
     * Gravado como VARCHAR (e não como ENUM nativo do H2) para que novos perfis
     * não exijam alterar a coluna. Bancos antigos são convertidos pelo AjusteEsquemaBanco.
     */
    @Enumerated(EnumType.STRING)
    @JdbcTypeCode(SqlTypes.VARCHAR)
    @Column(nullable = false, length = 20)
    private Perfil perfil;

    @Column(nullable = false)
    private boolean ativo = true;

    /** Construtor exigido pelo JPA. */
    protected Usuario() {
    }

    public Usuario(String username, String senhaCriptografada, Perfil perfil) {
        this.username = username;
        this.senha = senhaCriptografada;
        this.perfil = perfil;
    }

    public Long getId() {
        return id;
    }

    public String getUsername() {
        return username;
    }

    public void setUsername(String username) {
        this.username = username;
    }

    public String getSenha() {
        return senha;
    }

    /** Recebe a senha já criptografada (o hash é responsabilidade do service). */
    public void alterarSenha(String senhaCriptografada) {
        this.senha = senhaCriptografada;
    }

    public Perfil getPerfil() {
        return perfil;
    }

    public void alterarPerfil(Perfil perfil) {
        this.perfil = perfil;
    }

    public String getNome() {
        return nome;
    }

    public void setNome(String nome) {
        this.nome = nome;
    }

    /** Nome para exibir: o nome cadastrado ou, na falta dele, o usuário de acesso. */
    public String getNomeExibicao() {
        return nome != null && !nome.isBlank() ? nome : username;
    }

    public boolean isAtivo() {
        return ativo;
    }

    public void ativar() {
        this.ativo = true;
    }

    public void desativar() {
        this.ativo = false;
    }
}
