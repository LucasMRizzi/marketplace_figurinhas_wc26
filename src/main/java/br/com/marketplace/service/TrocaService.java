package br.com.marketplace.service;

import br.com.marketplace.dto.itemOfertado.CriarItemOfertadoRequest;
import br.com.marketplace.dto.itemSolicitado.CriarItemSolicitadoRequest;
import br.com.marketplace.dto.troca.AtualizarTrocaRequest;
import br.com.marketplace.dto.troca.CriarTrocaRequest;
import br.com.marketplace.dto.troca.TrocaResponse;
import br.com.marketplace.entity.Oferta;
import br.com.marketplace.entity.enums.TipoOferta;
import br.com.marketplace.exception.RecursoNaoEncontradoException;
import br.com.marketplace.exception.RegraDeNegocioException;
import br.com.marketplace.mapper.OfertaMapper;
import br.com.marketplace.repository.ConcretizacaoRepository;
import br.com.marketplace.repository.OfertaRepository;
import br.com.marketplace.repository.PropostaTrocaRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

/**
 * Gerencia as ofertas do tipo TROCA.
 *
 * A troca é um documento de "ofertas" com tipo = TROCA e os arrays
 * itensOfertados e itensSolicitados embutidos. O id da troca é o idOferta.
 */
@Service
@RequiredArgsConstructor
public class TrocaService {

    private final OfertaRepository ofertaRepository;
    private final ConcretizacaoRepository concretizacaoRepository;
    private final PropostaTrocaRepository propostaTrocaRepository;
    private final ItemOfertadoService itemOfertadoService;
    private final ItemSolicitadoService itemSolicitadoService;
    private final Referencias referencias;
    private final OfertaMapper ofertaMapper;

    @Transactional
    public TrocaResponse criar(
            String cpfProponente,
            CriarTrocaRequest request
    ) {
        referencias.usuario(cpfProponente);

        Oferta oferta = new Oferta(
                TipoOferta.TROCA,
                cpfProponente,
                request.prazoLimite(),
                request.descricao()
        );

        for (CriarItemOfertadoRequest itemRequest : request.itensOfertados()) {
            oferta.adicionarItemOfertado(
                    itemOfertadoService.montarItem(oferta, itemRequest)
            );
        }

        for (CriarItemSolicitadoRequest itemRequest : request.itensSolicitados()) {
            oferta.adicionarItemSolicitado(
                    itemSolicitadoService.montarItem(oferta, itemRequest)
            );
        }

        return ofertaMapper.toTrocaResponse(ofertaRepository.save(oferta));
    }

    @Transactional
    public TrocaResponse atualizar(
            String idOferta,
            AtualizarTrocaRequest request
    ) {
        Oferta oferta = buscarEntidade(idOferta);

        if (!oferta.estaPendente()) {
            throw new RegraDeNegocioException(
                    "Apenas trocas pendentes podem ser alteradas."
            );
        }

        oferta.atualizarOferta(
                request.prazoLimite(),
                request.descricao()
        );

        return ofertaMapper.toTrocaResponse(ofertaRepository.save(oferta));
    }

    @Transactional(readOnly = true)
    public TrocaResponse buscar(String idOferta) {
        return ofertaMapper.toTrocaResponse(buscarEntidade(idOferta));
    }

    @Transactional(readOnly = true)
    public List<TrocaResponse> listarTodas() {
        return ofertaRepository.findByTipo(TipoOferta.TROCA)
                .stream()
                .map(ofertaMapper::toTrocaResponse)
                .toList();
    }

    @Transactional(readOnly = true)
    public List<TrocaResponse> listarPorProponente(String cpf) {
        return ofertaRepository
                .findByTipoAndCpfProponente(TipoOferta.TROCA, cpf)
                .stream()
                .map(ofertaMapper::toTrocaResponse)
                .toList();
    }

    /**
     * Remove a troca. Sem FK no MongoDB: impede remover uma oferta referenciada
     * por concretização ou por propostas de troca.
     */
    @Transactional
    public void remover(String idOferta) {
        Oferta oferta = buscarEntidade(idOferta);

        if (!oferta.estaPendente()) {
            throw new RegraDeNegocioException(
                    "Apenas trocas pendentes podem ser removidas."
            );
        }

        if (concretizacaoRepository.existsByIdOferta(idOferta)
                || propostaTrocaRepository.existsByIdOferta(idOferta)) {
            throw new RegraDeNegocioException(
                    "A troca já recebeu propostas e não pode ser removida."
            );
        }

        ofertaRepository.delete(oferta);
    }

    private Oferta buscarEntidade(String idOferta) {
        Oferta oferta = referencias.oferta(idOferta, "Troca não encontrada.");

        // Antigo trigger trg_validar_tipo_oferta_troca.
        if (!oferta.ehTroca()) {
            throw new RecursoNaoEncontradoException("Troca não encontrada.");
        }

        return oferta;
    }
}
