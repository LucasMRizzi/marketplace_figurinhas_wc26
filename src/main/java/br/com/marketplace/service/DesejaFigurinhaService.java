package br.com.marketplace.service;

import br.com.marketplace.dto.desejaFigurinha.CriarDesejaFigurinhaRequest;
import br.com.marketplace.dto.desejaFigurinha.DesejaFigurinhaResponse;
import br.com.marketplace.entity.DesejaFigurinha;
import br.com.marketplace.entity.Figurinha;
import br.com.marketplace.entity.enums.TipoFigurinha;
import br.com.marketplace.entity.id.DesejaFigurinhaId;
import br.com.marketplace.entity.id.FigurinhaId;
import br.com.marketplace.exception.RecursoJaExisteException;
import br.com.marketplace.exception.RecursoNaoEncontradoException;
import br.com.marketplace.mapper.DesejaFigurinhaMapper;
import br.com.marketplace.repository.DesejaFigurinhaRepository;
import br.com.marketplace.repository.UsuarioRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Map;

/**
 * Gerencia a lista de desejos (coleção "desejos").
 */
@Service
@RequiredArgsConstructor
public class DesejaFigurinhaService {

    private final DesejaFigurinhaRepository desejoRepository;
    private final UsuarioRepository usuarioRepository;
    private final Referencias referencias;
    private final DesejaFigurinhaMapper desejoMapper;

    /**
     * Adiciona uma figurinha à lista de desejos do usuário.
     * Valida a existência do usuário e da figurinha (antigas FKs) e a
     * unicidade do desejo (antiga PK composta, hoje o _id).
     */
    @Transactional
    public DesejaFigurinhaResponse adicionar(
            String cpfUsuario,
            CriarDesejaFigurinhaRequest request
    ) {
        referencias.usuario(cpfUsuario);

        FigurinhaId figurinhaId = new FigurinhaId(
                request.codigoFigurinha(),
                request.tipoFigurinha()
        );

        Figurinha figurinha = referencias.figurinha(figurinhaId);

        DesejaFigurinhaId desejoId = criarId(
                cpfUsuario,
                figurinhaId.getCodigo(),
                figurinhaId.getTipo()
        );

        if (desejoRepository.existsById(desejoId)) {
            throw new RecursoJaExisteException(
                    "O usuário já deseja essa figurinha."
            );
        }

        DesejaFigurinha salvo = desejoRepository.save(
                desejoMapper.toEntity(cpfUsuario, figurinha)
        );

        return desejoMapper.toResponse(salvo, figurinha);
    }

    @Transactional(readOnly = true)
    public List<DesejaFigurinhaResponse> listarPorUsuario(
            String cpfUsuario
    ) {
        if (!usuarioRepository.existsById(cpfUsuario)) {
            throw new RecursoNaoEncontradoException(
                    "Usuário não encontrado."
            );
        }

        List<DesejaFigurinha> desejos =
                desejoRepository.findByIdUsuario(cpfUsuario);

        Map<FigurinhaId, Figurinha> figurinhas = referencias.figurinhas(
                desejos.stream().map(DesejaFigurinha::getFigurinhaId).toList()
        );

        return desejos.stream()
                .map(desejo -> desejoMapper.toResponse(
                        desejo,
                        figurinhas.get(desejo.getFigurinhaId())
                ))
                .toList();
    }

    @Transactional(readOnly = true)
    public DesejaFigurinhaResponse buscar(
            String cpfUsuario,
            String codigo,
            TipoFigurinha tipo
    ) {
        DesejaFigurinha desejo = buscarEntidade(cpfUsuario, codigo, tipo);

        return desejoMapper.toResponse(
                desejo,
                figurinhaOuNulo(desejo.getFigurinhaId())
        );
    }

    @Transactional
    public void remover(
            String cpfUsuario,
            String codigo,
            TipoFigurinha tipo
    ) {
        desejoRepository.delete(
                buscarEntidade(cpfUsuario, codigo, tipo)
        );
    }

    /**
     * =========================================================
     * Auxiliares
     * =========================================================
     */

    private DesejaFigurinha buscarEntidade(
            String cpfUsuario,
            String codigo,
            TipoFigurinha tipo
    ) {
        return desejoRepository.findById(criarId(cpfUsuario, codigo, tipo))
                .orElseThrow(() ->
                        new RecursoNaoEncontradoException(
                                "Desejo não encontrado."
                        )
                );
    }

    private Figurinha figurinhaOuNulo(FigurinhaId id) {
        return referencias.figurinhas(List.of(id)).get(id);
    }

    private DesejaFigurinhaId criarId(
            String cpfUsuario,
            String codigo,
            TipoFigurinha tipo
    ) {
        return new DesejaFigurinhaId(cpfUsuario, codigo, tipo);
    }
}
