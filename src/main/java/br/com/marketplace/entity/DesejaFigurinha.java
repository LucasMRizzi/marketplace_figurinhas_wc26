package br.com.marketplace.entity;

import br.com.marketplace.entity.id.DesejaFigurinhaId;
import br.com.marketplace.entity.id.FigurinhaId;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.mapping.Document;

/**
 * Coleção "desejos" (antiga tabela Deseja_Figurinha, relação N:N).
 * O documento é composto apenas pela chave {usuario, codigo, tipo}.
 */
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
@Document(collection = "desejos")
public class DesejaFigurinha {

    @Id
    private DesejaFigurinhaId id;

    public DesejaFigurinha(
            String cpfUsuario,
            FigurinhaId figurinhaId
    ) {
        if (cpfUsuario == null || figurinhaId == null) {
            throw new IllegalArgumentException(
                    "Usuário e figurinha são obrigatórios."
            );
        }

        this.id = new DesejaFigurinhaId(
                cpfUsuario,
                figurinhaId.getCodigo(),
                figurinhaId.getTipo()
        );
    }

    public String getCpfUsuario() {
        return id.getUsuario();
    }

    public FigurinhaId getFigurinhaId() {
        return id.getFigurinhaId();
    }
}
