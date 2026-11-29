package br.com.marketplace.repository;

import br.com.marketplace.entity.Figurinha;
import br.com.marketplace.entity.enums.TipoFigurinha;
import br.com.marketplace.entity.id.FigurinhaId;
import org.springframework.data.mongodb.repository.MongoRepository;

import java.util.List;

public interface FigurinhaRepository extends MongoRepository<Figurinha, FigurinhaId> {

    List<Figurinha> findByIdTipo(TipoFigurinha tipo);

    List<Figurinha> findByNomeContainingIgnoreCase(String nome);
}
