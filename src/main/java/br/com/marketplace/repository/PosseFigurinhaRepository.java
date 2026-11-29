package br.com.marketplace.repository;

import br.com.marketplace.entity.PosseFigurinha;
import br.com.marketplace.entity.id.FigurinhaId;
import org.springframework.data.mongodb.repository.MongoRepository;

import java.util.List;
import java.util.Optional;

public interface PosseFigurinhaRepository extends MongoRepository<PosseFigurinha, String> {

    Optional<PosseFigurinha> findByCpfUsuarioAndFigurinhaId(
            String cpf,
            FigurinhaId figurinhaId
    );

    boolean existsByCpfUsuarioAndFigurinhaId(
            String cpf,
            FigurinhaId figurinhaId
    );

    List<PosseFigurinha> findByCpfUsuario(String cpf);

    boolean existsByCpfUsuario(String cpf);

    boolean existsByFigurinhaId(FigurinhaId figurinhaId);
}
