package br.com.marketplace;

import br.com.marketplace.messaging.pagamento.PagamentoProducer;
import org.junit.jupiter.api.BeforeEach;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.mongodb.MongoDBContainer;

/**
 * Base dos testes de integração.
 *
 * O {@link MongoDBContainer} sobe o MongoDB como replica set de um nó, o que
 * permite testar as transações multi-documento. O RabbitMQ não é usado:
 * o listener não inicia e o producer é substituído por um mock; os testes
 * chamam o PagamentoConsumer diretamente.
 */
@SpringBootTest(properties = {
        "spring.rabbitmq.listener.simple.auto-startup=false",
        "spring.rabbitmq.listener.direct.auto-startup=false"
})
@Testcontainers(disabledWithoutDocker = true)
public abstract class IntegracaoMongoTest {

    @Container
    @ServiceConnection
    static final MongoDBContainer MONGO = new MongoDBContainer("mongo:7").withReplicaSet();

    @MockitoBean
    protected PagamentoProducer pagamentoProducer;

    @Autowired
    protected MongoTemplate mongoTemplate;

    /** Limpa os documentos (mantendo os índices) antes de cada teste. */
    @BeforeEach
    void limparBanco() {
        mongoTemplate.getCollectionNames()
                .forEach(colecao -> mongoTemplate.getCollection(colecao).deleteMany(new org.bson.Document()));
    }
}
