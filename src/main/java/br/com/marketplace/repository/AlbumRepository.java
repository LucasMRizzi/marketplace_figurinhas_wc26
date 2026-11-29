package br.com.marketplace.repository;

import br.com.marketplace.entity.Album;
import br.com.marketplace.entity.id.AlbumId;
import org.springframework.data.mongodb.repository.MongoRepository;

import java.util.List;

public interface AlbumRepository extends MongoRepository<Album, AlbumId> {

    /** { "_id.usuario": cpf } */
    List<Album> findByIdUsuario(String cpf);
}
