package br.com.marketplace.mapper;

import br.com.marketplace.dto.itemOfertado.AtualizarItemOfertadoRequest;
import br.com.marketplace.dto.itemOfertado.CriarItemOfertadoRequest;
import br.com.marketplace.dto.itemOfertado.ItemOfertadoResponse;
import br.com.marketplace.entity.Figurinha;
import br.com.marketplace.entity.ItemOfertado;
import br.com.marketplace.entity.Oferta;
import br.com.marketplace.entity.PosseFigurinha;
import org.springframework.stereotype.Component;

@Component
public class ItemOfertadoMapper {

    public ItemOfertado toEntity(
            CriarItemOfertadoRequest request,
            PosseFigurinha posse,
            Figurinha figurinha
    ) {
        return new ItemOfertado(
                posse,
                figurinha,
                request.quantidadeOfertada(),
                request.condicao(),
                request.foto()
        );
    }

    public ItemOfertadoResponse toResponse(Oferta oferta, ItemOfertado item) {
        return new ItemOfertadoResponse(
                item.getIdItem(),
                oferta.getIdOferta(),
                item.getIdPosse(),
                item.getNomeFigurinha(),
                item.getQuantidadeOfertada(),
                item.getCondicao(),
                item.getFoto()
        );
    }

    public void updateEntity(
            ItemOfertado item,
            PosseFigurinha posse,
            AtualizarItemOfertadoRequest request
    ) {
        item.atualizar(
                posse,
                request.quantidadeOfertada(),
                request.condicao(),
                request.foto()
        );
    }
}
