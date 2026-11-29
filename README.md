# Marketplace de Figurinhas da Copa do Mundo 2026

Sistema web para negociação de figurinhas da Copa do Mundo FIFA 2026, permitindo que usuários criem anúncios de venda e troca, gerenciem seus álbuns, inventário, listas de desejos e realizem negociações entre si.

O projeto foi desenvolvido utilizando arquitetura cliente-servidor, com backend em **Spring Boot** e frontend em **React**, utilizando **MongoDB** como banco de dados (migrado do PostgreSQL; ver [relatório da migração](docs/relatorio/relatorio-migracao.md)) e **RabbitMQ** para processamento assíncrono de pagamentos.

---

# Tecnologias

## Backend

- Java 21
- Spring Boot
- Spring Web
- Spring Data MongoDB
- Spring Security
- MongoDB 7 (replica set)
- RabbitMQ
- Maven
- Lombok
- Swagger / OpenAPI

## Frontend

- React
- Vite
- React Router

## Banco de dados

- MongoDB 7 (local via Docker, produção no MongoDB Atlas)
- mongosh (seed, verificação de integridade e buscas)

## Mensageria

- RabbitMQ

## Containerização

- Docker
- Docker Compose

---

# Funcionalidades

## Usuários

- Cadastro
- Login
- Atualização de perfil
- Avaliações
- Controle de saldo

## Inventário

- Adicionar figurinhas
- Remover figurinhas
- Atualizar quantidade
- Consulta do inventário

## Álbuns

- Criar álbum
- Colar figurinhas
- Remover figurinhas
- Cálculo automático da completude

## Ofertas

- Criar venda
- Criar troca
- Adicionar itens ofertados
- Adicionar itens solicitados
- Expirar ofertas
- Consultar ofertas

## Negociações

- Aceitar oferta
- Pagamento assíncrono
- Concretização automática
- Avaliação após negociação

---

# Arquitetura

```
Frontend (React)
        │
        │ HTTP
        ▼
Backend (Spring Boot)
        │
        ├── MongoDB (replica set rs0)
        │
        └── RabbitMQ
                │
                ▼
      Processamento de Pagamentos
```

---

# Estrutura do projeto

```
marketplace/
│
├── src/
├── docker/
├── pom.xml
├── Dockerfile
│
├── frontend/
│   ├── src/
│   ├── public/
│   ├── package.json
│   └── vite.config.js
│
├── database/
│   ├── mongodb/
│   │   ├── seed.js                  # dados de teste
│   │   ├── verificar-integridade.js # substitui as FKs na conferência
│   │   ├── buscas.js                # 8 buscas com SQL equivalente
│   │   ├── exemplos/                # 1 documento por coleção
│   │   └── resultados/              # saída das buscas
│   ├── postgres-legado/             # modelo relacional antigo (referência)
│   └── docs/                        # MER
│
├── docs/
│   ├── DEPLOY.md
│   └── relatorio/
│
├── compose.yaml
├── .env.example
└── README.md
```

---

# Como executar

## 1) Clonar o projeto

```bash
git clone https://github.com/SEU_USUARIO/marketplace_figurinhas_wc26.git

cd marketplace_figurinhas_wc26
```

---

## 2) Configurar variáveis de ambiente

Copie o arquivo:

```text
.env.example
```

para

```text
.env
```

Exemplo:

```env
MONGODB_URI=mongodb://localhost:27017/marketplaceFigurinhas?replicaSet=rs0

RABBITMQ_HOST=localhost
RABBITMQ_USER=marketplace
RABBITMQ_PASSWORD=senha
RABBITMQ_VHOST=marketplace
RABBITMQ_PORT=5672
RABBITMQ_MANAGEMENT_PORT=15672
```

Se `MONGODB_URI` não for definida, a aplicação usa `mongodb://localhost:27017/marketplaceFigurinhas?replicaSet=rs0`.

---

## 3) Subir MongoDB e RabbitMQ

