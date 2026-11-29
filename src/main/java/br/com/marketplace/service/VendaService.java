package br.com.marketplace.service;

import br.com.marketplace.dto.itemOfertado.CriarItemOfertadoRequest;
import br.com.marketplace.dto.venda.AtualizarVendaRequest;
import br.com.marketplace.dto.venda.CriarVendaRequest;
import br.com.marketplace.dto.venda.VendaResponse;
import br.com.marketplace.entity.Oferta;
import br.com.marketplace.entity.enums.TipoOferta;
import br.com.marketplace.exception.RecursoNaoEncontradoException;
import br.com.marketplace.exception.RegraDeNegocioException;
import br.com.marketplace.mapper.OfertaMapper;
import br.com.marketplace.repository.ConcretizacaoRepository;
import br.com.marketplace.repository.OfertaRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

/**
 * Gerencia as ofertas do tipo VENDA.
 *
 * No MongoDB não existe mais a tabela Venda: a venda é um documento de
 * "ofertas" com tipo = VENDA e o campo valorDaProposta. O id da venda é o idOferta.
 */
@Service
@RequiredArgsConstructor
public class VendaService {

    private final OfertaRepository ofertaRepository;
    private final ConcretizacaoRepository concretizacaoRepository;
    private final ItemOfertadoService itemOfertadoService;
    private final Referencias referencias;
    private final OfertaMapper ofertaMapper;

    /**
     * Cria a oferta de venda com seus itens em um único documento.
     */
    @Transactional
    public VendaResponse criar(
            String cpfProponente,
            CriarVendaRequest request
    ) {
        referencias.usuario(cpfProponente);

        Oferta oferta = new Oferta(
                TipoOferta.VENDA,
                cpfProponente,
                request.prazoLimite(),
                request.descricao()
        );

        oferta.definirValorDaProposta(request.valorDaProposta());

        adicionarItensOfertados(oferta, request.itensOfertados());

        return ofertaMapper.toVendaResponse(ofertaRepository.save(oferta));
    }

    @Transactional(readOnly = true)
    public VendaResponse buscar(String idOferta){
        return ofertaMapper.toVendaResponse(buscarEntidade(idOferta));
    }

    @Transactional(readOnly = true)
    public List<VendaResponse> listarTodas() {
        return ofertaRepository.findByTipo(TipoOferta.VENDA)
                .stream()
                .map(ofertaMapper::toVendaResponse)
                .toList();
    }

    @Transactional(readOnly = true)
    public List<VendaResponse> listarPorProponente(String cpf){
        return ofertaRepository
                .findByTipoAndCpfProponente(TipoOferta.VENDA, cpf)
                .stream()
                .map(ofertaMapper::toVendaResponse)
                .toList();
    }

    @Transactional
    public VendaResponse atualizar(
            String idOferta,
            AtualizarVendaRequest request
    ){
        Oferta oferta = buscarEntidade(idOferta);

        if (!oferta.estaPendente()) {
            throw new RegraDeNegocioException(
                    "Apenas vendas pendentes podem ser alteradas."
            );
        }

        oferta.definirValorDaProposta(request.valorDaProposta());
        oferta.atualizarOferta(
                request.prazoLimite(),
                request.descricao()
        );

        return ofertaMapper.toVendaResponse(ofertaRepository.save(oferta));
    }

    /**
     * Remove a venda. Sem cascade/FK no MongoDB: impede remover uma oferta
     * já referenciada por uma concretização (antiga fk_concretizacao_oferta).
     */
    @Transactional
    public void remover(String idOferta){
        Oferta oferta = buscarEntidade(idOferta);

        if (concretizacaoRepository.existsByIdOferta(idOferta)) {
            throw new RegraDeNegocioException(
                    "A venda já foi aceita e não pode ser removida."
            );
        }

        ofertaRepository.delete(oferta);
    }

    /**
     * =========================================================
     * Auxiliares
     * =========================================================
     */

    private void adicionarItensOfertados(
            Oferta oferta,
            List<CriarItemOfertadoRequest> itens
    ) {
        for (CriarItemOfertadoRequest itemRequest : itens) {
            oferta.adicionarItemOfertado(
                    itemOfertadoService.montarItem(oferta, itemRequest)
            );
        }
    }

    private Oferta buscarEntidade(String idOferta) {
        Oferta oferta = referencias.oferta(idOferta, "Venda não encontrada.");

        // Antigo trigger trg_validar_tipo_oferta_venda.
        if (!oferta.ehVenda()) {
            throw new RecursoNaoEncontradoException("Venda não encontrada.");
        }

        return oferta;
    }
}
