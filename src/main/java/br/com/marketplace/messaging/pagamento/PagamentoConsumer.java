package br.com.marketplace.messaging.pagamento;

import br.com.marketplace.config.RabbitConfig;
import br.com.marketplace.entity.Concretizacao;
import br.com.marketplace.entity.Oferta;
import br.com.marketplace.exception.RecursoNaoEncontradoException;
import br.com.marketplace.payment.PagamentoGateway;
import br.com.marketplace.payment.ResultadoPagamento;
import br.com.marketplace.repository.ConcretizacaoRepository;
import br.com.marketplace.repository.OfertaRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

/**
 * Processa os pagamentos das concretizações de forma assíncrona.
 *
 * Diferente do JPA, o MongoDB não tem dirty checking: as alterações na
 * concretização e na oferta precisam de save() explícito, dentro da mesma
 * transação para que as duas fiquem consistentes.
 */
@Component
@RequiredArgsConstructor
public class PagamentoConsumer {

    private final ConcretizacaoRepository concretizacaoRepository;
    private final OfertaRepository ofertaRepository;
    private final PagamentoGateway pagamentoGateway;

    @RabbitListener(
            queues = RabbitConfig.PROCESSAR_PAGAMENTO_QUEUE
    )
    @Transactional
    public void processar(
            ProcessarPagamentoMessage mensagem
    ) {
        Concretizacao concretizacao = concretizacaoRepository
                .findById(mensagem.idConcretizacao())
                .orElseThrow(() ->
                        new RecursoNaoEncontradoException(
                                "Concretização não encontrada."
                        )
                );

        if (!concretizacao.estaPendente()) {
            System.out.println(
                    "Concretização ignorada. Status: "
                            + concretizacao.getStatusPagamento()
            );
            return;
        }

        Oferta oferta = ofertaRepository
                .findById(concretizacao.getIdOferta())
                .orElseThrow(() ->
                        new RecursoNaoEncontradoException(
                                "Oferta não encontrada."
                        )
                );

        if (!oferta.estaPendente()) {
            return;
        }

        if (oferta.ehTroca()) {
            concretizacao.confirmarTroca(
                    "TROCA-LEGADO-" + concretizacao.getIdConcretizacao()
            );
            oferta.concretizar();
            salvar(concretizacao, oferta);
            return;
        }

        concretizacao.iniciarPagamento();

        ResultadoPagamento resultado =
                pagamentoGateway.processar(
                        oferta.getValorDaProposta(),
                        concretizacao.getCpfAceitante(),
                        oferta.getCpfProponente()
                );

        if (resultado.aprovado()) {
            concretizacao.confirmarPagamento(
                    resultado.codigoTransacao()
            );

            oferta.concretizar();
        } else {
            concretizacao.recusarPagamento(
                    resultado.mensagem()
            );
        }

        salvar(concretizacao, oferta);
    }

    private void salvar(Concretizacao concretizacao, Oferta oferta) {
        concretizacaoRepository.save(concretizacao);
        ofertaRepository.save(oferta);
    }
}
