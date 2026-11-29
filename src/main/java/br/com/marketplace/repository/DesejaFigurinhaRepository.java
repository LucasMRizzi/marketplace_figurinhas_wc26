package br.com.marketplace.repository;

import br.com.marketplace.entity.DesejaFigurinha;
import br.com.marketplace.entity.enums.TipoFigurinha;
import br.com.marketplace.entity.id.DesejaFigurinhaId;
import org.springframework.data.mongodb.repository.MongoRepository;

import java.util.List;

public interface DesejaFigurinhaRepository
        extends MongoRepository<DesejaFigurinha, DesejaFigurinhaId> {

    List<DesejaFigurinha> findByIdCodigoAndIdTipo(
            String codigo,
            TipoFigurinha tipo
    );

    List<DesejaFigurinha> findByIdUsuario(String cpf);

    boolean existsByIdUsuario(String cpf);

    boolean existsByIdCodigoAndIdTipo(String codigo, TipoFigurinha tipo);
}