```bash
docker compose up -d
```

O Docker irá:

- iniciar o MongoDB 7 como replica set `rs0` (necessário para transações) — o healthcheck executa o `rs.initiate` na primeira vez;
- iniciar o RabbitMQ.

---

## 4) Popular o banco (seed)

```bash
docker exec marketplace-mongo mongosh --quiet marketplaceFigurinhas /seed/seed.js
docker exec marketplace-mongo mongosh --quiet marketplaceFigurinhas /seed/verificar-integridade.js
```

Ou, com o mongosh instalado na máquina: `mongosh "$MONGODB_URI" database/mongodb/seed.js`.

O seed **apaga o banco** e cria 176 figurinhas, 6 usuários, posses, desejos, álbuns, ofertas
(venda e troca), concretizações, avaliações e propostas de troca. Todos os usuários usam a
senha `senha1234`: `ana@exemplo.com`, `bruno@exemplo.com`, `carla@exemplo.com`,
`diego@exemplo.com`, `elisa@exemplo.com`, `felipe@exemplo.com`.

As buscas de exemplo ficam em `database/mongodb/buscas.js`:

```bash
docker exec marketplace-mongo mongosh --quiet marketplaceFigurinhas /seed/buscas.js
```

---

## 5) Executar o backend

```bash
./mvnw spring-boot:run
```

ou

```bash
mvn spring-boot:run
```

---

## 6) Executar o frontend

```bash
cd marketplace-frontend

npm install

npm run dev
```

---

## 7) Testes

```bash
./mvnw test
```

Os testes de integração sobem um MongoDB descartável com Testcontainers (é preciso ter o Docker rodando).

---

# Banco de dados

O banco é MongoDB, com as coleções `usuarios`, `figurinhas`, `posses`, `desejos`, `albuns`,
`ofertas`, `concretizacoes`, `avaliacoes` e `propostas_troca`. As decisões de modelagem
(o que foi embutido, o que ficou referenciado e por quê) estão no
[relatório da migração](docs/relatorio/relatorio-migracao.md).

O modelo relacional original (PostgreSQL) continua em `database/postgres-legado/` e o MER em `database/docs/`.

O deploy (MongoDB Atlas + Render) está descrito em [docs/DEPLOY.md](docs/DEPLOY.md).

---

# Acessos

Frontend

```
http://localhost:5173
```

Backend

```
http://localhost:8081
```

Swagger

```
http://localhost:8081/swagger-ui/index.html
```

RabbitMQ Management

```
http://localhost:15672
```

---

# Modelo de domínio

O sistema possui como principais entidades:

- Usuário (`usuarios`, com endereço embutido)
- Figurinha (`figurinhas`)
- Inventário (`posses`)
- Lista de desejos (`desejos`)
- Álbum (`albuns`, com figurinhas coladas embutidas)
- Oferta / Venda / Troca (`ofertas`, discriminadas por `tipo`)
- Item Ofertado e Item Solicitado (embutidos em `ofertas`)
- Concretização (`concretizacoes`)
- Avaliação (`avaliacoes`)
- Proposta de Troca (`propostas_troca`)

---

# Fluxo de negociação

```text
Usuário

↓

Adiciona figurinhas ao inventário

↓

Cria uma oferta

↓

Outro usuário aceita

↓

Concretização criada

↓

Pagamento enviado ao RabbitMQ

↓

Processamento do pagamento

↓

Oferta finalizada

↓

Usuários podem se avaliar
```

---

# Segurança

A autenticação é realizada utilizando **Spring Security** com sessões HTTP.

As senhas são armazenadas utilizando **BCrypt**.

---

# API

A documentação completa da API está disponível via Swagger.

```
http://localhost:8081/swagger-ui/index.html
```

---

# Autor

Lucas Rizzi

UNESP – Universidade Estadual Paulista

Projeto desenvolvido para a disciplina de Banco de Dados (Parte 2: migração para MongoDB).