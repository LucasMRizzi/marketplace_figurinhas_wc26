package br.com.marketplace.service;

import br.com.marketplace.dto.itemSolicitado.AtualizarItemSolicitadoRequest;
import br.com.marketplace.dto.itemSolicitado.CriarItemSolicitadoRequest;
import br.com.marketplace.dto.itemSolicitado.ItemSolicitadoResponse;
import br.com.marketplace.entity.Figurinha;
import br.com.marketplace.entity.ItemSolicitado;
import br.com.marketplace.entity.Oferta;
import br.com.marketplace.entity.id.FigurinhaId;
import br.com.marketplace.exception.RecursoNaoEncontradoException;
import br.com.marketplace.mapper.ItemSolicitadoMapper;
import br.com.marketplace.repository.OfertaRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

/**
 * Gerencia os itens solicitados, embutidos em "ofertas.itensSolicitados"
 * (apenas em ofertas do tipo TROCA).
 */
@Service
@RequiredArgsConstructor
public class ItemSolicitadoService {

    private final OfertaRepository ofertaRepository;
    private final Referencias referencias;
    private final ItemSolicitadoMapper itemSolicitadoMapper;

    @Transactional
    public ItemSolicitadoResponse criar(
            String idOferta,
            CriarItemSolicitadoRequest request
    ) {
        Oferta troca = buscarTroca(idOferta);

        validarTrocaPendente(troca);

        ItemSolicitado item = montarItem(troca, request);

        troca.adicionarItemSolicitado(item);
        ofertaRepository.save(troca);

        return itemSolicitadoMapper.toResponse(troca, item);
    }

    @Transactional(readOnly = true)
    public List<ItemSolicitadoResponse> listarPorTroca(
            String idOferta
    ) {
        Oferta troca = buscarTroca(idOferta);

        return troca.getItensSolicitados()
                .stream()
                .map(item -> itemSolicitadoMapper.toResponse(troca, item))
                .toList();
    }

    @Transactional(readOnly = true)
    public ItemSolicitadoResponse buscar(
            String idOferta,
            String idItemSolicitado
    ) {
        Oferta troca = buscarTroca(idOferta);

        return itemSolicitadoMapper.toResponse(
                troca,
                buscarItem(troca, idItemSolicitado)
        );
    }

    @Transactional
    public ItemSolicitadoResponse atualizar(
            String idOferta,
            String idItemSolicitado,
            AtualizarItemSolicitadoRequest request
    ) {
        Oferta troca = buscarTroca(idOferta);
        ItemSolicitado item = buscarItem(troca, idItemSolicitado);

        validarTrocaPendente(troca);

        itemSolicitadoMapper.updateEntity(item, request);
        ofertaRepository.save(troca);

        return itemSolicitadoMapper.toResponse(troca, item);
    }

    @Transactional
    public void remover(
            String idOferta,
            String idItemSolicitado
    ) {
        Oferta troca = buscarTroca(idOferta);
        buscarItem(troca, idItemSolicitado);

        validarTrocaPendente(troca);

        troca.removerItemSolicitado(idItemSolicitado);
        ofertaRepository.save(troca);
    }

    /**
     * Monta o item validando a existência da figurinha (antiga FK) e a
     * duplicidade no array (antiga uq_item_solicitado_figurinha_oferta).
     */
    public ItemSolicitado montarItem(
            Oferta troca,
            CriarItemSolicitadoRequest request
    ) {
        FigurinhaId figurinhaId = new FigurinhaId(
                request.codigoFigurinha(),
                request.tipoFigurinha()
        );

        if (troca.possuiItemSolicitado(figurinhaId)) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Essa figurinha já foi solicitada nessa troca."
            );
        }

        Figurinha figurinha = referencias.figurinha(
                figurinhaId,
                "Figurinha "
                        + request.codigoFigurinha()
                        + " do tipo "
                        + request.tipoFigurinha()
                        + " não encontrada."
        );

        return itemSolicitadoMapper.toEntity(request, figurinha);
    }

    /**
     * =========================================================
     * Auxiliares
     * =========================================================
     */

    private ItemSolicitado buscarItem(Oferta troca, String idItemSolicitado) {
        return troca.buscarItemSolicitado(idItemSolicitado)
                .orElseThrow(() ->
                        new RecursoNaoEncontradoException(
                                "Item solicitado não encontrado nessa troca."
                        )
                );
    }

    /** Antigo trigger trg_validar_tipo_oferta_troca. */
    private Oferta buscarTroca(String idOferta) {
        Oferta oferta = referencias.oferta(idOferta, "Troca não encontrada.");

        if (!oferta.ehTroca()) {
            throw new RecursoNaoEncontradoException("Troca não encontrada.");
        }

        return oferta;
    }

    private void validarTrocaPendente(Oferta troca) {
        if (!troca.estaPendente()) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Os itens de uma troca não pendente não podem ser alterados."
            );
        }
    }
}
