# Deploy: MongoDB Atlas + Render

Passo a passo para publicar a versão MongoDB do marketplace. O backend (Spring Boot
com o React compilado embutido) continua sendo publicado no Render pelo `Dockerfile`;
só o banco muda de PostgreSQL (Neon) para MongoDB (Atlas).

## 1. MongoDB Atlas

1. Crie uma conta em <https://cloud.mongodb.com> e um cluster **M0 (gratuito)**.
   O Atlas sempre roda como *replica set*, então as transações usadas pela aplicação
   (`@Transactional` com `MongoTransactionManager`) funcionam sem configuração extra.
2. Em **Database Access**, crie um usuário de banco com permissão *Read and write to any database*.
3. Em **Network Access**, adicione `0.0.0.0/0`. O Render não tem IP de saída fixo no plano gratuito.
4. Em **Connect → Drivers**, copie a URI e acrescente o nome do banco:

   ```
   mongodb+srv://<usuario>:<senha>@<cluster>.mongodb.net/marketplaceFigurinhas?retryWrites=true&w=majority
   ```

   Se a senha tiver caracteres especiais (`@`, `:`, `/`, `#`...), codifique-os em URL.

## 2. Popular o banco com o seed

Com o [mongosh](https://www.mongodb.com/docs/mongodb-shell/install/) instalado:

```bash
mongosh "mongodb+srv://<usuario>:<senha>@<cluster>.mongodb.net/marketplaceFigurinhas" database/mongodb/seed.js
mongosh "mongodb+srv://<usuario>:<senha>@<cluster>.mongodb.net/marketplaceFigurinhas" database/mongodb/verificar-integridade.js
```

> O seed executa `db.dropDatabase()`. Rode-o só no banco do projeto.

Sem mongosh instalado, dá para usar o do container local:

```bash
docker exec marketplace-mongo mongosh "<uri-do-atlas>" /seed/seed.js
```

Usuários de teste criados pelo seed (senha `senha1234`): `ana@exemplo.com`, `bruno@exemplo.com`,
`carla@exemplo.com`, `diego@exemplo.com`, `elisa@exemplo.com`, `felipe@exemplo.com`.

## 3. Render

No serviço web do backend:

1. **Environment**: remova `DB_HOST`, `POSTGRES_DB`, `POSTGRES_USER`, `POSTGRES_PASSWORD` e `POSTGRES_PORT`.
2. Crie `MONGODB_URI` com a URI do Atlas (passo 1.4).
3. Mantenha as variáveis do RabbitMQ (`RABBITMQ_HOST`, `RABBITMQ_PORT`, `RABBITMQ_USER`,
   `RABBITMQ_PASSWORD`, `RABBITMQ_VHOST`). Essa parte não muda.
4. Faça o merge da branch e rode **Manual Deploy → Deploy latest commit** (ou aguarde o auto-deploy).
5. Nos logs, confirme a linha `Discovered replica set primary ...` ou `Monitor thread successfully connected`
   apontando para o host do Atlas, e depois `Started MarketplaceApplication`.

## 4. Validação

1. Abra a URL do Render, faça login com `ana@exemplo.com` / `senha1234`.
2. Confira inventário, listagem de ofertas, criação de oferta, aceite de uma venda e
   a tela de negociações (o pagamento passa pelo RabbitMQ e a oferta vira `CONCRETIZADA`).
3. Só depois de validar, desligue/remova o banco PostgreSQL no Neon.

## 5. RabbitMQ

O broker de produção (CloudAMQP ou outro) continua o mesmo. Confira apenas se as
variáveis `RABBITMQ_*` continuam configuradas no Render.
