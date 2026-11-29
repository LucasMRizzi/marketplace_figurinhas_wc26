# Relatório — Migração PostgreSQL → MongoDB

**Disciplina:** Banco de Dados II — Trabalho Parte 2
**Projeto:** Marketplace de Figurinhas da Copa do Mundo 2026 (`marketplace_figurinhas_wc26`)

---

## 1. Introdução

O marketplace permite que colecionadores cadastrem seu inventário de figurinhas, montem álbuns,
mantenham uma lista de desejos e negociem figurinhas entre si por **venda** (com pagamento
assíncrono via RabbitMQ) ou **troca** (com propostas de troca). Depois de uma negociação, os
participantes se avaliam e a reputação média de cada usuário é atualizada.

Na Parte 1 o sistema usava PostgreSQL com JPA/Hibernate, 13 tabelas, 9 triggers e diversas
constraints `CHECK`/`UNIQUE`/`FOREIGN KEY`. Nesta parte, a persistência foi migrada para
**MongoDB**, mantendo a mesma API REST (mesmas URLs e nomes de campos) para que o frontend React
continuasse funcionando sem alterações. Todas as entidades e relacionamentos do MER original
continuam representados; o que mudou foi a estrutura física, justificada na seção 4.

## 2. Ferramentas

| Ferramenta | Uso |
|---|---|
| **Spring Boot 4.1 + Spring Data MongoDB 5.1** | Mapeamento de documentos (`@Document`, `@Id`, `@Indexed`, `@CompoundIndex`), repositórios `MongoRepository`, `@Aggregation` e `MongoTemplate` |
| **MongoDB 7 (Docker)** | Banco local, rodando como *replica set* `rs0` (exigido para transações) |
| **MongoDB Atlas (M0)** | Banco de produção usado pelo Render |
| **mongosh** | Execução do seed, da verificação de integridade e das buscas |
| **MongoDB Compass** | Inspeção visual das coleções e dos documentos |
| **Testcontainers (MongoDB)** | MongoDB descartável (com replica set) nos testes de integração |
| **Render** | Hospedagem da aplicação (backend + frontend compilado) |
| **RabbitMQ** | Mantido sem alterações para o processamento assíncrono de pagamentos |

## 3. Passo a passo da migração

1. **Dependências e configuração.** Troca de `spring-boot-starter-data-jpa` e do driver
   PostgreSQL por `spring-boot-starter-data-mongodb`. As propriedades `spring.datasource.*`/`spring.jpa.*`
   deram lugar a `spring.mongodb.uri` (no Spring Boot 4 o prefixo de conexão mudou de
   `spring.data.mongodb.*` para `spring.mongodb.*`), `spring.data.mongodb.auto-index-creation=true` e
   `spring.data.mongodb.representation.big-decimal=DECIMAL128`. Foi criado o bean
   `MongoTransactionManager` e o `compose.yaml` passou a subir o MongoDB como replica set.
2. **Entidades → documentos.** As classes `@Entity` viraram `@Document`; as relações JPA
   (`@ManyToOne`, `@OneToMany`, `@MapsId`...) foram substituídas por ids simples ou por
   subdocumentos embutidos. `Venda`, `Troca`, `FigurinhaColada`, `ItemOfertado` e `ItemSolicitado`
   deixaram de ser coleções próprias (seção 5).
3. **Repositórios.** Todos passaram a estender `MongoRepository`. As consultas derivadas foram
   renomeadas para os novos caminhos de campo (ex.: `findByUsuarioCpf` → `findByIdUsuario`), o JPQL
   `AVG` virou uma agregação `$group/$avg` e a `Specification` da busca avançada virou `Criteria`
   no `MongoTemplate`.
4. **Services, mappers e controllers.** Sem *dirty checking* nem *lazy loading*, cada alteração
   passou a ter `save()` explícito, e os documentos relacionados passaram a ser carregados pelos
   services (em lote, com `findAllById`, para evitar N+1). Os ids gerados passaram de `Integer` para
   `String` (ObjectId). As regras que eram triggers foram para a camada de serviço.
5. **Seed** (`database/mongodb/seed.js`) com dados de teste coerentes e
   **verificação de integridade** (`verificar-integridade.js`) com `$lookup`.
6. **Buscas** (`database/mongodb/buscas.js`) — 8 consultas com o SQL equivalente.
7. **Testes de integração** com Testcontainers cobrindo os fluxos críticos.
8. **Frontend** — nenhuma alteração foi necessária: os ids já eram tratados como texto.
9. **Deploy** — MongoDB Atlas + Render (`docs/DEPLOY.md`).

## 4. Mapeamento tabela → coleção

