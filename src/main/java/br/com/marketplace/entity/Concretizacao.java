package br.com.marketplace.entity;

import br.com.marketplace.entity.enums.StatusPagamento;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.index.Indexed;
import org.springframework.data.mongodb.core.mapping.Document;

import java.time.LocalDateTime;

/**
 * Coleção "concretizacoes".
 *
 * Relação 1:1 com a oferta (índice único em idOferta, antiga uq_concretizacao_oferta),
 * mantida em coleção própria porque tem ciclo de vida independente
 * (pagamento assíncrono) e é referenciada pelas avaliações.
 */
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
@Document(collection = "concretizacoes")
public class Concretizacao {

    /**
     * =========================================================
     * Variáveis
     * =========================================================
     */

    @Id
    private String idConcretizacao;

    /** Referência para "ofertas". */
    @Indexed(unique = true)
    private String idOferta;

    /** Referência para "usuarios" (cpf). */
    @Indexed
    private String cpfAceitante;

    private StatusPagamento statusPagamento;

    private LocalDateTime dataAceite;

    private String codigoTransacao;

    private String motivoRecusa;

    /**
     * =========================================================
     * Métodos
     * =========================================================
     */

    /**
     * Mantém as regras dos antigos triggers trg_validar_aceitante_concretizacao
     * e trg_validar_status_oferta_concretizacao.
     */
    public Concretizacao(
            Oferta oferta,
            String cpfAceitante
    ) {
        if (oferta == null) {
            throw new IllegalArgumentException(
                    "A oferta é obrigatória."
            );
        }

        if (cpfAceitante == null || cpfAceitante.isBlank()) {
            throw new IllegalArgumentException(
                    "O usuário aceitante é obrigatório."
            );
        }

        if (!oferta.estaPendente()) {
            throw new IllegalStateException(
                    "Somente ofertas pendentes podem ser aceitas."
            );
        }

        if (oferta.getCpfProponente().equals(cpfAceitante)) {
            throw new IllegalArgumentException(
                    "O usuário não pode aceitar a própria oferta."
            );
        }

        this.idOferta = oferta.getIdOferta();
        this.cpfAceitante = cpfAceitante;
        this.statusPagamento = StatusPagamento.PENDENTE;
        this.dataAceite = LocalDateTime.now();
    }

    public boolean estaPendente() {
        return statusPagamento == StatusPagamento.PENDENTE;
    }

    public boolean estaEmProcessamento() {
        return statusPagamento == StatusPagamento.PROCESSAMENTO;
    }

    public boolean pagamentoFinalizado() {
        return statusPagamento == StatusPagamento.PAGO
                || statusPagamento == StatusPagamento.RECUSADO;
    }

    public void iniciarPagamento() {
        if (statusPagamento != StatusPagamento.PENDENTE) {
            throw new IllegalStateException(
                    "Apenas pagamentos pendentes podem ser processados."
            );
        }

        this.statusPagamento =
                StatusPagamento.PROCESSAMENTO;
    }

    public void confirmarPagamento(String codigoTransacao) {
        if (statusPagamento != StatusPagamento.PROCESSAMENTO) {
            throw new IllegalStateException(
                    "O pagamento deve estar em processamento."
            );
        }

        if (codigoTransacao == null
                || codigoTransacao.isBlank()) {
            throw new IllegalArgumentException(
                    "O código da transação é obrigatório."
            );
        }

        this.statusPagamento = StatusPagamento.PAGO;
        this.codigoTransacao = codigoTransacao;
        this.motivoRecusa = null;
    }

    public void confirmarTroca(String codigoTransacao) {
        if (statusPagamento != StatusPagamento.PENDENTE) {
            throw new IllegalStateException("A troca deve estar pendente.");
        }
        this.statusPagamento = StatusPagamento.PAGO;
        this.codigoTransacao = codigoTransacao;
        this.motivoRecusa = null;
    }

    public void recusarPagamento(String motivo) {
        if (statusPagamento != StatusPagamento.PROCESSAMENTO) {
            throw new IllegalStateException(
                    "O pagamento deve estar em processamento."
            );
        }

        this.statusPagamento = StatusPagamento.RECUSADO;
        this.codigoTransacao = null;
        this.motivoRecusa = motivo;
    }

}
