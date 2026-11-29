package br.com.marketplace.mapper;

import br.com.marketplace.dto.propostaTroca.PropostaTrocaResponse;
import br.com.marketplace.entity.ItemPropostaTroca;
import br.com.marketplace.entity.Oferta;
import br.com.marketplace.entity.PropostaTroca;
import br.com.marketplace.entity.Usuario;
import org.springframework.stereotype.Component;

@Component
public class PropostaTrocaMapper {

    public PropostaTrocaResponse toResponse(
            PropostaTroca proposta,
            Oferta oferta,
            Usuario solicitante,
            Usuario proponente
    ) {
        return new PropostaTrocaResponse(
                proposta.getIdProposta(), proposta.getIdOferta(), proposta.getStatus(),
                proposta.getDataCriacao(), proposta.getDataResposta(),
                proposta.getCpfSolicitante(),
                solicitante == null ? null : solicitante.getNome(),
                solicitante == null || solicitante.getEndereco() == null ? null
                        : solicitante.getEndereco().getCidade(),
                solicitante == null ? null : solicitante.getAvaliacaoMedia(),
                oferta == null ? null : oferta.getCpfProponente(),
                proponente == null ? null : proponente.getNome(),
                oferta == null ? null : oferta.getValorDeMercado(),
                proposta.calcularValorDeMercado(),
                proposta.getItens().stream().map(this::toItemResponse).toList()
        );
    }

    private PropostaTrocaResponse.ItemPropostaResponse toItemResponse(ItemPropostaTroca item) {
        return new PropostaTrocaResponse.ItemPropostaResponse(
                item.getIdItemProposta(), item.getIdPosse(),
                item.getFigurinha().getCodigo(), item.getNomeFigurinha(),
                item.getFigurinha().getTipo().name(), item.getQuantidade(),
                item.getCondicao().name(), item.getFoto(),
                item.getValorUnitario(),
                item.calcularValorTotal()
        );
    }
}
