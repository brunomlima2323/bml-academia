package com.bml.academia.mapper;

import com.bml.academia.dto.AlunoDoTreinoDTO;
import com.bml.academia.dto.ProgramacaoDTO;
import com.bml.academia.dto.TreinoDTO;
import com.bml.academia.dto.TreinoForm;
import com.bml.academia.entity.Aluno;
import com.bml.academia.entity.ProgramacaoTreino;
import com.bml.academia.entity.Treino;
import org.springframework.stereotype.Component;

/**
 * Converte Treino e ProgramacaoTreino nos DTOs das telas.
 */
@Component
public class TreinoMapper {

    /** Acessa o dono e a origem: use dentro de transação ou com a consulta buscarCompleto. */
    public TreinoDTO toDTO(Treino treino) {
        Aluno aluno = treino.getAluno();
        Treino origem = treino.getOrigem();
        return new TreinoDTO(treino.getId(), treino.getIdentificador(), treino.getNome(),
                treino.getDescricao(), treino.getStatus(), treino.getDataCriacao(),
                aluno == null ? null : aluno.getId(),
                aluno == null ? null : aluno.getNome(),
                origem == null ? null : origem.getId(),
                origem == null ? null : origem.getNome());
    }

    public TreinoForm toForm(Treino treino) {
        TreinoForm form = new TreinoForm();
        form.setId(treino.getId());
        form.setNome(treino.getNome());
        form.setDescricao(treino.getDescricao());
        form.setIdentificador(treino.getIdentificador());
        form.setStatus(treino.getStatus());
        return form;
    }

    /** Requer o treino carregado (consulta com JOIN FETCH p.treino). */
    public ProgramacaoDTO toProgramacaoDTO(ProgramacaoTreino programacao) {
        Treino treino = programacao.getTreino();
        return new ProgramacaoDTO(programacao.getId(), programacao.getOrdem(), treino.getId(),
                treino.getIdentificador(), treino.getNome(), treino.getStatus());
    }

    /** Requer o aluno carregado (consulta listarCopias, com JOIN FETCH t.aluno). */
    public AlunoDoTreinoDTO toAlunoDoTreinoDTO(Treino copia) {
        Aluno aluno = copia.getAluno();
        return new AlunoDoTreinoDTO(aluno.getId(), aluno.getNome(), aluno.getStatus(), copia.getId());
    }
}