| Coleção | `_id` | Conteúdo | Tabelas de origem | Justificativa (relação com o MER) |
|---|---|---|---|---|
| `usuarios` | cpf | nome, email (índice único), telefone, senha, saldo, avaliacaoMedia, **endereco** (subdocumento) | `Usuario` | O endereço já era um atributo composto da entidade Usuário e é sempre lido junto com ela |
| `figurinhas` | `{codigo, tipo}` | nome, valorDeMercado | `Figurinha` | Catálogo compartilhado por posses, desejos, álbuns e ofertas; embuti-lo duplicaria dados que mudam (valor de mercado) |
| `posses` | ObjectId | cpfUsuario, figurinhaId `{codigo, tipo}`, quantidade; índice único `(cpfUsuario, figurinhaId)` | `Possui_Figurinha` | Relação N:N Usuário–Figurinha com atributo próprio (quantidade), alterada com frequência e referenciada por itens ofertados e propostas |
| `desejos` | `{usuario, codigo, tipo}` | (apenas a chave) | `Deseja_Figurinha` | Relação N:N simples; o `_id` composto mantém a unicidade da antiga PK |
| `albuns` | `{nome, usuario}` | completude, **figurinhasColadas: [{codigo, tipo}]** | `Album` + `Figurinhas_Coladas` | As figurinhas coladas só existem dentro de um álbum (entidade fraca) e são sempre lidas com ele |
| `ofertas` | ObjectId | tipo, status, descricao, dataCriacao, prazoLimite, valorDeMercado, cpfProponente, **valorDaProposta** (VENDA), **itensOfertados[]**, **itensSolicitados[]** (TROCA) | `Oferta` + `Venda` + `Troca` + `Item_Ofertado` + `Item_Solicitado` | A especialização Venda/Troca e os itens (1:N, sempre lidos com a oferta) formam um único documento: elimina 4 joins e torna atômicas as alterações na oferta |
| `concretizacoes` | ObjectId | idOferta (índice único), cpfAceitante, statusPagamento, dataAceite, codigoTransacao, motivoRecusa | `Concretizacao` | Relação 1:1 com Oferta, mas com ciclo de vida próprio (pagamento assíncrono) e referenciada por avaliações |
| `avaliacoes` | `{cpfAvaliador, cpfAvaliado, idConcretizacao}` | nota, comentario, data | `Avaliacao` | Separada para permitir a agregação da média por avaliado e consultas por avaliador/avaliado |
| `propostas_troca` | ObjectId | idOferta, cpfSolicitante, status, dataCriacao, dataResposta, **itens[]** | `Proposta_Troca` + `Item_Proposta_Troca` | A proposta tem ciclo de vida próprio (pendente/aceita/recusada); seus itens só existem dentro dela e ficam embutidos |

**Referências entre coleções.** Foram guardadas como ids simples (`cpfProponente`, `idOferta`,
`figurinhaId`), sem `@DBRef`/`@DocumentReference`. O service carrega o que precisa com o
repositório; isso mantém as consultas previsíveis e iguais às que aparecem nas buscas do mongosh.

**Snapshot nos itens.** `itensOfertados`, `itensSolicitados` e os itens das propostas guardam uma
cópia do código, tipo, nome e valor unitário da figurinha no momento da criação. Assim a leitura de uma
oferta não depende de join, e o valor histórico da negociação não muda se o catálogo for atualizado.

## 5. Mudanças relevantes

- **Especialização Oferta/Venda/Troca → um documento com discriminador `tipo`.** Os triggers
  `trg_validar_tipo_oferta_venda/troca` viraram validações na entidade (`definirValorDaProposta`
  só aceita VENDA; `adicionarItemSolicitado` só aceita TROCA) e nos services de Venda/Troca. A API
  `/api/vendas` e `/api/trocas` continua existindo, operando sobre `ofertas` filtradas por tipo; o id da
  venda/troca é o próprio `idOferta`.
- **`Item_Ofertado`/`Item_Solicitado` → arrays embutidos com snapshot da figurinha.** Cada item recebe
  um id (`ObjectId` em texto) gerado na aplicação, para manter as rotas de item da API.
- **`Figurinhas_Coladas` → array embutido em `albuns`.** A completude é recalculada a cada colagem
  (coladas / total do catálogo × 100) e salva junto com o álbum.
- **`SERIAL` → ObjectId; chaves compostas → `_id` composto.** `Usuario`, `Figurinha`, `Album`,
  `Deseja_Figurinha` e `Avaliacao` mantêm suas chaves naturais como `_id`. A ordem dos campos do
  subdocumento `_id` é sempre a mesma, porque o MongoDB compara subdocumentos campo a campo e em ordem.
- **Triggers e CHECKs → regras na camada de serviço/entidade:**

  | Trigger / constraint antiga | Onde ficou |
  |---|---|
  | `trg_validar_usuario_item_ofertado` | `ItemOfertadoService.validarDonoDaPosse` |
  | `trg_validar_quantidade_item_ofertado` | Construtor e `atualizar` de `ItemOfertado` |
  | `trg_validar_aceitante_concretizacao` | Construtor de `Concretizacao` e `ConcretizacaoService` |
  | `trg_validar_status_oferta_concretizacao` | Construtor de `Concretizacao` e `ConcretizacaoService` |
  | `trg_validar_tipo_oferta_venda` / `_troca` | `Oferta`, `VendaService`, `TrocaService`, `ItemSolicitadoService` |
  | `trg_validar_usuarios_avaliacao` | Construtor de `Avaliacao` e `AvaliacaoService` |
  | `trg_impedir_autoavaliacao` | Construtor de `Avaliacao` |
  | `trg_atualizar_media_avaliacao_usuario` | `AvaliacaoService.atualizarMediaAvaliado` (agregação `$avg` + `save`) |
  | `uq_usuario_email`, `uq_possui_figurinha`, `uq_concretizacao_oferta` | Índices únicos (`@Indexed(unique)`, `@CompoundIndex`) |
  | `uq_item_solicitado_figurinha_oferta` | `Oferta.adicionarItemSolicitado` verifica duplicata no array |
  | `CHECK` (saldo ≥ 0, nota 0–5, completude 0–100, quantidade > 0) | Validações nas entidades |

