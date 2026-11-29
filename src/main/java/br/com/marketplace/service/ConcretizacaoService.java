package br.com.marketplace.service;

import br.com.marketplace.dto.concretizacao.ConcretizacaoResponse;
import br.com.marketplace.dto.concretizacao.CriarConcretizacaoRequest;
import br.com.marketplace.entity.Concretizacao;
import br.com.marketplace.entity.Oferta;
import br.com.marketplace.entity.Usuario;
import br.com.marketplace.exception.RecursoJaExisteException;
import br.com.marketplace.exception.RecursoNaoEncontradoException;
import br.com.marketplace.exception.RegraDeNegocioException;
import br.com.marketplace.mapper.ConcretizacaoMapper;
import br.com.marketplace.messaging.pagamento.PagamentoSolicitadoEvent;
import br.com.marketplace.repository.ConcretizacaoRepository;
import br.com.marketplace.repository.OfertaRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Gerencia o aceite (concretização) das ofertas (coleção "concretizacoes").
 */
@Service
@RequiredArgsConstructor
public class ConcretizacaoService {

    private final ConcretizacaoRepository concretizacaoRepository;
    private final OfertaRepository ofertaRepository;
    private final Referencias referencias;
    private final ConcretizacaoMapper concretizacaoMapper;
    private final ApplicationEventPublisher eventPublisher;

    /**
     * Registra o aceite de uma oferta de venda. O pagamento é processado de forma
     * assíncrona via RabbitMQ, depois do commit da transação.
     *
     * Regras dos antigos triggers trg_validar_status_oferta_concretizacao e
     * trg_validar_aceitante_concretizacao; a unicidade (uq_concretizacao_oferta)
     * é garantida pelo índice único em concretizacoes.idOferta.
     */
    @Transactional
    public ConcretizacaoResponse criar(
            String idOferta,
            CriarConcretizacaoRequest request
    ) {
        Oferta oferta = referencias.oferta(idOferta);

        if (!oferta.estaPendente()) {
            throw new RegraDeNegocioException(
                    "Apenas ofertas pendentes podem ser aceitas."
            );
        }

        if (oferta.ehTroca()) {
            throw new RegraDeNegocioException(
                    "Para aceitar uma troca, envie uma proposta com as suas figurinhas."
            );
        }

        if (concretizacaoRepository.existsByIdOferta(idOferta)) {
            throw new RecursoJaExisteException(
                    "Essa oferta já possui uma concretização."
            );
        }

        Usuario aceitante = referencias.usuario(
                request.cpfAceitante(),
                "Usuário aceitante não encontrado."
        );

        if (oferta.pertenceA(aceitante.getCpf())) {
            throw new RegraDeNegocioException(
                    "O proponente não pode aceitar a própria oferta."
            );
        }

        // No MongoDB o save() já devolve o documento com o _id gerado (não há flush).
        Concretizacao salva = concretizacaoRepository.save(
                new Concretizacao(oferta, aceitante.getCpf())
        );

        eventPublisher.publishEvent(
                new PagamentoSolicitadoEvent(salva.getIdConcretizacao())
        );

        return toResponses(List.of(salva)).getFirst();
    }

    @Transactional(readOnly = true)
    public ConcretizacaoResponse buscar(String idConcretizacao) {
        Concretizacao concretizacao = concretizacaoRepository
                .findById(idConcretizacao)
                .orElseThrow(() ->
                        new RecursoNaoEncontradoException(
                                "Concretização não encontrada."
                        )
                );

        return toResponses(List.of(concretizacao)).getFirst();
    }

    @Transactional(readOnly = true)
    public ConcretizacaoResponse buscarPorOferta(String idOferta) {
        Concretizacao concretizacao = concretizacaoRepository
                .findByIdOferta(idOferta)
                .orElseThrow(() ->
                        new RecursoNaoEncontradoException(
                                "Concretização não encontrada."
                        )
                );

        return toResponses(List.of(concretizacao)).getFirst();
    }

    @Transactional(readOnly = true)
    public List<ConcretizacaoResponse> listarTodas() {
        return toResponses(concretizacaoRepository.findAll());
    }

    @Transactional(readOnly = true)
    public List<ConcretizacaoResponse> listarPorAceitante(String cpf) {
        return toResponses(concretizacaoRepository.findByCpfAceitante(cpf));
    }

    /**
     * Concretizações em que o usuário participou como proponente ou aceitante.
     * Sem join: primeiro busca as ofertas do usuário e depois as concretizações delas.
     */
    @Transactional(readOnly = true)
    public List<ConcretizacaoResponse> listarDoUsuario(String cpf) {
        List<String> idsOfertas = ofertaRepository.findByCpfProponente(cpf)
                .stream()
                .map(Oferta::getIdOferta)
                .toList();

        Map<String, Concretizacao> unicas = new LinkedHashMap<>();
        concretizacaoRepository.findByIdOfertaIn(idsOfertas)
                .forEach(item -> unicas.put(item.getIdConcretizacao(), item));
        concretizacaoRepository.findByCpfAceitante(cpf)
                .forEach(item -> unicas.put(item.getIdConcretizacao(), item));

        List<Concretizacao> ordenadas = new ArrayList<>(unicas.values());
        ordenadas.sort(Comparator.comparing(Concretizacao::getDataAceite).reversed());

        return toResponses(ordenadas);
    }

    /**
     * Monta os DTOs carregando ofertas e usuários em lote.
     */
    private List<ConcretizacaoResponse> toResponses(List<Concretizacao> concretizacoes) {
        Map<String, Oferta> ofertas = referencias.ofertas(
                concretizacoes.stream().map(Concretizacao::getIdOferta).toList()
        );

        List<String> cpfs = new ArrayList<>();
        concretizacoes.forEach(c -> cpfs.add(c.getCpfAceitante()));
        ofertas.values().forEach(o -> cpfs.add(o.getCpfProponente()));
        Map<String, Usuario> usuarios = referencias.usuarios(cpfs);

        return concretizacoes.stream()
                .map(c -> {
                    Oferta oferta = ofertas.get(c.getIdOferta());
                    return concretizacaoMapper.toResponse(
                            c,
                            oferta,
                            usuarios.get(c.getCpfAceitante()),
                            oferta == null ? null : usuarios.get(oferta.getCpfProponente())
                    );
                })
                .toList();
    }
}
