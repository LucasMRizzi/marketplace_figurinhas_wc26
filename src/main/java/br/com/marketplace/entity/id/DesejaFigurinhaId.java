package br.com.marketplace.entity.id;

import br.com.marketplace.entity.enums.TipoFigurinha;
import lombok.*;

import java.io.Serializable;

/**
 * Chave natural do desejo: {usuario, codigo, tipo}.
 * O _id composto garante a unicidade que antes era a PK da tabela.
 */
@Getter
@AllArgsConstructor
@NoArgsConstructor
@EqualsAndHashCode
@ToString
public class DesejaFigurinhaId implements Serializable {

    private String usuario;

    private String codigo;

    private TipoFigurinha tipo;

    public FigurinhaId getFigurinhaId() {
        return new FigurinhaId(codigo, tipo);
    }
}