- **FKs → validação de existência no service, sem cascade.** Antes de gravar uma referência, o
  service carrega o documento referenciado (`Referencias`) e lança `RecursoNaoEncontradoException` se
  ele não existir. Como as FKs antigas eram `RESTRICT`, as exclusões de usuário, figurinha, posse e
  oferta são bloqueadas enquanto houver documentos que as referenciam (ex.: uma posse presente em
  `itensOfertados` de uma oferta `PENDENTE`). O script `verificar-integridade.js` confere todas as
  referências com `$lookup` e também as regras que eram triggers.
- **Transações.** Operações que escrevem em mais de um documento (aceitar oferta, processar pagamento,
  aceitar proposta de troca, avaliar e recalcular a média) rodam em transações multi-documento com
  `MongoTransactionManager`.

## 6. Principais dificuldades

1. **Perda da integridade referencial e dos triggers.** O MongoDB não tem FK, CHECK nem trigger.
   Todas as regras tiveram de ser reimplementadas na aplicação, e foi preciso escrever um script
   próprio para verificar a consistência do banco.
2. **Fim do *dirty checking* do JPA.** Vários métodos `@Transactional` alteravam entidades sem
   chamar `save()`, confiando no Hibernate. O caso mais grave era o `PagamentoConsumer`, que mudava a
   concretização e a oferta sem salvar: no MongoDB o pagamento nunca seria gravado. Cada método de
   escrita foi revisado.
3. **Fim do *lazy loading*.** Mappers que navegavam `oferta.getUsuarioProponente().getNome()` ou
   `item.getPosseFigurinha().getFigurinha()` passaram a receber os documentos já carregados.
4. **Transações exigem replica set.** Com um MongoDB *standalone*, a primeira escrita transacional
   falha com `Transaction numbers are only allowed on a replica set member or mongos`. Foi necessário
   subir o container com `--replSet rs0` e inicializá-lo no healthcheck; nos testes, usar
   `MongoDBContainer.withReplicaSet()`.
5. **`BigDecimal` × `Decimal128`.** Por padrão o Spring Data grava `BigDecimal` como texto, o que
   quebra ordenação, comparação e agregações numéricas. Foi configurado
   `representation.big-decimal=DECIMAL128`.
6. **Renomeação das propriedades no Spring Boot 4.** A URI passou a ser `spring.mongodb.uri`; usar o
   prefixo antigo faria a aplicação ignorar a configuração e tentar `localhost`.
7. **Reescrita das consultas JPQL/Specification.** A busca avançada com joins em quatro tabelas foi
   refeita: filtros sobre o proponente (cidade, nome) são resolvidos antes em `usuarios` e viram um
   `cpfProponente $in [...]`, e o filtro por tipo de figurinha usa o snapshot embutido nos itens.
8. **Nomes de índices.** O seed cria os índices com os mesmos nomes que o Spring gera; caso contrário,
   o `auto-index-creation` falha na inicialização com conflito de nome.

## 7. Estrutura final das coleções (1 documento de exemplo por coleção)

Documentos reais exportados do seed (`database/mongodb/exemplos/`), em EJSON.

### 7.1 `usuarios`

```json
{
  "_id": "12345678909",
  "nome": "Ana Souza",
  "email": "ana@exemplo.com",
  "telefone": "19991110001",
  "saldo": {
    "$numberDecimal": "0.00"
  },
  "avaliacaoMedia": {
    "$numberDecimal": "5.00"
  },
  "endereco": {
    "logradouro": "Rua 3",
    "numero": 120,
    "caixaPostal": "120",
    "cidade": "Rio Claro",
    "cep": "13500000"
  },
  "senha": "{bcrypt}$2a$10$cWUgNYnYl/dtKk6ai6jGX.w5AALqNEbOZcN7rvAJXdQq0nLVsjVmq"
}
```

### 7.2 `figurinhas`

```json
null
```

### 7.3 `posses`

```json
{
  "_id": {
    "$oid": "aa0000000000000000000001"
  },
  "cpfUsuario": "12345678909",
  "figurinhaId": {
    "codigo": "BRA10",
    "tipo": "LEGEND_OURO"
  },
  "quantidade": 2
}
```

### 7.4 `desejos`

```json
{
  "_id": {
    "usuario": "12345678909",
    "codigo": "ARG10",
    "tipo": "LEGEND_OURO"
  }
}
```

### 7.5 `albuns`

