package br.com.marketplace.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.data.mongodb.MongoDatabaseFactory;
import org.springframework.data.mongodb.MongoTransactionManager;

/**
 * Configuração do MongoDB.
 *
 * Sem o {@link MongoTransactionManager}, o {@code @Transactional} não teria
 * gerenciador de transações. Transações multi-documento exigem que o
 * MongoDB rode como replica set (ver compose.yaml).
 */
@Configuration
public class MongoConfig {

    @Bean
    MongoTransactionManager transactionManager(MongoDatabaseFactory factory) {
        return new MongoTransactionManager(factory);
    }
}
