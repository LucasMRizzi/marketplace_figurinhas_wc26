package br.com.marketplace.service;

import br.com.marketplace.dto.avaliacao.AtualizarAvaliacaoRequest;
import br.com.marketplace.dto.avaliacao.AvaliacaoResponse;
import br.com.marketplace.dto.avaliacao.CriarAvaliacaoRequest;
import br.com.marketplace.entity.Avaliacao;
import br.com.marketplace.entity.Concretizacao;
import br.com.marketplace.entity.Oferta;
import br.com.marketplace.entity.Usuario;
import br.com.marketplace.entity.id.AvaliacaoId;
import br.com.marketplace.exception.RecursoJaExisteException;
import br.com.marketplace.exception.RecursoNaoEncontradoException;
import br.com.marketplace.exception.RegraDeNegocioException;
import br.com.marketplace.mapper.AvaliacaoMapper;
import br.com.marketplace.repository.AvaliacaoRepository;
import br.com.marketplace.repository.ConcretizacaoRepository;
import br.com.marketplace.repository.UsuarioRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * Gerencia as avaliações entre os participantes de uma negociação (coleção "avaliacoes").
 *
 * O antigo trigger trg_atualizar_media_avaliacao_usuario virou o método
 * {@link #atualizarMediaAvaliado(String)}, que usa uma agregação $avg e grava
 * o resultado em usuarios.avaliacaoMedia na mesma transação.
 */
@Service
@RequiredArgsConstructor
public class AvaliacaoService {

    private final AvaliacaoRepository avaliacaoRepository;
    private final ConcretizacaoRepository concretizacaoRepository;
    private final UsuarioRepository usuarioRepository;
    private final Referencias referencias;
    private final AvaliacaoMapper avaliacaoMapper;

    @Transactional
    public AvaliacaoResponse criar(
            String idConcretizacao,
            CriarAvaliacaoRequest request,
            Usuario avaliador
    ) {
        Concretizacao concretizacao = concretizacaoRepository
                .findById(idConcretizacao)
                .orElseThrow(() ->
                        new RecursoNaoEncontradoException(
                                "Concretização não encontrada."
                        )
                );

        if (request.cpfAvaliador() != null
                && !request.cpfAvaliador().equals(avaliador.getCpf())) {
            throw new RegraDeNegocioException("O avaliador deve ser o usuário autenticado.");
        }

        // Sem join: carrega a oferta para descobrir o proponente.
        Oferta oferta = referencias.oferta(concretizacao.getIdOferta());
        String cpfProponente = oferta.getCpfProponente();
        String cpfAceitante = concretizacao.getCpfAceitante();
        String cpfAvaliador = avaliador.getCpf();

        String cpfAvaliado;
        if (cpfAvaliador.equals(cpfAceitante)) {
            cpfAvaliado = cpfProponente;
        } else if (cpfAvaliador.equals(cpfProponente)) {
            cpfAvaliado = cpfAceitante;
        } else {
            throw new RegraDeNegocioException("Apenas participantes podem avaliar esta negociação.");
        }

        if (cpfAvaliador.equals(cpfAvaliado)) {
            throw new RegraDeNegocioException("Um usuário não pode avaliar a si mesmo.");
        }

        AvaliacaoId id = new AvaliacaoId(cpfAvaliador, cpfAvaliado, idConcretizacao);

        if (avaliacaoRepository.existsById(id)) {
            throw new RecursoJaExisteException(
                    "Essa avaliação já foi registrada."
            );
        }

        Avaliacao salva = avaliacaoRepository.save(
                avaliacaoMapper.toEntity(
                        request,
                        concretizacao,
                        cpfProponente,
                        cpfAvaliador,
                        cpfAvaliado
                )
        );

        atualizarMediaAvaliado(cpfAvaliado);

        return toResponses(List.of(salva)).getFirst();
    }

    @Transactional(readOnly = true)
    public AvaliacaoResponse buscar(
            String cpfAvaliador,
            String cpfAvaliado,
            String idConcretizacao
    ) {
        return toResponses(List.of(
                buscarEntidade(new AvaliacaoId(cpfAvaliador, cpfAvaliado, idConcretizacao))
        )).getFirst();
    }

    @Transactional(readOnly = true)
    public List<AvaliacaoResponse> listarPorAvaliado(String cpf) {
        return toResponses(avaliacaoRepository.findByIdCpfAvaliado(cpf));
    }

    @Transactional(readOnly = true)
    public List<AvaliacaoResponse> listarPorAvaliador(String cpf) {
        return toResponses(avaliacaoRepository.findByIdCpfAvaliador(cpf));
    }

    @Transactional
    public AvaliacaoResponse atualizar(
            String cpfAvaliador,
            String cpfAvaliado,
            String idConcretizacao,
            AtualizarAvaliacaoRequest request
    ) {
        Avaliacao avaliacao = buscarEntidade(
                new AvaliacaoId(cpfAvaliador, cpfAvaliado, idConcretizacao)
        );

        avaliacao.alterarAvaliacao(
                request.nota(),
                request.comentario()
        );

        Avaliacao salva = avaliacaoRepository.save(avaliacao);

        atualizarMediaAvaliado(cpfAvaliado);

        return toResponses(List.of(salva)).getFirst();
    }

    @Transactional
    public void remover(
            String cpfAvaliador,
            String cpfAvaliado,
            String idConcretizacao
    ) {
        Avaliacao avaliacao = buscarEntidade(
                new AvaliacaoId(cpfAvaliador, cpfAvaliado, idConcretizacao)
        );

        avaliacaoRepository.delete(avaliacao);

        atualizarMediaAvaliado(cpfAvaliado);
    }

    /**
     * =========================================================
     * Auxiliares
     * =========================================================
     */

    /**
     * Recalcula a média do avaliado (antigo trigger AFTER INSERT/UPDATE/DELETE).
     */
    private void atualizarMediaAvaliado(String cpfAvaliado) {
        Usuario avaliado = referencias.usuario(cpfAvaliado);

        BigDecimal media = avaliacaoRepository
                .calcularMediaPorAvaliado(cpfAvaliado)
                .orElse(BigDecimal.ZERO)
                .setScale(2, RoundingMode.HALF_UP);

        avaliado.atualizarAvaliacaoMedia(media);

        usuarioRepository.save(avaliado);
    }

    private List<AvaliacaoResponse> toResponses(List<Avaliacao> avaliacoes) {
        List<String> cpfs = new ArrayList<>();
        avaliacoes.forEach(a -> {
            cpfs.add(a.getCpfAvaliador());
            cpfs.add(a.getCpfAvaliado());
        });
        Map<String, Usuario> usuarios = referencias.usuarios(cpfs);

        return avaliacoes.stream()
                .map(a -> avaliacaoMapper.toResponse(
                        a,
                        usuarios.get(a.getCpfAvaliador()),
                        usuarios.get(a.getCpfAvaliado())
                ))
                .toList();
    }

    private Avaliacao buscarEntidade(AvaliacaoId id) {
        return avaliacaoRepository.findById(id)
                .orElseThrow(() ->
                        new RecursoNaoEncontradoException(
                                "Avaliação não encontrada."
                        )
                );
    }
}
