package br.com.marketplace.mapper;

import br.com.marketplace.dto.desejaFigurinha.DesejaFigurinhaResponse;
import br.com.marketplace.entity.DesejaFigurinha;
import br.com.marketplace.entity.Figurinha;
import org.springframework.stereotype.Component;

@Component
public class DesejaFigurinhaMapper {

    public DesejaFigurinha toEntity(
            String cpfUsuario,
            Figurinha figurinha
    ) {
        return new DesejaFigurinha(
            cpfUsuario,
            figurinha.getId()
        );
    }

    public DesejaFigurinhaResponse toResponse(
            DesejaFigurinha desejo,
            Figurinha figurinha
    ) {
        return new DesejaFigurinhaResponse(
                desejo.getCpfUsuario(),
                desejo.getId().getCodigo(),
                desejo.getId().getTipo(),
                figurinha == null ? null : figurinha.getNome()
        );
    }
}
