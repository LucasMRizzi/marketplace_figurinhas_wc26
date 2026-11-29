package br.com.marketplace.repository;

import br.com.marketplace.entity.Concretizacao;
import org.springframework.data.mongodb.repository.MongoRepository;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

public interface ConcretizacaoRepository
        extends MongoRepository<Concretizacao, String> {

    Optional<Concretizacao> findByIdOferta(String idOferta);

    boolean existsByIdOferta(String idOferta);

    List<Concretizacao> findByCpfAceitante(String cpf);

    List<Concretizacao> findByIdOfertaIn(Collection<String> idsOferta);

    boolean existsByCpfAceitante(String cpf);
}
