package br.com.marketplace.repository;

import br.com.marketplace.entity.Oferta;
import br.com.marketplace.entity.enums.StatusOferta;
import br.com.marketplace.entity.enums.TipoOferta;
import org.springframework.data.mongodb.repository.MongoRepository;

import java.time.LocalDateTime;
import java.util.List;

public interface OfertaRepository extends MongoRepository<Oferta, String> {

    List<Oferta> findByCpfProponente(String cpf);

    List<Oferta> findByTipo(TipoOferta tipo);

    List<Oferta> findByStatus(StatusOferta status);

    List<Oferta> findByTipoAndStatus(
            TipoOferta tipo,
            StatusOferta status
    );

    /** Cobre as antigas buscas de VendaRepository/TrocaRepository. */
    List<Oferta> findByTipoAndCpfProponente(
            TipoOferta tipo,
            String cpf
    );

    List<Oferta> findByStatusAndPrazoLimiteBefore(
            StatusOferta status,
            LocalDateTime dataAtual
    );

    /** { 'itensOfertados.idPosse': id, status: 'PENDENTE' } */
    boolean existsByItensOfertadosIdPosseAndStatus(
            String idPosse,
            StatusOferta status
    );
}
