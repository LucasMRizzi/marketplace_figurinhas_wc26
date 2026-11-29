package br.com.marketplace.service;

import br.com.marketplace.dto.itemOfertado.CriarItemOfertadoRequest;
import br.com.marketplace.dto.propostaTroca.CriarPropostaTrocaRequest;
import br.com.marketplace.dto.propostaTroca.PropostaTrocaResponse;
import br.com.marketplace.entity.*;
import br.com.marketplace.entity.enums.StatusPropostaTroca;
import br.com.marketplace.exception.RecursoJaExisteException;
import br.com.marketplace.exception.RecursoNaoEncontradoException;
import br.com.marketplace.exception.RegraDeNegocioException;
import br.com.marketplace.mapper.PropostaTrocaMapper;
import br.com.marketplace.repository.ConcretizacaoRepository;
import br.com.marketplace.repository.OfertaRepository;
import br.com.marketplace.repository.PropostaTrocaRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * Gerencia as propostas de troca (coleção "propostas_troca").
 */
@Service
@RequiredArgsConstructor
public class PropostaTrocaService {
    private final PropostaTrocaRepository propostaRepository;
    private final OfertaRepository ofertaRepository;
    private final ConcretizacaoRepository concretizacaoRepository;
    private final Referencias referencias;
    private final PropostaTrocaMapper mapper;

    @Transactional
    public PropostaTrocaResponse criar(String idOferta, Usuario solicitante,
                                       CriarPropostaTrocaRequest request) {
        Oferta oferta = referencias.oferta(idOferta);
        if (!oferta.ehTroca() || !oferta.estaPendente()) {
            throw new RegraDeNegocioException("Esta oferta não está disponível para propostas de troca.");
        }
        if (propostaRepository.existsByIdOfertaAndCpfSolicitanteAndStatus(
                idOferta, solicitante.getCpf(), StatusPropostaTroca.PENDENTE)) {
            throw new RecursoJaExisteException("Você já possui uma proposta pendente para esta troca.");
        }

        PropostaTroca proposta = new PropostaTroca(oferta, solicitante.getCpf());
        for (CriarItemOfertadoRequest itemRequest : request.itens()) {
            PosseFigurinha posse = referencias.posse(itemRequest.idPosse());
            Figurinha figurinha = referencias.figurinha(posse.getFigurinhaId());
            validarPosse(posse, figurinha, solicitante.getCpf(), itemRequest.quantidadeOfertada());
            proposta.adicionarItem(new ItemPropostaTroca(
                    posse, figurinha, itemRequest.quantidadeOfertada(),
                    itemRequest.condicao(), itemRequest.foto()));
        }
        return toResponses(List.of(propostaRepository.save(proposta))).getFirst();
    }

    /**
     * Propostas pendentes recebidas pelo dono das ofertas.
     * Sem join: busca as ofertas do proponente e depois as propostas delas.
     */
    @Transactional(readOnly = true)
    public List<PropostaTrocaResponse> listarRecebidas(String cpfProponente) {
        List<String> idsOfertas = ofertaRepository.findByCpfProponente(cpfProponente)
                .stream().map(Oferta::getIdOferta).toList();
        return toResponses(propostaRepository.findByIdOfertaInAndStatusOrderByDataCriacaoDesc(
                idsOfertas, StatusPropostaTroca.PENDENTE));
    }

    @Transactional(readOnly = true)
    public List<PropostaTrocaResponse> listarEnviadas(String cpfSolicitante) {
        return toResponses(propostaRepository.findByCpfSolicitanteAndStatusOrderByDataCriacaoDesc(
                cpfSolicitante, StatusPropostaTroca.PENDENTE));
    }

    @Transactional(readOnly = true)
    public PropostaTrocaResponse buscar(String idProposta, Usuario usuario) {
        PropostaTroca proposta = buscarProposta(idProposta);
        Oferta oferta = referencias.oferta(proposta.getIdOferta());
        boolean participante = proposta.getCpfSolicitante().equals(usuario.getCpf())
                || oferta.pertenceA(usuario.getCpf());
        if (!participante) {
            throw new RegraDeNegocioException("Você não participa desta proposta de troca.");
        }
        return toResponses(List.of(proposta)).getFirst();
    }

