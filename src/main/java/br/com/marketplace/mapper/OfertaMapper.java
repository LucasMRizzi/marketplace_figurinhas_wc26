package br.com.marketplace.mapper;

import br.com.marketplace.dto.oferta.OfertaResponse;
import br.com.marketplace.dto.troca.TrocaResponse;
import br.com.marketplace.dto.venda.VendaResponse;
import br.com.marketplace.entity.Oferta;
import br.com.marketplace.entity.Usuario;
import org.springframework.stereotype.Component;

/**
 * Converte o documento "ofertas" nos DTOs de Oferta, Venda e Troca.
 * Os itens já trazem o snapshot da figurinha; apenas o proponente
 * precisa ser carregado pelo service.
 */
@Component
public class OfertaMapper {

    public OfertaResponse toResponse(Oferta oferta, Usuario proponente) {
        return new OfertaResponse(
                oferta.getIdOferta(),
                oferta.getStatus(),
                oferta.getTipo(),
                oferta.getDataCriacao(),
                oferta.getPrazoLimite(),
                oferta.getDescricao(),
                oferta.getValorDeMercado(),
                oferta.getCpfProponente(),
                proponente == null ? null : proponente.getNome(),
                proponente == null || proponente.getEndereco() == null ? null
                        : proponente.getEndereco().getCidade(),
                proponente == null ? null : proponente.getAvaliacaoMedia(),
                oferta.getValorDaProposta(),
                oferta.getItensOfertados().stream().map(item -> new OfertaResponse.ItemCardResponse(
                        item.getIdItem(), item.getFigurinha().getCodigo(),
                        item.getNomeFigurinha(), item.getFigurinha().getTipo().name(),
                        item.getQuantidadeOfertada(), item.getCondicao().name(), item.getFoto(),
                        item.getValorUnitario(),
                        item.calcularValorDeMercado())).toList(),
                oferta.getItensSolicitados().stream()
                        .map(item -> new OfertaResponse.ItemSolicitadoResponse(
                                item.getFigurinha().getCodigo(), item.getNomeFigurinha(),
                                item.getFigurinha().getTipo().name(), item.getQuantidade()))
                        .toList()
        );
    }

    public VendaResponse toVendaResponse(Oferta oferta) {
        return new VendaResponse(
                oferta.getIdOferta(),
                oferta.getStatus(),
                oferta.getDataCriacao(),
                oferta.getPrazoLimite(),
                oferta.getDescricao(),
                oferta.getValorDeMercado(),
                oferta.getCpfProponente(),
                oferta.getValorDaProposta()
        );
    }

    public TrocaResponse toTrocaResponse(Oferta oferta) {
        return new TrocaResponse(
                oferta.getIdOferta(),
                oferta.getStatus(),
                oferta.getDataCriacao(),
                oferta.getPrazoLimite(),
                oferta.getDescricao(),
                oferta.getValorDeMercado(),
                oferta.getCpfProponente()
        );
    }
}
