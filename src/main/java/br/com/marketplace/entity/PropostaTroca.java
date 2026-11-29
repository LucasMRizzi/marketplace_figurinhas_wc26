package br.com.marketplace.entity;

import br.com.marketplace.entity.enums.StatusPropostaTroca;
import br.com.marketplace.exception.RegraDeNegocioException;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.index.CompoundIndex;
import org.springframework.data.mongodb.core.index.CompoundIndexes;
import org.springframework.data.mongodb.core.mapping.Document;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

/**
 * Coleção "propostas_troca" (tabelas Proposta_Troca + Item_Proposta_Troca).
 * Os itens propostos ficam embutidos, pois só existem dentro da proposta.
 */
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
@Document(collection = "propostas_troca")
@CompoundIndexes({
        @CompoundIndex(name = "idx_proposta_troca_oferta", def = "{'idOferta': 1, 'status': 1}"),
        @CompoundIndex(name = "idx_proposta_troca_solicitante", def = "{'cpfSolicitante': 1, 'status': 1}")
})
public class PropostaTroca {

    @Id
    private String idProposta;

    /** Referência para "ofertas". */
    private String idOferta;

    /** Referência para "usuarios" (cpf). */
    private String cpfSolicitante;

    private StatusPropostaTroca status;

    private LocalDateTime dataCriacao;

    private LocalDateTime dataResposta;

    private List<ItemPropostaTroca> itens = new ArrayList<>();

    public PropostaTroca(Oferta oferta, String cpfSolicitante) {
        if (oferta == null || cpfSolicitante == null) {
            throw new IllegalArgumentException("A oferta e o solicitante são obrigatórios.");
        }
        if (!oferta.ehTroca() || !oferta.estaPendente()) {
            throw new RegraDeNegocioException("Apenas ofertas de troca disponíveis recebem propostas.");
        }
        if (oferta.getCpfProponente().equals(cpfSolicitante)) {
            throw new RegraDeNegocioException("Você não pode enviar uma proposta para a própria oferta.");
        }
        this.idOferta = oferta.getIdOferta();
        this.cpfSolicitante = cpfSolicitante;
        this.status = StatusPropostaTroca.PENDENTE;
        this.dataCriacao = LocalDateTime.now();
    }

    public void adicionarItem(ItemPropostaTroca item) {
        if (item == null) throw new IllegalArgumentException("O item é obrigatório.");
        itens.add(item);
    }

    public BigDecimal calcularValorDeMercado() {
        return itens.stream()
                .map(ItemPropostaTroca::calcularValorTotal)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
    }

    public boolean estaPendente() { return status == StatusPropostaTroca.PENDENTE; }

    public void aceitar() {
        validarPendente();
        status = StatusPropostaTroca.ACEITA;
        dataResposta = LocalDateTime.now();
    }

    public void recusar() {
        validarPendente();
        status = StatusPropostaTroca.RECUSADA;
        dataResposta = LocalDateTime.now();
    }

    private void validarPendente() {
        if (!estaPendente()) throw new RegraDeNegocioException("A proposta já foi respondida.");
    }
}
