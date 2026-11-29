package br.com.marketplace.mapper;

import br.com.marketplace.dto.avaliacao.AvaliacaoResponse;
import br.com.marketplace.dto.avaliacao.CriarAvaliacaoRequest;
import br.com.marketplace.entity.Avaliacao;
import br.com.marketplace.entity.Concretizacao;
import br.com.marketplace.entity.Usuario;
import org.springframework.stereotype.Component;

@Component
public class AvaliacaoMapper {

    public Avaliacao toEntity(
            CriarAvaliacaoRequest request,
            Concretizacao concretizacao,
            String cpfProponente,
            String cpfAvaliador,
            String cpfAvaliado
    ) {
        return new Avaliacao(
                cpfAvaliador,
                cpfAvaliado,
                concretizacao,
                cpfProponente,
                request.nota(),
                request.comentario()
        );
    }

    /**
     * Os usuários são carregados pelo service (sem lazy loading no MongoDB).
     */
    public AvaliacaoResponse toResponse(
            Avaliacao avaliacao,
            Usuario avaliador,
            Usuario avaliado
    ) {
        return new AvaliacaoResponse(
                avaliacao.getIdConcretizacao(),
                avaliacao.getCpfAvaliador(),
                avaliador == null ? null : avaliador.getNome(),
                avaliacao.getCpfAvaliado(),
                avaliado == null ? null : avaliado.getNome(),
                avaliacao.getNota(),
                avaliacao.getComentario(),
                avaliacao.getData()
        );
    }
}
