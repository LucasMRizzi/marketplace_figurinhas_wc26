package br.com.marketplace.entity.id;

import br.com.marketplace.entity.enums.TipoFigurinha;
import lombok.*;

import java.io.Serializable;

/**
 * Chave natural da figurinha: {codigo, tipo}.
 *
 * Usada como _id composto em "figurinhas" e como referência em outras coleções.
 * A ordem dos campos (codigo, tipo) deve ser mantida, porque o MongoDB compara
 * subdocumentos respeitando a ordem dos campos.
 */
@Getter
@NoArgsConstructor
@AllArgsConstructor
@EqualsAndHashCode
@ToString
public class FigurinhaId implements Serializable {

    private String codigo;

    private TipoFigurinha tipo;
}
