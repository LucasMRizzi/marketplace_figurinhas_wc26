package br.com.marketplace.mapper;

import br.com.marketplace.dto.figurinhaColada.FigurinhaColadaResponse;
import br.com.marketplace.entity.Album;
import br.com.marketplace.entity.Figurinha;
import org.springframework.stereotype.Component;

@Component
public class FigurinhaColadaMapper {

    public FigurinhaColadaResponse toResponse(
            Album album,
            Album.FiguraColada colada,
            Figurinha figurinha
    ) {
        return new FigurinhaColadaResponse(
                album.getNome(),
                album.getCpfUsuario(),
                colada.codigo(),
                colada.tipo(),
                figurinha == null ? null : figurinha.getNome()
        );
    }
}