```json
{
  "_id": {
    "nome": "Copa 2026",
    "usuario": "12345678909"
  },
  "completude": {
    "$numberDecimal": "2.27"
  },
  "figurinhasColadas": [
    {
      "codigo": "BRA10",
      "tipo": "LEGEND_OURO"
    },
    {
      "codigo": "BRA07",
      "tipo": "LEGEND_PRATA"
    },
    {
      "codigo": "BRA05",
      "tipo": "COMUM"
    },
    {
      "codigo": "ARG04",
      "tipo": "COMUM"
    }
  ]
}
```

### 7.6 `ofertas (VENDA)`

```json
{
  "_id": {
    "$oid": "dd0000000000000000000002"
  },
  "tipo": "VENDA",
  "status": "PENDENTE",
  "descricao": "Lote Argentina: Julián Álvarez x2 + Lautaro.",
  "dataCriacao": {
    "$date": "2026-11-05T14:30:00Z"
  },
  "prazoLimite": {
    "$date": "2027-02-15T23:59:00Z"
  },
  "valorDeMercado": {
    "$numberDecimal": "62.00"
  },
  "cpfProponente": "98765432100",
  "itensOfertados": [
    {
      "idItem": "bb0000000000000000000002",
      "idPosse": "aa0000000000000000000008",
      "figurinha": {
        "codigo": "ARG09",
        "tipo": "LEGEND_BRONZE"
      },
      "nomeFigurinha": "Julián Álvarez",
      "valorUnitario": {
        "$numberDecimal": "25.00"
      },
      "quantidadeOfertada": 2,
      "condicao": "RAZOAVEL",
      "foto": null
    },
    {
      "idItem": "bb0000000000000000000003",
      "idPosse": "aa0000000000000000000009",
      "figurinha": {
        "codigo": "ARG11",
        "tipo": "COMUM"
      },
      "nomeFigurinha": "Lautaro Martínez",
      "valorUnitario": {
        "$numberDecimal": "12.00"
      },
      "quantidadeOfertada": 1,
      "condicao": "EXCELENTE",
      "foto": null
    }
  ],
  "itensSolicitados": [],
  "valorDaProposta": {
    "$numberDecimal": "55.00"
  }
}
```

### 7.7 `ofertas (TROCA)`

```json
{
  "_id": {
    "$oid": "dd0000000000000000000010"
  },
  "tipo": "TROCA",
  "status": "PENDENTE",
  "descricao": "Lamine Yamal por Messi ou Vini Jr.",
  "dataCriacao": {
    "$date": "2026-11-15T13:45:00Z"
  },
  "prazoLimite": {
    "$date": "2027-03-15T23:59:00Z"
  },
  "valorDeMercado": {
    "$numberDecimal": "46.00"
  },
  "cpfProponente": "74185296355",
  "itensOfertados": [
    {
      "idItem": "bb0000000000000000000013",
      "idPosse": "aa0000000000000000000023",
      "figurinha": {
        "codigo": "ESP19",
        "tipo": "LEGEND_PRATA"
      },
      "nomeFigurinha": "Lamine Yamal",
      "valorUnitario": {
        "$numberDecimal": "46.00"
      },
      "quantidadeOfertada": 1,
      "condicao": "EXCELENTE",
      "foto": null
    }
  ],
  "itensSolicitados": [
    {
      "idItemSolicitado": "cc0000000000000000000014",
      "figurinha": {
        "codigo": "ARG10",
        "tipo": "LEGEND_OURO"
      },
      "nomeFigurinha": "Lionel Messi",
      "quantidade": 1
    },
    {
      "idItemSolicitado": "cc0000000000000000000015",
      "figurinha": {
        "codigo": "BRA07",
        "tipo": "LEGEND_PRATA"
      },
      "nomeFigurinha": "Vinícius Júnior",
      "quantidade": 1
    }
  ]
}
```

### 7.8 `concretizacoes`

```json
{
  "_id": {
    "$oid": "ff0000000000000000000004"
  },
  "idOferta": "dd0000000000000000000004",
  "cpfAceitante": "32165498791",
  "statusPagamento": "PAGO",
  "dataAceite": {
    "$date": "2026-03-05T17:40:00Z"
  },
  "codigoTransacao": "FAKE-seed-0004"
}
```

### 7.9 `avaliacoes`

```json
{
  "_id": {
    "cpfAvaliador": "32165498791",
    "cpfAvaliado": "12345678909",
    "idConcretizacao": "ff0000000000000000000004"
  },
  "nota": {
    "$numberDecimal": "5.0"
  },
  "comentario": "Chegou rápido e bem embalado.",
  "data": {
    "$date": "2026-03-09T10:00:00Z"
  }
}
```

### 7.10 `propostas_troca`

```json
{
  "_id": {
    "$oid": "ee0000000000000000000001"
  },
  "idOferta": "dd0000000000000000000011",
  "cpfSolicitante": "45612378955",
  "status": "ACEITA",
  "dataCriacao": {
    "$date": "2026-05-12T15:00:00Z"
  },
  "dataResposta": {
    "$date": "2026-05-15T18:10:00Z"
  },
  "itens": [
    {
      "idItemProposta": "bb0000000000000000000020",
      "idPosse": "aa0000000000000000000014",
      "figurinha": {
        "codigo": "ESP08",
        "tipo": "LEGEND_BRONZE"
      },
      "nomeFigurinha": "Pedri",
      "valorUnitario": {
        "$numberDecimal": "22.00"
      },
      "quantidade": 1,
      "condicao": "EXCELENTE",
      "foto": null
    }
  ]
}
```


