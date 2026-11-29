package br.com.marketplace.mapper;

import br.com.marketplace.dto.concretizacao.ConcretizacaoResponse;
import br.com.marketplace.entity.Concretizacao;
import br.com.marketplace.entity.Oferta;
import br.com.marketplace.entity.Usuario;
import org.springframework.stereotype.Component;

@Component
public class ConcretizacaoMapper {

    /**
     * A oferta e os usuários são carregados pelo service.
     */
    public ConcretizacaoResponse toResponse(
            Concretizacao concretizacao,
            Oferta oferta,
            Usuario aceitante,
            Usuario proponente
    ) {
        return new ConcretizacaoResponse(
                concretizacao.getIdConcretizacao(),
                concretizacao.getIdOferta(),
                concretizacao.getStatusPagamento(),
                concretizacao.getDataAceite(),
                concretizacao.getCpfAceitante(),
                aceitante == null ? null : aceitante.getNome(),
                oferta == null ? null : oferta.getCpfProponente(),
                proponente == null ? null : proponente.getNome(),
                oferta == null ? null : oferta.getTipo(),
                oferta == null ? null : oferta.getValorDeMercado()
        );
    }
}
