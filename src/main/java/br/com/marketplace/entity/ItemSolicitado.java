package br.com.marketplace.entity;

import br.com.marketplace.entity.id.FigurinhaId;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import org.bson.types.ObjectId;

/**
 * Subdocumento embutido em "ofertas.itensSolicitados" (antiga tabela Item_Solicitado).
 * Existe apenas em ofertas do tipo TROCA.
 */
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class ItemSolicitado {

    private String idItemSolicitado;

    /** Referência para "figurinhas". */
    private FigurinhaId figurinha;

    /** Snapshot do nome, para exibição sem join. */
    private String nomeFigurinha;

    private Integer quantidade;

    public ItemSolicitado(
            Figurinha figurinha,
            Integer quantidade
    ) {
        if (figurinha == null) {
            throw new IllegalArgumentException(
                    "A figurinha é obrigatória."
            );
        }

        validarQuantidade(quantidade);

        this.idItemSolicitado = new ObjectId().toHexString();
        this.figurinha = figurinha.getId();
        this.nomeFigurinha = figurinha.getNome();
        this.quantidade = quantidade;
    }

    public void alterarQuantidade(Integer quantidade) {
        validarQuantidade(quantidade);

        this.quantidade = quantidade;
    }

    private void validarQuantidade(Integer quantidade){
        if (quantidade == null || quantidade <= 0) {
            throw new IllegalArgumentException(
                    "A quantidade deve ser maior que zero."
            );
        }
    }
}
