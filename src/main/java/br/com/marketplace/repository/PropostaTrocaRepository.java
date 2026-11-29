package br.com.marketplace.repository;

import br.com.marketplace.entity.PropostaTroca;
import br.com.marketplace.entity.enums.StatusPropostaTroca;
import org.springframework.data.mongodb.repository.MongoRepository;

import java.util.Collection;
import java.util.List;

public interface PropostaTrocaRepository extends MongoRepository<PropostaTroca, String> {

    boolean existsByIdOfertaAndCpfSolicitanteAndStatus(
            String idOferta, String cpf, StatusPropostaTroca status);

    List<PropostaTroca> findByIdOfertaInAndStatusOrderByDataCriacaoDesc(
            Collection<String> idsOferta, StatusPropostaTroca status);

    List<PropostaTroca> findByCpfSolicitanteAndStatusOrderByDataCriacaoDesc(
            String cpf, StatusPropostaTroca status);

    List<PropostaTroca> findByIdOfertaAndStatus(
            String idOferta, StatusPropostaTroca status);

    boolean existsByIdOferta(String idOferta);

    boolean existsByCpfSolicitante(String cpf);

    boolean existsByItensIdPosseAndStatus(String idPosse, StatusPropostaTroca status);
}
