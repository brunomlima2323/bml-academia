package com.bml.academia.entity;

import com.bml.academia.enums.Status;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.OneToOne;
import jakarta.persistence.Table;

import java.time.LocalDate;

/**
 * Aluno da academia.
 * Relacionamento 1:1 unidirecional com Usuario (o Usuario não conhece o Aluno).
 * O status do aluno e o "ativo" do usuário andam juntos: aluno inativo não faz login.
 */
@Entity
@Table(name = "aluno")
public class Aluno {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 120)
    private String nome;

    /**
     * Opcional. Quando informado: somente dígitos (11) e único.
     * (A restrição UNIQUE aceita vários alunos sem CPF, pois NULL não conflita com NULL.)
     * A formatação é responsabilidade do mapper.
     */
    @Column(unique = true, length = 11)
    private String cpf;

    @Column(name = "data_nascimento", nullable = false)
    private LocalDate dataNascimento;

    @Column(nullable = false, unique = true, length = 120)
    private String email;

    @Column(nullable = false, length = 20)
    private String telefone;

    @Column(name = "data_matricula", nullable = false)
    private LocalDate dataMatricula;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 10)
    private Status status = Status.ATIVO;

    @OneToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "usuario_id", nullable = false, unique = true)
    private Usuario usuario;

    /** Construtor exigido pelo JPA. */
    protected Aluno() {
    }

    public Aluno(String nome, String cpf, LocalDate dataNascimento, String email,
                 String telefone, LocalDate dataMatricula, Usuario usuario) {
        atualizarDados(nome, cpf, dataNascimento, email, telefone, dataMatricula);
        this.usuario = usuario;
    }

    public void atualizarDados(String nome, String cpf, LocalDate dataNascimento, String email,
                               String telefone, LocalDate dataMatricula) {
        this.nome = nome;
        this.cpf = cpf;
        this.dataNascimento = dataNascimento;
        this.email = email;
        this.telefone = telefone;
        this.dataMatricula = dataMatricula;
    }

    public void ativar() {
        this.status = Status.ATIVO;
        usuario.ativar();
    }

    public void desativar() {
        this.status = Status.INATIVO;
        usuario.desativar();
    }

    public boolean isAtivo() {
        return status == Status.ATIVO;
    }

    public Long getId() {
        return id;
    }

    public String getNome() {
        return nome;
    }

    public String getCpf() {
        return cpf;
    }

    public LocalDate getDataNascimento() {
        return dataNascimento;
    }

    public String getEmail() {
        return email;
    }

    public String getTelefone() {
        return telefone;
    }

    public LocalDate getDataMatricula() {
        return dataMatricula;
    }

    public Status getStatus() {
        return status;
    }

    public Usuario getUsuario() {
        return usuario;
    }
}