## 8. Buscas

As 8 buscas estão em `database/mongodb/buscas.js` e os resultados completos sobre o seed em
`database/mongodb/resultados/busca-N.json`.

### 8.1 Ofertas pendentes de venda, da mais barata para a mais cara, com nome, cidade e avaliação do vendedor.

**SQL equivalente (modelo antigo):**

```sql
SELECT o.id_oferta, o.descricao, v.valor_da_proposta, o.valor_de_mercado,
       u.nome AS vendedor, u.cidade, u.avaliacao_media
FROM Oferta o
JOIN Venda v   ON v.id_oferta = o.id_oferta
JOIN Usuario u ON u.cpf = o.usuario_proponente
WHERE o.tipo = 'VENDA' AND o.status = 'PENDENTE'
ORDER BY v.valor_da_proposta ASC;
```

**Consulta MongoDB** (`db.ofertas.aggregate(pipeline)`):

```js
{
  titulo: "Ofertas pendentes de venda, da mais barata para a mais cara",
  colecao: "ofertas",
  pipeline: [
    { $match: { tipo: "VENDA", status: "PENDENTE" } },
    { $lookup: { from: "usuarios", localField: "cpfProponente", foreignField: "_id", as: "vendedor" } },
    { $unwind: "$vendedor" },
    { $sort: { valorDaProposta: 1 } },
    { $project: {
        _id: 0,
        idOferta: { $toString: "$_id" },
        descricao: 1,
        valorDaProposta: 1,
        valorDeMercado: 1,
        vendedor: "$vendedor.nome",
        cidade: "$vendedor.endereco.cidade",
        avaliacaoVendedor: "$vendedor.avaliacaoMedia"
    } }
  ]
}
```

Resultado (4 documento(s), primeiros 3):

```json
[
  {
    "descricao": "Lote Argentina: Julián Álvarez x2 + Lautaro.",
    "valorDeMercado": {
      "$numberDecimal": "62.00"
    },
    "valorDaProposta": {
      "$numberDecimal": "55.00"
    },
    "idOferta": "dd0000000000000000000002",
    "vendedor": "Bruno Lima",
    "cidade": "São Paulo",
    "avaliacaoVendedor": {
      "$numberDecimal": "5.00"
    }
  },
  {
    "descricao": "Neymar Legend Ouro, nunca colada.",
    "valorDeMercado": {
      "$numberDecimal": "65.00"
    },
    "valorDaProposta": {
      "$numberDecimal": "70.00"
    },
    "idOferta": "dd0000000000000000000001",
    "vendedor": "Ana Souza",
    "cidade": "Rio Claro",
    "avaliacaoVendedor": {
      "$numberDecimal": "5.00"
    }
  },
  {
    "descricao": "Cristiano Ronaldo Legend Ouro.",
    "valorDeMercado": {
      "$numberDecimal": "85.00"
    },
    "valorDaProposta": {
      "$numberDecimal": "95.00"
    },
    "idOferta": "dd0000000000000000000003",
    "vendedor": "Carla Mendes",
    "cidade": "Campinas",
    "avaliacaoVendedor": {
      "$numberDecimal": "3.75"
    }
  }
]
```

### 8.2 Inventário de um usuário com nome e valor de cada figurinha, e o valor total do inventário.

**SQL equivalente (modelo antigo):**

```sql
SELECT f.codigo, f.tipo, f.nome, p.quantidade, f.valor_de_mercado,
       p.quantidade * f.valor_de_mercado AS subtotal,
       SUM(p.quantidade * f.valor_de_mercado) OVER () AS valor_total
FROM Possui_Figurinha p
JOIN Figurinha f ON f.codigo = p.codigo_da_figurinha
                AND f.tipo   = p.tipo_da_figurinha
WHERE p.usuario = '12345678909';
```

**Consulta MongoDB** (`db.posses.aggregate(pipeline)`):

```js
{
  titulo: "Inventário de um usuário com valor total",
  colecao: "posses",
  pipeline: [
    { $match: { cpfUsuario: CPF_INVENTARIO } },
    // $lookup pelo _id composto {codigo, tipo} da figurinha
    { $lookup: { from: "figurinhas", localField: "figurinhaId", foreignField: "_id", as: "figurinha" } },
    { $unwind: "$figurinha" },
    { $project: {
        codigo: "$figurinhaId.codigo",
        tipo: "$figurinhaId.tipo",
        nome: "$figurinha.nome",
        quantidade: 1,
        valorUnitario: "$figurinha.valorDeMercado",
        subtotal: { $multiply: ["$quantidade", "$figurinha.valorDeMercado"] }
    } },
    { $group: {
        _id: CPF_INVENTARIO,
        totalFigurinhas: { $sum: "$quantidade" },
        valorTotal: { $sum: "$subtotal" },
        itens: { $push: { codigo: "$codigo", tipo: "$tipo", nome: "$nome",
                          quantidade: "$quantidade", valorUnitario: "$valorUnitario", subtotal: "$subtotal" } }
    } },
    { $lookup: { from: "usuarios", localField: "_id", foreignField: "_id", as: "usuario" } },
    { $project: { _id: 0, cpf: "$_id", usuario: { $first: "$usuario.nome" }, totalFigurinhas: 1, valorTotal: 1, itens: 1 } }
  ]
}
```

