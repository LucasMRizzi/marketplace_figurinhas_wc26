/*
 * Buscas em MongoDB sobre o domínio do marketplace de figurinhas.
 *
 * Cada busca traz o enunciado, o SQL equivalente no modelo relacional antigo
 * (database/postgres-legado) e a consulta MongoDB (aggregation pipeline).
 *
 * Uso:
 *   mongosh "$MONGODB_URI" database/mongodb/buscas.js            # roda as 8 buscas
 *   docker exec marketplace-mongo mongosh --quiet marketplaceFigurinhas /seed/buscas.js
 *
 *   Para imprimir apenas uma busca em JSON (usado para gerar resultados/busca-N.json):
 *   mongosh ... --eval "const BUSCA = 3" database/mongodb/buscas.js
 */

const CPF_INVENTARIO = "12345678909";             // Ana Souza
const FIGURINHA_PROCURADA = { codigo: "BRA10", tipo: "LEGEND_OURO" };

const BUSCAS = [

  /* -------------------------------------------------------------------------
   * 1) Ofertas pendentes de venda, da mais barata para a mais cara,
   *    com nome, cidade e avaliação do vendedor.
   *
   * SQL equivalente:
   *   SELECT o.id_oferta, o.descricao, v.valor_da_proposta, o.valor_de_mercado,
   *          u.nome AS vendedor, u.cidade, u.avaliacao_media
   *   FROM Oferta o
   *   JOIN Venda v   ON v.id_oferta = o.id_oferta
   *   JOIN Usuario u ON u.cpf = o.usuario_proponente
   *   WHERE o.tipo = 'VENDA' AND o.status = 'PENDENTE'
   *   ORDER BY v.valor_da_proposta ASC;
   * ------------------------------------------------------------------------- */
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
  },

  /* -------------------------------------------------------------------------
   * 2) Inventário de um usuário com nome e valor de cada figurinha,
   *    e o valor total do inventário.
   *
   * SQL equivalente:
   *   SELECT f.codigo, f.tipo, f.nome, p.quantidade, f.valor_de_mercado,
   *          p.quantidade * f.valor_de_mercado AS subtotal,
   *          SUM(p.quantidade * f.valor_de_mercado) OVER () AS valor_total
   *   FROM Possui_Figurinha p
   *   JOIN Figurinha f ON f.codigo = p.codigo_da_figurinha
   *                   AND f.tipo   = p.tipo_da_figurinha
   *   WHERE p.usuario = '12345678909';
   * ------------------------------------------------------------------------- */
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
  },

  /* -------------------------------------------------------------------------
   * 3) Figurinhas mais desejadas: top 10 por número de usuários que as desejam.
   *
   * SQL equivalente:
   *   SELECT f.codigo, f.tipo, f.nome, COUNT(*) AS interessados
   *   FROM Deseja_Figurinha d
   *   JOIN Figurinha f ON f.codigo = d.codigo_da_figurinha AND f.tipo = d.tipo_da_figurinha
   *   GROUP BY f.codigo, f.tipo, f.nome
   *   ORDER BY interessados DESC, f.codigo
   *   LIMIT 10;
   * ------------------------------------------------------------------------- */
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
  },

  /* -------------------------------------------------------------------------
   * 4) Matches de troca: usuário A deseja a figurinha X e o usuário B
   *    possui X repetida (quantidade > 1).
   *
   * SQL equivalente:
   *   SELECT d.usuario AS interessado, p.usuario AS dono,
   *          d.codigo_da_figurinha, d.tipo_da_figurinha, p.quantidade
   *   FROM Deseja_Figurinha d
   *   JOIN Possui_Figurinha p ON p.codigo_da_figurinha = d.codigo_da_figurinha
   *                          AND p.tipo_da_figurinha   = d.tipo_da_figurinha
   *   WHERE p.quantidade > 1 AND p.usuario <> d.usuario
   *   ORDER BY d.codigo_da_figurinha;
   * ------------------------------------------------------------------------- */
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
  },

  /* -------------------------------------------------------------------------
   * 5) Ranking de álbuns por completude, com o nome do dono
   *    e a quantidade de figurinhas coladas.
   *
   * SQL equivalente:
   *   SELECT a.nome AS album, u.nome AS dono, a.completude,
   *          (SELECT COUNT(*) FROM Figurinhas_Coladas fc
   *            WHERE fc.nome_do_album = a.nome AND fc.usuario = a.usuario) AS coladas
   *   FROM Album a
   *   JOIN Usuario u ON u.cpf = a.usuario
   *   ORDER BY a.completude DESC;
   * ------------------------------------------------------------------------- */
  {
    titulo: "Ranking de álbuns por completude",
    colecao: "albuns",
    pipeline: [
      { $sort: { completude: -1, "_id.nome": 1 } },
      { $lookup: { from: "usuarios", localField: "_id.usuario", foreignField: "_id", as: "dono" } },
      { $project: { _id: 0, album: "$_id.nome", dono: { $first: "$dono.nome" },
                    completude: 1, coladas: { $size: "$figurinhasColadas" } } }
    ]
  },

  /* -------------------------------------------------------------------------
   * 6) Média e quantidade de avaliações por usuário (só quem tem >= 1),
   *    comparando com o valor gravado em usuarios.avaliacaoMedia.
   *
   * SQL equivalente:
   *   SELECT u.cpf, u.nome, COUNT(a.*) AS qtd_avaliacoes,
   *          ROUND(AVG(a.nota), 2) AS media_calculada, u.avaliacao_media
   *   FROM Avaliacao a
   *   JOIN Usuario u ON u.cpf = a.usuario_avaliado
   *   GROUP BY u.cpf, u.nome, u.avaliacao_media
   *   HAVING COUNT(*) >= 1
   *   ORDER BY media_calculada DESC;
   * ------------------------------------------------------------------------- */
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
  },

  /* -------------------------------------------------------------------------
   * 7) Total negociado por mês: soma do valorDaProposta das vendas com
   *    pagamento PAGO, agrupada pelo mês do aceite.
   *
   * SQL equivalente:
   *   SELECT TO_CHAR(c.data_do_aceite, 'YYYY-MM') AS mes,
   *          COUNT(*) AS vendas, SUM(v.valor_da_proposta) AS total
   *   FROM Concretizacao c
   *   JOIN Oferta o ON o.id_oferta = c.id_oferta
   *   JOIN Venda  v ON v.id_oferta = o.id_oferta
   *   WHERE c.status_do_pagamento = 'PAGO' AND o.tipo = 'VENDA'
   *   GROUP BY mes
   *   ORDER BY mes;
   * ------------------------------------------------------------------------- */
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
  },

  /* -------------------------------------------------------------------------
   * 8) Ofertas de troca que pedem uma figurinha específica (BRA10 Legend Ouro)
   *    e quantas figurinhas cada uma oferece.
   *
   * SQL equivalente:
   *   SELECT o.id_oferta, o.descricao, o.status,
   *          (SELECT COUNT(*) FROM Item_Ofertado io WHERE io.id_oferta = o.id_oferta) AS itens,
   *          (SELECT COALESCE(SUM(io.quantidade_ofertada), 0)
   *             FROM Item_Ofertado io WHERE io.id_oferta = o.id_oferta) AS figurinhas_oferecidas
   *   FROM Oferta o
   *   JOIN Troca t ON t.id_oferta = o.id_oferta
   *   WHERE EXISTS (SELECT 1 FROM Item_Solicitado s
   *                  WHERE s.id_oferta = o.id_oferta
   *                    AND s.codigo_da_figurinha = 'BRA10'
   *                    AND s.tipo_da_figurinha = 'LEGEND_OURO');
   * ------------------------------------------------------------------------- */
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
];

/* ========================================================================= */

if (typeof BUSCA !== "undefined") {
  // Modo "uma busca": imprime somente o resultado em JSON (EJSON relaxed).
  const b = BUSCAS[BUSCA - 1];
  print(EJSON.stringify(db[b.colecao].aggregate(b.pipeline).toArray(), null, 2, { relaxed: true }));
} else {
  let vazias = 0;
  BUSCAS.forEach((b, i) => {
    const resultado = db[b.colecao].aggregate(b.pipeline).toArray();
    if (resultado.length === 0) vazias++;
    print("\n=== Busca " + (i + 1) + ": " + b.titulo + " (" + resultado.length + " documento(s)) ===");
    printjson(resultado);
  });
  print("\n" + (vazias === 0 ? "Todas as buscas retornaram resultados." : vazias + " busca(s) sem resultado."));
}
