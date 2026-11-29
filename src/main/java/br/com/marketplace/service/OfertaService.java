package br.com.marketplace.service;

import br.com.marketplace.dto.oferta.OfertaResponse;
import br.com.marketplace.entity.Oferta;
import br.com.marketplace.entity.Usuario;
import br.com.marketplace.entity.enums.StatusOferta;
import br.com.marketplace.entity.enums.TipoFigurinha;
import br.com.marketplace.entity.enums.TipoOferta;
import br.com.marketplace.mapper.OfertaMapper;
import br.com.marketplace.repository.OfertaRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.query.Criteria;
import org.springframework.data.mongodb.core.query.Query;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.regex.Pattern;

/**
 * Consultas, filtros e alterações de estado das ofertas (coleção "ofertas").
 */
@Service
@RequiredArgsConstructor
public class OfertaService {

    private final OfertaRepository ofertaRepository;
    private final MongoTemplate mongoTemplate;
    private final Referencias referencias;
    private final OfertaMapper ofertaMapper;

    @Transactional(readOnly = true)
    public OfertaResponse buscar(String idOferta) {
        return toResponses(List.of(referencias.oferta(idOferta))).getFirst();
    }

    @Transactional(readOnly = true)
    public List<OfertaResponse> listar(
            TipoOferta tipo,
            StatusOferta status
    ) {
        List<Oferta> ofertas;

        if (tipo != null && status != null) {
            ofertas = ofertaRepository.findByTipoAndStatus(tipo, status);
        } else if (tipo != null) {
            ofertas = ofertaRepository.findByTipo(tipo);
        } else if (status != null) {
            ofertas = ofertaRepository.findByStatus(status);
        } else {
            ofertas = ofertaRepository.findAll();
        }

        return toResponses(ofertas);
    }

    /**
     * Busca avançada de ofertas pendentes (antes uma JPA Specification com joins).
     *
     * Os filtros sobre o proponente (cidade, nome, cpf) são resolvidos primeiro em
     * "usuarios" e viram um filtro cpfProponente $in [...]. O filtro por tipo de
     * figurinha usa o array embutido itensOfertados.figurinha.tipo, sem join.
     */
    @Transactional(readOnly = true)
    public List<OfertaResponse> buscarAvancado(
            List<TipoOferta> tipos,
            List<TipoFigurinha> tiposFigurinha,
            BigDecimal valorMinimo,
            BigDecimal valorMaximo,
            String cidade,
            String termo,
            String cpfUsuarioExcluir
    ) {
        List<Criteria> filtros = new ArrayList<>();

        filtros.add(Criteria.where("status").is(StatusOferta.PENDENTE));

        if (cpfUsuarioExcluir != null) {
            filtros.add(Criteria.where("cpfProponente").ne(cpfUsuarioExcluir));
        }

        if (tipos != null && !tipos.isEmpty()) {
            filtros.add(Criteria.where("tipo").in(tipos));
        }

        if (valorMinimo != null || valorMaximo != null) {
            Criteria valor = Criteria.where("valorDeMercado");
            if (valorMinimo != null) valor = valor.gte(valorMinimo);
            if (valorMaximo != null) valor = valor.lte(valorMaximo);
            filtros.add(valor);
        }

        if (cidade != null && !cidade.isBlank()) {
            List<String> cpfsDaCidade = cpfsDeUsuarios(
                    Criteria.where("endereco.cidade").regex(exato(cidade.trim()))
            );
            filtros.add(Criteria.where("cpfProponente").in(cpfsDaCidade));
        }

        if (termo != null && !termo.isBlank()) {
            Pattern contem = contem(termo.trim());
            List<String> cpfsDoTermo = cpfsDeUsuarios(new Criteria().orOperator(
                    Criteria.where("nome").regex(contem),
                    Criteria.where("_id").regex(contem)
            ));
            filtros.add(new Criteria().orOperator(
                    Criteria.where("descricao").regex(contem),
                    Criteria.where("cpfProponente").in(cpfsDoTermo)
            ));
        }

        if (tiposFigurinha != null && !tiposFigurinha.isEmpty()) {
            filtros.add(Criteria.where("itensOfertados.figurinha.tipo").in(tiposFigurinha));
        }

        Query query = new Query(new Criteria().andOperator(filtros));

        return toResponses(mongoTemplate.find(query, Oferta.class));
    }

    @Transactional(readOnly = true)
    public List<OfertaResponse> listarPorUsuario(String cpf) {
        return toResponses(ofertaRepository.findByCpfProponente(cpf));
    }

    /**
     * Expira manualmente uma oferta pendente.
     */
    @Transactional
    public OfertaResponse expirar(String idOferta) {
        Oferta oferta = referencias.oferta(idOferta);

        oferta.expirar();

        return toResponses(List.of(ofertaRepository.save(oferta))).getFirst();
    }

    /**
     * =========================================================
     * Auxiliares
     * =========================================================
     */

    private List<OfertaResponse> toResponses(List<Oferta> ofertas) {
        Map<String, Usuario> proponentes = referencias.usuarios(
                ofertas.stream().map(Oferta::getCpfProponente).toList()
        );

        return ofertas.stream()
                .map(oferta -> ofertaMapper.toResponse(
                        oferta,
                        proponentes.get(oferta.getCpfProponente())
                ))
                .toList();
    }

    private List<String> cpfsDeUsuarios(Criteria criteria) {
        Query query = new Query(criteria);
        query.fields().include("_id");
        return mongoTemplate.find(query, Usuario.class)
                .stream()
                .map(Usuario::getCpf)
                .toList();
    }

    private static Pattern exato(String valor) {
        return Pattern.compile("^" + Pattern.quote(valor) + "$", Pattern.CASE_INSENSITIVE);
    }

    private static Pattern contem(String valor) {
        return Pattern.compile(Pattern.quote(valor), Pattern.CASE_INSENSITIVE);
    }
}