Resultado (1 documento; 3 item(ns) do inventário omitido(s)):

```json
[
  {
    "totalFigurinhas": 11,
    "valorTotal": {
      "$numberDecimal": "254.00"
    },
    "itens": [
      {
        "codigo": "ARG04",
        "tipo": "COMUM",
        "nome": "Enzo Fernández",
        "quantidade": 2,
        "valorUnitario": {
          "$numberDecimal": "9.00"
        },
        "subtotal": {
          "$numberDecimal": "18.00"
        }
      },
      {
        "codigo": "BRA05",
        "tipo": "COMUM",
        "nome": "Rodrygo",
        "quantidade": 3,
        "valorUnitario": {
          "$numberDecimal": "12.00"
        },
        "subtotal": {
          "$numberDecimal": "36.00"
        }
      },
      {
        "codigo": "BRA07",
        "tipo": "LEGEND_PRATA",
        "nome": "Vinícius Júnior",
        "quantidade": 1,
        "valorUnitario": {
          "$numberDecimal": "42.00"
        },
        "subtotal": {
          "$numberDecimal": "42.00"
        }
      }
    ],
    "cpf": "12345678909",
    "usuario": "Ana Souza"
  }
]
```

### 8.3 Figurinhas mais desejadas: top 10 por número de usuários que as desejam.

**SQL equivalente (modelo antigo):**

```sql
SELECT f.codigo, f.tipo, f.nome, COUNT(*) AS interessados
FROM Deseja_Figurinha d
JOIN Figurinha f ON f.codigo = d.codigo_da_figurinha AND f.tipo = d.tipo_da_figurinha
GROUP BY f.codigo, f.tipo, f.nome
ORDER BY interessados DESC, f.codigo
LIMIT 10;
```

**Consulta MongoDB** (`db.desejos.aggregate(pipeline)`):

```js
{
  titulo: "Top 10 figurinhas mais desejadas",
  colecao: "desejos",
  pipeline: [
    { $group: { _id: { codigo: "$_id.codigo", tipo: "$_id.tipo" }, interessados: { $sum: 1 } } },
    { $sort: { interessados: -1, "_id.codigo": 1 } },
    { $limit: 10 },
    { $lookup: { from: "figurinhas", localField: "_id", foreignField: "_id", as: "figurinha" } },
    { $project: { _id: 0, codigo: "$_id.codigo", tipo: "$_id.tipo",
                  nome: { $first: "$figurinha.nome" }, interessados: 1 } }
  ]
}
```

Resultado (10 documento(s), primeiros 3):

```json
[
  {
    "interessados": 3,
    "codigo": "BRA10",
    "tipo": "LEGEND_OURO",
    "nome": "Neymar Júnior"
  },
  {
    "interessados": 2,
    "codigo": "ARG10",
    "tipo": "LEGEND_OURO",
    "nome": "Lionel Messi"
  },
  {
    "interessados": 2,
    "codigo": "ENG10",
    "tipo": "LEGEND_PRATA",
    "nome": "Jude Bellingham"
  }
]
```

### 8.4 Matches de troca: usuário A deseja a figurinha X e o usuário B possui X repetida (quantidade > 1).

**SQL equivalente (modelo antigo):**

```sql
SELECT d.usuario AS interessado, p.usuario AS dono,
       d.codigo_da_figurinha, d.tipo_da_figurinha, p.quantidade
FROM Deseja_Figurinha d
JOIN Possui_Figurinha p ON p.codigo_da_figurinha = d.codigo_da_figurinha
                       AND p.tipo_da_figurinha   = d.tipo_da_figurinha
WHERE p.quantidade > 1 AND p.usuario <> d.usuario
ORDER BY d.codigo_da_figurinha;
```

**Consulta MongoDB** (`db.desejos.aggregate(pipeline)`):

```js
{
  titulo: "Matches de troca (A deseja X, B tem X repetida)",
  colecao: "desejos",
  pipeline: [
    { $lookup: {
        from: "posses",
        let: { usuario: "$_id.usuario", codigo: "$_id.codigo", tipo: "$_id.tipo" },
        pipeline: [
          { $match: { $expr: { $and: [
              { $eq: ["$figurinhaId.codigo", "$$codigo"] },
              { $eq: ["$figurinhaId.tipo", "$$tipo"] },
              { $gt: ["$quantidade", 1] },
              { $ne: ["$cpfUsuario", "$$usuario"] }
          ] } } },
          { $project: { _id: 0, cpfUsuario: 1, quantidade: 1 } }
        ],
        as: "donos"
    } },
    { $unwind: "$donos" },
    { $lookup: { from: "usuarios", localField: "_id.usuario", foreignField: "_id", as: "a" } },
    { $lookup: { from: "usuarios", localField: "donos.cpfUsuario", foreignField: "_id", as: "b" } },
    { $project: { _id: 0,
        figurinha: { codigo: "$_id.codigo", tipo: "$_id.tipo" },
        interessado: { $first: "$a.nome" },
        dono: { $first: "$b.nome" },
        quantidadeDoDono: "$donos.quantidade" } },
    { $sort: { "figurinha.codigo": 1, interessado: 1 } }
  ]
}
```

