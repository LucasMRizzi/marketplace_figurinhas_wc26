package br.com.marketplace.entity;

import br.com.marketplace.entity.enums.TipoFigurinha;
import br.com.marketplace.entity.id.FigurinhaId;
import lombok.AccessLevel;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.mapping.Document;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.math.BigDecimal;

@Getter
@Setter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
@Document(collection = "figurinhas")
public class Figurinha {

    /**
     * =========================================================
     * Variáveis
     * =========================================================
     */

    /** _id composto {codigo, tipo}. */
    @Id
    private FigurinhaId id;

    private String nome;

    private BigDecimal valorDeMercado;

    /**
     * =========================================================
     * Métodos
     * =========================================================
     */

    public Figurinha(
            FigurinhaId id,
            String nome
    ) {
        this.id = id;
        this.nome = nome;
        this.valorDeMercado = BigDecimal.ZERO;
    }

    public void atualizarDados(
            String nome,
            BigDecimal valorDeMercado
    ) {
        if(nome == null || nome.isBlank()){
            throw new IllegalArgumentException(
                    "O nome é obrigatório."
            );
        }

        if(valorDeMercado == null){
            throw new IllegalArgumentException(
                    "O valor de mercado é obrigatório."
            );
        }

        if(valorDeMercado.compareTo(BigDecimal.ZERO) < 0){
            throw new IllegalArgumentException(
                    "O valor de mercado não pode ser menor que 0."
            );
        }

        this.nome = nome;
        this.valorDeMercado = valorDeMercado;
    }

    public String getCodigo(){
        return id.getCodigo();
    }

    public TipoFigurinha getTipo(){
        return id.getTipo();
    }

}
