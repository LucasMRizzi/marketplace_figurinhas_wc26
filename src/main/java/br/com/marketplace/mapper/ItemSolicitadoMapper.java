package br.com.marketplace.mapper;

import br.com.marketplace.dto.itemSolicitado.AtualizarItemSolicitadoRequest;
import br.com.marketplace.dto.itemSolicitado.CriarItemSolicitadoRequest;
import br.com.marketplace.dto.itemSolicitado.ItemSolicitadoResponse;
import br.com.marketplace.entity.Figurinha;
import br.com.marketplace.entity.ItemSolicitado;
import br.com.marketplace.entity.Oferta;
import org.springframework.stereotype.Component;

@Component
public class ItemSolicitadoMapper {

    public ItemSolicitado toEntity(
            CriarItemSolicitadoRequest request,
            Figurinha figurinha
    ) {
        return new ItemSolicitado(
                figurinha,
                request.quantidade()
        );
    }

    public ItemSolicitadoResponse toResponse(
            Oferta oferta,
            ItemSolicitado item
    ) {
        return new ItemSolicitadoResponse(
                item.getIdItemSolicitado(),
                oferta.getIdOferta(),
                item.getFigurinha().getCodigo(),
                item.getFigurinha().getTipo(),
                item.getNomeFigurinha(),
                item.getQuantidade()
        );
    }

    public void updateEntity(
            ItemSolicitado item,
            AtualizarItemSolicitadoRequest request
    ) {
        item.alterarQuantidade(request.quantidade());
    }
}