Resultado (13 documento(s), primeiros 3):

```json
[
  {
    "figurinha": {
      "codigo": "ARG09",
      "tipo": "LEGEND_BRONZE"
    },
    "interessado": "Carla Mendes",
    "dono": "Bruno Lima",
    "quantidadeDoDono": 3
  },
  {
    "figurinha": {
      "codigo": "BRA10",
      "tipo": "LEGEND_OURO"
    },
    "interessado": "Bruno Lima",
    "dono": "Ana Souza",
    "quantidadeDoDono": 2
  },
  {
    "figurinha": {
      "codigo": "BRA10",
      "tipo": "LEGEND_OURO"
    },
    "interessado": "Diego Rocha",
    "dono": "Ana Souza",
    "quantidadeDoDono": 2
  }
]
```

### 8.5 Ranking de álbuns por completude, com o nome do dono e a quantidade de figurinhas coladas.

**SQL equivalente (modelo antigo):**

```sql
SELECT a.nome AS album, u.nome AS dono, a.completude,
       (SELECT COUNT(*) FROM Figurinhas_Coladas fc
         WHERE fc.nome_do_album = a.nome AND fc.usuario = a.usuario) AS coladas
FROM Album a
JOIN Usuario u ON u.cpf = a.usuario
ORDER BY a.completude DESC;
```

**Consulta MongoDB** (`db.albuns.aggregate(pipeline)`):

```js
{
  titulo: "Ranking de álbuns por completude",
  colecao: "albuns",
  pipeline: [
    { $sort: { completude: -1, "_id.nome": 1 } },
    { $lookup: { from: "usuarios", localField: "_id.usuario", foreignField: "_id", as: "dono" } },
    { $project: { _id: 0, album: "$_id.nome", dono: { $first: "$dono.nome" },
                  completude: 1, coladas: { $size: "$figurinhasColadas" } } }
  ]
}
```

Resultado (9 documento(s), primeiros 3):

```json
[
  {
    "completude": {
      "$numberDecimal": "3.98"
    },
    "album": "Copa 2026",
    "dono": "Elisa Martins",
    "coladas": 7
  },
  {
    "completude": {
      "$numberDecimal": "2.84"
    },
    "album": "Copa 2026",
    "dono": "Carla Mendes",
    "coladas": 5
  },
  {
    "completude": {
      "$numberDecimal": "2.27"
    },
    "album": "Copa 2026",
    "dono": "Ana Souza",
    "coladas": 4
  }
]
```

### 8.6 Média e quantidade de avaliações por usuário (só quem tem >= 1), comparando com o valor gravado em usuarios.avaliacaoMedia.

**SQL equivalente (modelo antigo):**

```sql
SELECT u.cpf, u.nome, COUNT(a.*) AS qtd_avaliacoes,
       ROUND(AVG(a.nota), 2) AS media_calculada, u.avaliacao_media
FROM Avaliacao a
JOIN Usuario u ON u.cpf = a.usuario_avaliado
GROUP BY u.cpf, u.nome, u.avaliacao_media
HAVING COUNT(*) >= 1
ORDER BY media_calculada DESC;
```

**Consulta MongoDB** (`db.avaliacoes.aggregate(pipeline)`):

```js
{
  titulo: "Média e quantidade de avaliações por usuário",
  colecao: "avaliacoes",
  pipeline: [
    { $group: { _id: "$_id.cpfAvaliado", quantidade: { $sum: 1 }, media: { $avg: "$nota" } } },
    { $match: { quantidade: { $gte: 1 } } },
    { $lookup: { from: "usuarios", localField: "_id", foreignField: "_id", as: "u" } },
    { $unwind: "$u" },
    { $project: { _id: 0, cpf: "$_id", nome: "$u.nome", quantidade: 1,
                  mediaCalculada: { $round: ["$media", 2] },
                  avaliacaoMediaGravada: "$u.avaliacaoMedia",
                  confere: { $eq: [{ $round: ["$media", 2] }, "$u.avaliacaoMedia"] } } },
    { $sort: { mediaCalculada: -1, nome: 1 } }
  ]
}
```

Resultado (6 documento(s), primeiros 3):

