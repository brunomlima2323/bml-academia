package com.bml.academia.mapper;

import com.bml.academia.dto.AlunoForm;
import com.bml.academia.dto.AlunoResumoDTO;
import com.bml.academia.entity.Aluno;
import org.springframework.stereotype.Component;

/**
 * Converte a entidade Aluno nos DTOs usados pelas telas.
 * Deve ser chamado dentro de uma transação (acessa o Usuario, que é LAZY).
 */
@Component
public class AlunoMapper {

    public AlunoResumoDTO toResumo(Aluno aluno) {
        return new AlunoResumoDTO(
                aluno.getId(),
                aluno.getNome(),
                formatarCpf(aluno.getCpf()),
                aluno.getEmail(),
                aluno.getTelefone(),
                aluno.getDataMatricula(),
                aluno.getStatus(),
                aluno.getUsuario().getUsername()
        );
    }

    /** Preenche o formulário de edição. A senha nunca é enviada de volta para a tela. */
    public AlunoForm toForm(Aluno aluno) {
        AlunoForm form = new AlunoForm();
        form.setId(aluno.getId());
        form.setNome(aluno.getNome());
        form.setCpf(formatarCpf(aluno.getCpf()));
        form.setDataNascimento(aluno.getDataNascimento());
        form.setEmail(aluno.getEmail());
        form.setTelefone(aluno.getTelefone());
        form.setDataMatricula(aluno.getDataMatricula());
        form.setUsername(aluno.getUsuario().getUsername());
        return form;
    }

    /** 52998224725 -> 529.982.247-25 */
    private String formatarCpf(String cpf) {
        if (cpf == null || cpf.length() != 11) {
            return cpf;
        }
        return cpf.replaceFirst("(\\d{3})(\\d{3})(\\d{3})(\\d{2})", "$1.$2.$3-$4");
    }
}
