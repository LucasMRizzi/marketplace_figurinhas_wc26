package br.com.marketplace.service;

import br.com.marketplace.dto.figurinhaColada.CriarFigurinhaColadaRequest;
import br.com.marketplace.dto.figurinhaColada.FigurinhaColadaResponse;
import br.com.marketplace.entity.Album;
import br.com.marketplace.entity.Figurinha;
import br.com.marketplace.entity.enums.TipoFigurinha;
import br.com.marketplace.entity.id.AlbumId;
import br.com.marketplace.entity.id.FigurinhaId;
import br.com.marketplace.exception.RecursoJaExisteException;
import br.com.marketplace.exception.RecursoNaoEncontradoException;
import br.com.marketplace.exception.RegraDeNegocioException;
import br.com.marketplace.mapper.FigurinhaColadaMapper;
import br.com.marketplace.repository.AlbumRepository;
import br.com.marketplace.repository.FigurinhaRepository;
import br.com.marketplace.repository.PosseFigurinhaRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.List;
import java.util.Map;

/**
 * Gerencia as figurinhas coladas, hoje embutidas em "albuns.figurinhasColadas".
 */
@Service
@RequiredArgsConstructor
public class FigurinhaColadaService {

    private final AlbumRepository albumRepository;
    private final FigurinhaRepository figurinhaRepository;
    private final PosseFigurinhaRepository posseFigurinhaRepository;
    private final Referencias referencias;
    private final FigurinhaColadaMapper figurinhaColadaMapper;

    /**
     * Cola uma figurinha no álbum: valida que ela existe e que o usuário a possui,
     * adiciona ao array embutido, recalcula a completude e salva o álbum.
     */
    @Transactional
    public FigurinhaColadaResponse colar(
            String cpfUsuario,
            String nomeAlbum,
            CriarFigurinhaColadaRequest request
    ) {
        Album album = buscarAlbum(
                cpfUsuario,
                nomeAlbum
        );

        FigurinhaId figurinhaId = new FigurinhaId(
                request.codigoFigurinha(),
                request.tipoFigurinha()
        );

        Figurinha figurinha = referencias.figurinha(figurinhaId);

        boolean possui = posseFigurinhaRepository
                .existsByCpfUsuarioAndFigurinhaId(
                        cpfUsuario,
                        figurinhaId
                );

        if (!possui) {
            throw new RegraDeNegocioException(
                    "O usuário não possui essa figurinha."
            );
        }

        if (album.estaColada(figurinhaId)) {
            throw new RecursoJaExisteException(
                    "Essa figurinha já está colada no álbum."
            );
        }

        album.colar(figurinhaId);
        recalcularCompletude(album);
        albumRepository.save(album);

        return figurinhaColadaMapper.toResponse(
                album,
                Album.FiguraColada.de(figurinhaId),
                figurinha
        );
    }

    @Transactional(readOnly = true)
    public List<FigurinhaColadaResponse> listar(
            String cpfUsuario,
            String nomeAlbum
    ) {
        Album album = buscarAlbum(cpfUsuario, nomeAlbum);

        Map<FigurinhaId, Figurinha> figurinhas = referencias.figurinhas(
                album.getFigurinhasColadas().stream()
                        .map(Album.FiguraColada::toFigurinhaId)
                        .toList()
        );

        return album.getFigurinhasColadas().stream()
                .map(colada -> figurinhaColadaMapper.toResponse(
                        album,
                        colada,
                        figurinhas.get(colada.toFigurinhaId())
                ))
                .toList();
    }

    @Transactional
    public void remover(
            String cpfUsuario,
            String nomeAlbum,
            String codigo,
            TipoFigurinha tipo
    ) {
        Album album = buscarAlbum(
                cpfUsuario,
                nomeAlbum
        );

        if (!album.descolar(new FigurinhaId(codigo, tipo))) {
            throw new RecursoNaoEncontradoException(
                    "Figurinha colada não encontrada."
            );
        }

        recalcularCompletude(album);
        albumRepository.save(album);
    }

    /**
     * =========================================================
     * Auxiliares
     * =========================================================
     */

    private Album buscarAlbum(
            String cpfUsuario,
            String nomeAlbum
    ) {
        return albumRepository.findById(new AlbumId(nomeAlbum, cpfUsuario))
                .orElseThrow(() ->
                        new RecursoNaoEncontradoException(
                                "Álbum não encontrado."
                        )
                );
    }

    /**
     * Completude = coladas / total de figurinhas do catálogo * 100.
     */
    private void recalcularCompletude(Album album) {
        long totalFigurinhas =
                figurinhaRepository.count();

        if (totalFigurinhas == 0) {
            album.atualizarCompletude(BigDecimal.ZERO);
            return;
        }

        BigDecimal novaCompletude = BigDecimal
                .valueOf(album.getTotalColadas())
                .multiply(BigDecimal.valueOf(100))
                .divide(
                        BigDecimal.valueOf(totalFigurinhas),
                        2,
                        RoundingMode.HALF_UP
                );

        album.atualizarCompletude(
                novaCompletude
        );
    }
}