```json
[
  {
    "quantidade": 1,
    "cpf": "12345678909",
    "nome": "Ana Souza",
    "mediaCalculada": {
      "$numberDecimal": "5.00"
    },
    "avaliacaoMediaGravada": {
      "$numberDecimal": "5.00"
    },
    "confere": true
  },
  {
    "quantidade": 1,
    "cpf": "98765432100",
    "nome": "Bruno Lima",
    "mediaCalculada": {
      "$numberDecimal": "5.00"
    },
    "avaliacaoMediaGravada": {
      "$numberDecimal": "5.00"
    },
    "confere": true
  },
  {
    "quantidade": 1,
    "cpf": "32165498791",
    "nome": "Diego Rocha",
    "mediaCalculada": {
      "$numberDecimal": "4.50"
    },
    "avaliacaoMediaGravada": {
      "$numberDecimal": "4.50"
    },
    "confere": true
  }
]
```

### 8.7 Total negociado por mês: soma do valorDaProposta das vendas com pagamento PAGO, agrupada pelo mês do aceite.

**SQL equivalente (modelo antigo):**

```sql
SELECT TO_CHAR(c.data_do_aceite, 'YYYY-MM') AS mes,
       COUNT(*) AS vendas, SUM(v.valor_da_proposta) AS total
FROM Concretizacao c
JOIN Oferta o ON o.id_oferta = c.id_oferta
JOIN Venda  v ON v.id_oferta = o.id_oferta
WHERE c.status_do_pagamento = 'PAGO' AND o.tipo = 'VENDA'
GROUP BY mes
ORDER BY mes;
```

**Consulta MongoDB** (`db.concretizacoes.aggregate(pipeline)`):

```js
{
  titulo: "Total negociado por mês (vendas pagas)",
  colecao: "concretizacoes",
  pipeline: [
    { $match: { statusPagamento: "PAGO" } },
    // idOferta é guardado como string: converte para ObjectId no join
    { $lookup: {
        from: "ofertas",
        let: { idOferta: { $toObjectId: "$idOferta" } },
        pipeline: [{ $match: { $expr: { $eq: ["$_id", "$$idOferta"] } } }],
        as: "oferta"
    } },
    { $unwind: "$oferta" },
    { $match: { "oferta.tipo": "VENDA" } },
    { $group: {
        _id: { $dateToString: { format: "%Y-%m", date: "$dataAceite" } },
        vendas: { $sum: 1 },
        total: { $sum: "$oferta.valorDaProposta" }
    } },
    { $sort: { _id: 1 } },
    { $project: { _id: 0, mes: "$_id", vendas: 1, total: 1 } }
  ]
}
```

Resultado (2 documento(s)):

```json
[
  {
    "vendas": 1,
    "total": {
      "$numberDecimal": "22.00"
    },
    "mes": "2026-03"
  },
  {
    "vendas": 2,
    "total": {
      "$numberDecimal": "50.00"
    },
    "mes": "2026-04"
  }
]
```

### 8.8 Ofertas de troca que pedem uma figurinha específica (BRA10 Legend Ouro) e quantas figurinhas cada uma oferece.

**SQL equivalente (modelo antigo):**

```sql
SELECT o.id_oferta, o.descricao, o.status,
       (SELECT COUNT(*) FROM Item_Ofertado io WHERE io.id_oferta = o.id_oferta) AS itens,
       (SELECT COALESCE(SUM(io.quantidade_ofertada), 0)
          FROM Item_Ofertado io WHERE io.id_oferta = o.id_oferta) AS figurinhas_oferecidas
FROM Oferta o
JOIN Troca t ON t.id_oferta = o.id_oferta
WHERE EXISTS (SELECT 1 FROM Item_Solicitado s
               WHERE s.id_oferta = o.id_oferta
                 AND s.codigo_da_figurinha = 'BRA10'
                 AND s.tipo_da_figurinha = 'LEGEND_OURO');
```

**Consulta MongoDB** (`db.ofertas.aggregate(pipeline)`):

```js
{
  titulo: "Trocas que pedem BRA10 (Legend Ouro) e quantas figurinhas oferecem",
  colecao: "ofertas",
  pipeline: [
    { $match: { tipo: "TROCA",
                itensSolicitados: { $elemMatch: { "figurinha.codigo": FIGURINHA_PROCURADA.codigo,
                                                  "figurinha.tipo": FIGURINHA_PROCURADA.tipo } } } },
    { $lookup: { from: "usuarios", localField: "cpfProponente", foreignField: "_id", as: "u" } },
    { $project: { _id: 0, idOferta: { $toString: "$_id" }, descricao: 1, status: 1,
                  proponente: { $first: "$u.nome" },
                  itensOfertados: { $size: "$itensOfertados" },
                  figurinhasOferecidas: { $sum: "$itensOfertados.quantidadeOfertada" },
                  oferece: "$itensOfertados.nomeFigurinha" } }
  ]
}
```

Resultado (1 documento(s)):

```json
[
  {
    "status": "PENDENTE",
    "descricao": "Troco Bellingham por Neymar.",
    "idOferta": "dd0000000000000000000009",
    "proponente": "Diego Rocha",
    "itensOfertados": 1,
    "figurinhasOferecidas": 1,
    "oferece": [
      "Jude Bellingham"
    ]
  }
]
```


## 9. Links

- **Repositório no GitHub:** <https://github.com/LucasMRizzi/marketplace_figurinhas_wc26>
- **Aplicação hospedada (Render):** `<PREENCHER COM A URL DO RENDER>`