    /**
     * Aceita a proposta: cria a concretização (PAGO), concretiza a oferta e
     * recusa as demais propostas pendentes, tudo na mesma transação.
     * O índice único em concretizacoes.idOferta impede aceites concorrentes
     * (antes era feito com lock pessimista).
     */
    @Transactional
    public PropostaTrocaResponse aceitar(String idProposta, Usuario proponente) {
        PropostaTroca proposta = buscarProposta(idProposta);
        Oferta oferta = referencias.oferta(proposta.getIdOferta());
        validarProponente(oferta, proponente);
        if (!oferta.estaPendente()) {
            throw new RegraDeNegocioException("A oferta não está mais disponível.");
        }
        if (concretizacaoRepository.existsByIdOferta(oferta.getIdOferta())) {
            throw new RecursoJaExisteException("Esta oferta já foi concretizada.");
        }
        for (ItemPropostaTroca item : proposta.getItens()) {
            PosseFigurinha posse = referencias.posse(item.getIdPosse());
            validarPosse(posse, null, proposta.getCpfSolicitante(), item.getQuantidade());
        }

        Concretizacao concretizacao = new Concretizacao(oferta, proposta.getCpfSolicitante());
        concretizacao.confirmarTroca("TROCA-" + idProposta);
        concretizacaoRepository.save(concretizacao);

        proposta.aceitar();
        propostaRepository.save(proposta);

        oferta.concretizar();
        ofertaRepository.save(oferta);

        List<PropostaTroca> outras = propostaRepository
                .findByIdOfertaAndStatus(oferta.getIdOferta(), StatusPropostaTroca.PENDENTE)
                .stream().filter(outra -> !outra.getIdProposta().equals(idProposta))
                .toList();
        outras.forEach(PropostaTroca::recusar);
        propostaRepository.saveAll(outras);

        return toResponses(List.of(proposta)).getFirst();
    }

    @Transactional
    public PropostaTrocaResponse recusar(String idProposta, Usuario proponente) {
        PropostaTroca proposta = buscarProposta(idProposta);
        validarProponente(referencias.oferta(proposta.getIdOferta()), proponente);
        proposta.recusar();
        return toResponses(List.of(propostaRepository.save(proposta))).getFirst();
    }

    private void validarProponente(Oferta oferta, Usuario usuario) {
        if (!oferta.pertenceA(usuario.getCpf())) {
            throw new RegraDeNegocioException("Somente o dono da oferta pode responder esta proposta.");
        }
    }

    private void validarPosse(PosseFigurinha posse, Figurinha figurinha, String cpf, Integer quantidade) {
        if (!posse.pertenceA(cpf)) {
            throw new RegraDeNegocioException("Uma das figurinhas não pertence ao solicitante.");
        }
        if (quantidade == null || quantidade <= 0 || quantidade > posse.getQuantidade()) {
            String nome = figurinha == null ? posse.getFigurinhaId().getCodigo() : figurinha.getNome();
            throw new RegraDeNegocioException("Quantidade indisponível para " + nome + ".");
        }
    }

    private List<PropostaTrocaResponse> toResponses(List<PropostaTroca> propostas) {
        Map<String, Oferta> ofertas = referencias.ofertas(
                propostas.stream().map(PropostaTroca::getIdOferta).toList());
        List<String> cpfs = new ArrayList<>();
        propostas.forEach(p -> cpfs.add(p.getCpfSolicitante()));
        ofertas.values().forEach(o -> cpfs.add(o.getCpfProponente()));
        Map<String, Usuario> usuarios = referencias.usuarios(cpfs);

        return propostas.stream().map(p -> {
            Oferta oferta = ofertas.get(p.getIdOferta());
            return mapper.toResponse(p, oferta,
                    usuarios.get(p.getCpfSolicitante()),
                    oferta == null ? null : usuarios.get(oferta.getCpfProponente()));
        }).toList();
    }

    private PropostaTroca buscarProposta(String idProposta) {
        return propostaRepository.findById(idProposta)
                .orElseThrow(() -> new RecursoNaoEncontradoException("Proposta de troca não encontrada."));
    }
}
