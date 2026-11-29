package br.com.marketplace.service;

import br.com.marketplace.dto.itemOfertado.AtualizarItemOfertadoRequest;
import br.com.marketplace.dto.itemOfertado.CriarItemOfertadoRequest;
import br.com.marketplace.dto.itemOfertado.ItemOfertadoResponse;
import br.com.marketplace.entity.Figurinha;
import br.com.marketplace.entity.ItemOfertado;
import br.com.marketplace.entity.Oferta;
import br.com.marketplace.entity.PosseFigurinha;
import br.com.marketplace.exception.RecursoNaoEncontradoException;
import br.com.marketplace.exception.RegraDeNegocioException;
import br.com.marketplace.mapper.ItemOfertadoMapper;
import br.com.marketplace.repository.OfertaRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

/**
 * Gerencia os itens ofertados, embutidos em "ofertas.itensOfertados".
 * Toda alteração carrega a oferta, altera o array, recalcula o valor de
 * mercado e salva o documento inteiro (operação atômica no MongoDB).
 */
@Service
@RequiredArgsConstructor
public class ItemOfertadoService {

    private final OfertaRepository ofertaRepository;
    private final Referencias referencias;
    private final ItemOfertadoMapper itemOfertadoMapper;

    @Transactional
    public ItemOfertadoResponse criar(
            String idOferta,
            CriarItemOfertadoRequest request
    ) {
        Oferta oferta = buscarOferta(idOferta);

        validarOfertaPendente(oferta);

        ItemOfertado item = montarItem(oferta, request);

        oferta.adicionarItemOfertado(item);
        ofertaRepository.save(oferta);

        return itemOfertadoMapper.toResponse(oferta, item);
    }

    @Transactional(readOnly = true)
    public List<ItemOfertadoResponse> listarPorOferta(
            String idOferta
    ) {
        Oferta oferta = buscarOferta(idOferta);

        return oferta.getItensOfertados()
                .stream()
                .map(item -> itemOfertadoMapper.toResponse(oferta, item))
                .toList();
    }

    @Transactional(readOnly = true)
    public ItemOfertadoResponse buscar(
            String idOferta,
            String idItem
    ) {
        Oferta oferta = buscarOferta(idOferta);

        return itemOfertadoMapper.toResponse(
                oferta,
                buscarItem(oferta, idItem)
        );
    }

    @Transactional
    public ItemOfertadoResponse atualizar(
            String idOferta,
            String idItem,
            AtualizarItemOfertadoRequest request
    ) {
        Oferta oferta = buscarOferta(idOferta);
        ItemOfertado item = buscarItem(oferta, idItem);

        validarOfertaPendente(oferta);

        PosseFigurinha posse = referencias.posse(item.getIdPosse());
        validarDonoDaPosse(oferta, posse);

        itemOfertadoMapper.updateEntity(item, posse, request);
        oferta.calcularValorDeMercado();
        ofertaRepository.save(oferta);

        return itemOfertadoMapper.toResponse(oferta, item);
    }

    @Transactional
    public void remover(
            String idOferta,
            String idItem
    ) {
        Oferta oferta = buscarOferta(idOferta);
        buscarItem(oferta, idItem);

        validarOfertaPendente(oferta);

        oferta.removerItemOfertado(idItem);
        ofertaRepository.save(oferta);
    }

    /**
     * Monta um item ofertado a partir da requisição, carregando a posse e a
     * figurinha (snapshot) e aplicando as regras dos antigos triggers
     * trg_validar_usuario_item_ofertado e trg_validar_quantidade_item_ofertado.
     * Não salva: quem chama adiciona o item à oferta e salva o documento.
     */
    public ItemOfertado montarItem(
            Oferta oferta,
            CriarItemOfertadoRequest request
    ) {
        PosseFigurinha posse = referencias.posse(request.idPosse());

        validarDonoDaPosse(oferta, posse);

        Figurinha figurinha = referencias.figurinha(posse.getFigurinhaId());

        return itemOfertadoMapper.toEntity(request, posse, figurinha);
    }

    /**
     * =========================================================
     * Auxiliares
     * =========================================================
     */

    private ItemOfertado buscarItem(Oferta oferta, String idItem) {
        return oferta.buscarItemOfertado(idItem)
                .orElseThrow(() ->
                        new RecursoNaoEncontradoException(
                                "Item ofertado não encontrado."
                        )
                );
    }

    private Oferta buscarOferta(String idOferta) {
        return referencias.oferta(idOferta);
    }

    private void validarOfertaPendente(Oferta oferta) {
        if (!oferta.estaPendente()) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Os itens de uma oferta não pendente não podem ser alterados."
            );
        }
    }

    /** Antigo trigger trg_validar_usuario_item_ofertado. */
    private void validarDonoDaPosse(
            Oferta oferta,
            PosseFigurinha posse
    ) {
        if (!posse.pertenceA(oferta.getCpfProponente())) {
            throw new RegraDeNegocioException(
                    "A posse informada não pertence ao proponente da oferta."
            );
        }
    }
}
