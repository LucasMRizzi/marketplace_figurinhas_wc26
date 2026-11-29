package br.com.marketplace.entity;

import br.com.marketplace.entity.enums.Condicao;
import br.com.marketplace.entity.id.FigurinhaId;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import org.bson.types.ObjectId;

import java.math.BigDecimal;

/**
 * Subdocumento embutido em "ofertas.itensOfertados" (antiga tabela Item_Ofertado).
 *
 * Guarda um snapshot da figurinha (código, tipo, nome e valor unitário) para que
 * a leitura da oferta não dependa de joins com "posses" e "figurinhas".
 */
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class ItemOfertado {

    /**
     * =========================================================
     * Variáveis
     * =========================================================
     */

    private String idItem;

    /** Referência para "posses". */
    private String idPosse;

    /** Snapshot da figurinha. */
    private FigurinhaId figurinha;

    private String nomeFigurinha;

    private BigDecimal valorUnitario;

    private Integer quantidadeOfertada;

    private Condicao condicao;

    private String foto;

    /**
     * =========================================================
     * Métodos
     * =========================================================
     */

    public ItemOfertado(
            PosseFigurinha posse,
            Figurinha figurinha,
            Integer quantidadeOfertada,
            Condicao condicao,
            String foto
    ) {
        validarPosse(posse);
        validarFigurinha(posse, figurinha);
        validarQuantidade(quantidadeOfertada, posse);
        validarCondicao(condicao);
        validarFoto(foto);

        this.idItem = new ObjectId().toHexString();
        this.idPosse = posse.getIdPosse();
        this.figurinha = figurinha.getId();
        this.nomeFigurinha = figurinha.getNome();
        this.valorUnitario = figurinha.getValorDeMercado();
        this.quantidadeOfertada = quantidadeOfertada;
        this.condicao = condicao;
        this.foto = foto;
    }

    public void atualizar(
            PosseFigurinha posse,
            Integer quantidadeOfertada,
            Condicao condicao,
            String foto
    ) {
        validarPosse(posse);
        validarQuantidade(quantidadeOfertada, posse);
        validarCondicao(condicao);
        validarFoto(foto);

        this.quantidadeOfertada = quantidadeOfertada;
        this.condicao = condicao;
        this.foto = foto;
    }

    public BigDecimal calcularValorDeMercado() {
        BigDecimal unitario = valorUnitario == null
                ? BigDecimal.ZERO
                : valorUnitario;

        return unitario.multiply(
                BigDecimal.valueOf(quantidadeOfertada)
        );
    }

    /**
     * =========================================================
     * Métodos auxiliares
     * =========================================================
     */

    private void validarCondicao(Condicao condicao){
        if (condicao == null) {
            throw new IllegalArgumentException(
                    "A condição é obrigatória."
            );
        }
    }

    private void validarPosse(PosseFigurinha posseFigurinha){
        if (posseFigurinha == null) {
            throw new IllegalArgumentException(
                    "A posse da figurinha é obrigatória."
            );
        }
    }

    private void validarFigurinha(PosseFigurinha posse, Figurinha figurinha) {
        if (figurinha == null) {
            throw new IllegalArgumentException(
                    "A figurinha é obrigatória."
            );
        }

        if (!figurinha.getId().equals(posse.getFigurinhaId())) {
            throw new IllegalArgumentException(
                    "A figurinha não corresponde à posse informada."
            );
        }
    }

    /** Antigo trigger trg_validar_quantidade_item_ofertado. */
    private void validarQuantidade(Integer quantidadeOfertada, PosseFigurinha posseFigurinha){
        if (quantidadeOfertada == null || quantidadeOfertada <= 0) {
            throw new IllegalArgumentException(
                    "A quantidade ofertada deve ser maior que zero."
            );
        }

        if (quantidadeOfertada > posseFigurinha.getQuantidade()) {
            throw new IllegalArgumentException(
                    "A quantidade ofertada é maior que a quantidade possuída."
            );
        }
    }

    private void validarFoto(String foto){
        if (foto != null && foto.length() > 255) {
            throw new IllegalArgumentException(
                    "A foto deve possuir no máximo 255 caracteres."
            );
        }
    }
}
