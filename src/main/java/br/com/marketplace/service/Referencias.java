package br.com.marketplace.service;

import br.com.marketplace.entity.Figurinha;
import br.com.marketplace.entity.Oferta;
import br.com.marketplace.entity.PosseFigurinha;
import br.com.marketplace.entity.Usuario;
import br.com.marketplace.entity.id.FigurinhaId;
import br.com.marketplace.exception.RecursoNaoEncontradoException;
import br.com.marketplace.repository.FigurinhaRepository;
import br.com.marketplace.repository.OfertaRepository;
import br.com.marketplace.repository.PosseFigurinhaRepository;
import br.com.marketplace.repository.UsuarioRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.Collection;
import java.util.HashSet;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;
import java.util.stream.StreamSupport;

/**
 * Resolve as referências entre coleções.
 *
 * No MongoDB não existem chaves estrangeiras nem lazy loading: as referências são
 * guardadas como ids simples e os documentos referenciados são carregados aqui.
 * Os métodos "obrigatórios" substituem as antigas FKs (fk_*): se o documento
 * referenciado não existir, lança {@link RecursoNaoEncontradoException}.
 * Os métodos em lote evitam N+1 consultas ao montar listas de DTOs.
 */
@Component
@RequiredArgsConstructor
public class Referencias {

    private final UsuarioRepository usuarioRepository;
    private final FigurinhaRepository figurinhaRepository;
    private final OfertaRepository ofertaRepository;
    private final PosseFigurinhaRepository posseRepository;

    public Usuario usuario(String cpf) {
        return usuario(cpf, "Usuário não encontrado.");
    }

    public Usuario usuario(String cpf, String mensagem) {
        if (cpf == null) {
            throw new RecursoNaoEncontradoException(mensagem);
        }
        return usuarioRepository.findById(cpf)
                .orElseThrow(() -> new RecursoNaoEncontradoException(mensagem));
    }

    public Figurinha figurinha(FigurinhaId id) {
        return figurinha(id, "Figurinha não encontrada.");
    }

    public Figurinha figurinha(FigurinhaId id, String mensagem) {
        return figurinhaRepository.findById(id)
                .orElseThrow(() -> new RecursoNaoEncontradoException(mensagem));
    }

    public Oferta oferta(String idOferta) {
        return oferta(idOferta, "Oferta não encontrada.");
    }

    public Oferta oferta(String idOferta, String mensagem) {
        if (idOferta == null) {
            throw new RecursoNaoEncontradoException(mensagem);
        }
        return ofertaRepository.findById(idOferta)
                .orElseThrow(() -> new RecursoNaoEncontradoException(mensagem));
    }

    public PosseFigurinha posse(String idPosse) {
        if (idPosse == null) {
            throw new RecursoNaoEncontradoException("Posse não encontrada.");
        }
        return posseRepository.findById(idPosse)
                .orElseThrow(() -> new RecursoNaoEncontradoException(
                        "Posse de ID " + idPosse + " não encontrada."));
    }

    public Map<String, Usuario> usuarios(Collection<String> cpfs) {
        return paraMapa(usuarioRepository.findAllById(new HashSet<>(cpfs)), Usuario::getCpf);
    }

    public Map<FigurinhaId, Figurinha> figurinhas(Collection<FigurinhaId> ids) {
        return paraMapa(figurinhaRepository.findAllById(new HashSet<>(ids)), Figurinha::getId);
    }

    public Map<String, Oferta> ofertas(Collection<String> ids) {
        return paraMapa(ofertaRepository.findAllById(new HashSet<>(ids)), Oferta::getIdOferta);
    }

    private static <K, V> Map<K, V> paraMapa(Iterable<V> valores, Function<V, K> chave) {
        return StreamSupport.stream(valores.spliterator(), false)
                .collect(Collectors.toMap(chave, Function.identity(), (a, b) -> a));
    }
}
