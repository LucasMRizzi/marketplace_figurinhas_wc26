package br.com.marketplace.mapper;

import br.com.marketplace.dto.album.AlbumResponse;
import br.com.marketplace.dto.album.CriarAlbumRequest;
import br.com.marketplace.entity.Album;
import org.springframework.stereotype.Component;

@Component
public class AlbumMapper {

    public Album toEntity(
            CriarAlbumRequest request,
            String cpfUsuario
    ){
        return new Album(
                request.nome(),
                cpfUsuario
        );
    }

    public AlbumResponse toResponse(
            Album album
    ){
        return new AlbumResponse(
            album.getNome(),
            album.getCpfUsuario(),
            album.getCompletude()
        );
    }
}
