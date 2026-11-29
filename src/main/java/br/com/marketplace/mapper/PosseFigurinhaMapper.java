package br.com.marketplace.mapper;

import br.com.marketplace.dto.posseFigurinha.CriarPosseFigurinhaRequest;
import br.com.marketplace.dto.posseFigurinha.PosseFigurinhaResponse;
import br.com.marketplace.entity.Figurinha;
import br.com.marketplace.entity.PosseFigurinha;
import org.springframework.stereotype.Component;

@Component
public class PosseFigurinhaMapper {

    public PosseFigurinha toEntity(
            String cpfUsuario,
            Figurinha figurinha,
            CriarPosseFigurinhaRequest request
    ) {
        return new PosseFigurinha(
                cpfUsuario,
                figurinha.getId(),
                request.quantidade()
        );
    }

    /**
     * O nome e o valor vêm da figurinha carregada pelo service.
     */
    public PosseFigurinhaResponse toResponse(
            PosseFigurinha posse,
            Figurinha figurinha
    ){
        return new PosseFigurinhaResponse(
                posse.getIdPosse(),
                posse.getCpfUsuario(),
                posse.getFigurinhaId().getCodigo(),
                posse.getFigurinhaId().getTipo(),
                figurinha == null ? null : figurinha.getNome(),
                posse.getQuantidade(),
                figurinha == null ? null : figurinha.getValorDeMercado()
        );
    }
}
