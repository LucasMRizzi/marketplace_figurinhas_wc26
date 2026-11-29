package br.com.marketplace.service;

import br.com.marketplace.dto.posseFigurinha.CriarPosseFigurinhaRequest;
import br.com.marketplace.dto.posseFigurinha.PosseFigurinhaResponse;
import br.com.marketplace.entity.Figurinha;
import br.com.marketplace.entity.PosseFigurinha;
import br.com.marketplace.entity.enums.StatusOferta;
import br.com.marketplace.entity.enums.StatusPropostaTroca;
import br.com.marketplace.entity.id.FigurinhaId;
import br.com.marketplace.exception.RecursoNaoEncontradoException;
import br.com.marketplace.exception.RegraDeNegocioException;
import br.com.marketplace.mapper.PosseFigurinhaMapper;
import br.com.marketplace.repository.OfertaRepository;
import br.com.marketplace.repository.PosseFigurinhaRepository;
import br.com.marketplace.repository.PropostaTrocaRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Map;

/**
 * Gerencia o inventário de figurinhas dos usuários (coleção "posses").
 */
@Service
@RequiredArgsConstructor
public class PosseFigurinhaService {

    private final PosseFigurinhaRepository posseRepository;
    private final OfertaRepository ofertaRepository;
    private final PropostaTrocaRepository propostaTrocaRepository;
    private final Referencias referencias;
    private final PosseFigurinhaMapper posseMapper;

    /**
     * Adiciona figurinhas ao inventário. Se o usuário já possui a figurinha,
     * soma a quantidade (o índice único {cpfUsuario, figurinhaId} impede duplicatas).
     */
    @Transactional
    public PosseFigurinhaResponse adicionar(
            String cpfUsuario,
            CriarPosseFigurinhaRequest request
    ) {
        referencias.usuario(cpfUsuario);

        FigurinhaId figurinhaId = new FigurinhaId(
                request.codigoFigurinha(),
                request.tipoFigurinha()
        );

        Figurinha figurinha = referencias.figurinha(figurinhaId);

        PosseFigurinha posse = posseRepository
                .findByCpfUsuarioAndFigurinhaId(cpfUsuario, figurinhaId)
                .orElse(null);

        if (posse == null) {
            posse = posseMapper.toEntity(
                    cpfUsuario,
                    figurinha,
                    request
            );
        } else {
            posse.adicionarQuantidade(
                    request.quantidade()
            );
        }

        return posseMapper.toResponse(posseRepository.save(posse), figurinha);
    }

    @Transactional(readOnly = true)
    public PosseFigurinhaResponse buscar(String idPosse) {
        return toResponse(buscarEntidade(idPosse));
    }

    @Transactional(readOnly = true)
    public List<PosseFigurinhaResponse> listarPorUsuario(
            String cpfUsuario
    ) {
        List<PosseFigurinha> posses =
                posseRepository.findByCpfUsuario(cpfUsuario);

        Map<FigurinhaId, Figurinha> figurinhas = referencias.figurinhas(
                posses.stream().map(PosseFigurinha::getFigurinhaId).toList()
        );

        return posses.stream()
                .map(posse -> posseMapper.toResponse(
                        posse,
                        figurinhas.get(posse.getFigurinhaId())
                ))
                .toList();
    }

    @Transactional
    public PosseFigurinhaResponse removerQuantidade(
            String idPosse,
            int quantidade
    ) {
        PosseFigurinha posse =
                buscarEntidade(idPosse);

        posse.removerQuantidade(quantidade);

        if (posse.getQuantidade() == 0) {
            PosseFigurinhaResponse response = toResponse(posse);

            validarSemReferenciasAtivas(posse);
            posseRepository.delete(posse);

            return response;
        }

        return toResponse(posseRepository.save(posse));
    }

    @Transactional
    public void remover(String idPosse) {
        PosseFigurinha posse =
                buscarEntidade(idPosse);

        validarSemReferenciasAtivas(posse);

        posseRepository.delete(posse);
    }

    /**
     * =========================================================
     * Auxiliares
     * =========================================================
     */

    /**
     * Sem cascade/FK no MongoDB: bloqueia a exclusão de uma posse que ainda
     * aparece em itens de uma oferta PENDENTE ou de uma proposta de troca PENDENTE.
     * Consulta: { 'itensOfertados.idPosse': id, status: 'PENDENTE' }.
     */
    private void validarSemReferenciasAtivas(PosseFigurinha posse) {
        boolean emOferta = ofertaRepository.existsByItensOfertadosIdPosseAndStatus(
                posse.getIdPosse(),
                StatusOferta.PENDENTE
        );

        boolean emProposta = propostaTrocaRepository.existsByItensIdPosseAndStatus(
                posse.getIdPosse(),
                StatusPropostaTroca.PENDENTE
        );

        if (emOferta || emProposta) {
            throw new RegraDeNegocioException(
                    "Essa figurinha está em uma negociação pendente e não pode ser removida."
            );
        }
    }

    private PosseFigurinhaResponse toResponse(PosseFigurinha posse) {
        Figurinha figurinha = referencias
                .figurinhas(List.of(posse.getFigurinhaId()))
                .get(posse.getFigurinhaId());

        return posseMapper.toResponse(posse, figurinha);
    }

    private PosseFigurinha buscarEntidade(String idPosse) {
        return posseRepository.findById(idPosse)
                .orElseThrow(() ->
                        new RecursoNaoEncontradoException(
                                "Posse não encontrada."
                        )
                );
    }
}
