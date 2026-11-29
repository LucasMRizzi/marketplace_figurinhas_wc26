package br.com.marketplace.entity;

import br.com.marketplace.entity.enums.Condicao;
import br.com.marketplace.entity.id.FigurinhaId;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import org.bson.types.ObjectId;

import java.math.BigDecimal;

/**
 * Subdocumento embutido em "propostas_troca.itens" (antiga tabela Item_Proposta_Troca).
 * Guarda snapshot da figurinha, como em ItemOfertado.
 */
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class ItemPropostaTroca {

    private String idItemProposta;

    /** Referência para "posses". */
    private String idPosse;

    private FigurinhaId figurinha;

    private String nomeFigurinha;

    private BigDecimal valorUnitario;

    private Integer quantidade;

    private Condicao condicao;

    private String foto;

    public ItemPropostaTroca(PosseFigurinha posse, Figurinha figurinha,
                             Integer quantidade, Condicao condicao, String foto) {
        if (posse == null || figurinha == null || condicao == null) {
            throw new IllegalArgumentException("Posse, figurinha e condição são obrigatórias.");
        }
        if (quantidade == null || quantidade <= 0 || quantidade > posse.getQuantidade()) {
            throw new IllegalArgumentException("A quantidade proposta é inválida.");
        }
        if (foto != null && foto.length() > 255) {
            throw new IllegalArgumentException("A foto deve possuir no máximo 255 caracteres.");
        }
        this.idItemProposta = new ObjectId().toHexString();
        this.idPosse = posse.getIdPosse();
        this.figurinha = figurinha.getId();
        this.nomeFigurinha = figurinha.getNome();
        this.valorUnitario = figurinha.getValorDeMercado();
        this.quantidade = quantidade;
        this.condicao = condicao;
        this.foto = foto;
    }

    public BigDecimal calcularValorTotal() {
        BigDecimal unitario = valorUnitario == null ? BigDecimal.ZERO : valorUnitario;
        return unitario.multiply(BigDecimal.valueOf(quantidade));
    }
}
