package br.com.marketplace.repository;

import br.com.marketplace.entity.Avaliacao;
import br.com.marketplace.entity.id.AvaliacaoId;
import org.springframework.data.mongodb.repository.Aggregation;
import org.springframework.data.mongodb.repository.MongoRepository;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

public interface AvaliacaoRepository
        extends MongoRepository<Avaliacao, AvaliacaoId> {

    List<Avaliacao> findByIdCpfAvaliado(String cpf);

    List<Avaliacao> findByIdCpfAvaliador(String cpf);

    List<Avaliacao> findByIdIdConcretizacao(String idConcretizacao);

    /**
     * Substitui o JPQL "SELECT AVG(a.nota) ... WHERE a.usuarioAvaliado.cpf = :cpf"
     * e o trigger trg_atualizar_media_avaliacao_usuario.
     */
    @Aggregation(pipeline = {
            "{ $match: { '_id.cpfAvaliado': ?0 } }",
            "{ $group: { _id: null, media: { $avg: '$nota' } } }"
    })
    Optional<BigDecimal> calcularMediaPorAvaliado(String cpf);

    boolean existsByIdCpfAvaliadorOrIdCpfAvaliado(String cpfAvaliador, String cpfAvaliado);
}
