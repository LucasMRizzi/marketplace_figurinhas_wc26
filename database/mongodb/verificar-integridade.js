/*
 * Verificação de integridade referencial do banco MongoDB.
 *
 * O MongoDB não tem chaves estrangeiras: este script substitui a garantia que as
 * FKs (fk_*) davam no PostgreSQL. Para cada referência entre coleções, faz um
 * $lookup e procura os documentos cujo array de resultado ficou vazio
 * (referência quebrada). Também confere as regras que eram triggers/CHECKs.
 *
 * Uso:
 *   mongosh "$MONGODB_URI" database/mongodb/verificar-integridade.js
 *   docker exec marketplace-mongo mongosh --quiet marketplaceFigurinhas /seed/verificar-integridade.js
 */

let falhas = 0;

function verificar(descricao, colecao, pipeline) {
  const problemas = db[colecao].aggregate(pipeline).toArray();
  const ok = problemas.length === 0;
  if (!ok) falhas += problemas.length;
  print((ok ? "[OK]    " : "[FALHA] ") + descricao + (ok ? "" : " -> " + problemas.length + " problema(s)"));
  problemas.slice(0, 5).forEach((p) => print("          " + JSON.stringify(p)));
}

// Referência simples: campo local -> _id da coleção estrangeira.
function referencia(colecao, campo, estrangeira, campoEstrangeiro, conversao) {
  const local = conversao === "objectId" ? { $toObjectId: "$" + campo } : "$" + campo;
  verificar(colecao + "." + campo + " -> " + estrangeira + "." + (campoEstrangeiro || "_id"), colecao, [
    { $match: { [campo]: { $ne: null } } },
    { $lookup: {
        from: estrangeira,
        let: { ref: local },
        pipeline: [{ $match: { $expr: { $eq: ["$" + (campoEstrangeiro || "_id"), "$$ref"] } } }, { $limit: 1 }],
        as: "alvo" } },
    { $match: { alvo: { $size: 0 } } },
    { $project: { _id: 1, ref: "$" + campo } }
  ]);
}

// Referência dentro de array embutido.
function referenciaEmArray(colecao, array, campo, estrangeira, conversao) {
  const caminho = "$" + array + (campo ? "." + campo : "");
  const local = conversao === "objectId" ? { $toObjectId: caminho } : caminho;
  verificar(colecao + "." + array + "[]" + (campo ? "." + campo : "") + " -> " + estrangeira + "._id", colecao, [
    { $unwind: "$" + array },
    { $lookup: {
        from: estrangeira,
        let: { ref: local },
        pipeline: [{ $match: { $expr: { $eq: ["$_id", "$$ref"] } } }, { $limit: 1 }],
        as: "alvo" } },
    { $match: { alvo: { $size: 0 } } },
    { $project: { _id: 1, ref: caminho } }
  ]);
}

print("=== Referências (antigas FKs) ===");
referencia("posses", "cpfUsuario", "usuarios");
referencia("posses", "figurinhaId", "figurinhas");
referencia("albuns", "_id.usuario", "usuarios");
referenciaEmArray("albuns", "figurinhasColadas", "", "figurinhas");
referencia("desejos", "_id.usuario", "usuarios");
verificar("desejos {codigo,tipo} -> figurinhas._id", "desejos", [
  { $lookup: { from: "figurinhas", let: { c: "$_id.codigo", t: "$_id.tipo" },
      pipeline: [{ $match: { $expr: { $and: [{ $eq: ["$_id.codigo", "$$c"] }, { $eq: ["$_id.tipo", "$$t"] }] } } }],
      as: "alvo" } },
  { $match: { alvo: { $size: 0 } } }, { $project: { _id: 1 } }
]);
referencia("ofertas", "cpfProponente", "usuarios");
referenciaEmArray("ofertas", "itensOfertados", "idPosse", "posses", "objectId");
referenciaEmArray("ofertas", "itensOfertados", "figurinha", "figurinhas");
referenciaEmArray("ofertas", "itensSolicitados", "figurinha", "figurinhas");
referencia("concretizacoes", "idOferta", "ofertas", "_id", "objectId");
referencia("concretizacoes", "cpfAceitante", "usuarios");
referencia("avaliacoes", "_id.cpfAvaliador", "usuarios");
referencia("avaliacoes", "_id.cpfAvaliado", "usuarios");
referencia("avaliacoes", "_id.idConcretizacao", "concretizacoes", "_id", "objectId");
referencia("propostas_troca", "idOferta", "ofertas", "_id", "objectId");
referencia("propostas_troca", "cpfSolicitante", "usuarios");
referenciaEmArray("propostas_troca", "itens", "idPosse", "posses", "objectId");

print("");
print("=== Regras que eram triggers / CHECKs ===");

// trg_validar_usuario_item_ofertado: a posse do item pertence ao proponente.
verificar("item ofertado usa posse do proponente", "ofertas", [
  { $unwind: "$itensOfertados" },
  { $lookup: { from: "posses", let: { p: { $toObjectId: "$itensOfertados.idPosse" } },
      pipeline: [{ $match: { $expr: { $eq: ["$_id", "$$p"] } } }], as: "posse" } },
  { $unwind: "$posse" },
  { $match: { $expr: { $ne: ["$posse.cpfUsuario", "$cpfProponente"] } } },
  { $project: { _id: 1, idItem: "$itensOfertados.idItem" } }
]);

// trg_validar_quantidade_item_ofertado (só ofertas pendentes, que ainda reservam a posse).
verificar("quantidade ofertada <= quantidade possuída (ofertas pendentes)", "ofertas", [
  { $match: { status: "PENDENTE" } },
  { $unwind: "$itensOfertados" },
  { $lookup: { from: "posses", let: { p: { $toObjectId: "$itensOfertados.idPosse" } },
      pipeline: [{ $match: { $expr: { $eq: ["$_id", "$$p"] } } }], as: "posse" } },
  { $unwind: "$posse" },
  { $match: { $expr: { $gt: ["$itensOfertados.quantidadeOfertada", "$posse.quantidade"] } } },
  { $project: { _id: 1, idItem: "$itensOfertados.idItem" } }
]);

// trg_validar_tipo_oferta_venda / troca: discriminador consistente.
verificar("VENDA tem valorDaProposta e não tem itensSolicitados", "ofertas", [
  { $match: { tipo: "VENDA", $or: [{ valorDaProposta: null }, { "itensSolicitados.0": { $exists: true } }] } },
  { $project: { _id: 1 } }
]);
verificar("TROCA não tem valorDaProposta e tem itensSolicitados", "ofertas", [
  { $match: { tipo: "TROCA", $or: [{ valorDaProposta: { $ne: null } }, { "itensSolicitados.0": { $exists: false } }] } },
  { $project: { _id: 1 } }
]);

// trg_validar_aceitante_concretizacao: aceitante != proponente.
verificar("aceitante diferente do proponente", "concretizacoes", [
  { $lookup: { from: "ofertas", let: { o: { $toObjectId: "$idOferta" } },
      pipeline: [{ $match: { $expr: { $eq: ["$_id", "$$o"] } } }], as: "oferta" } },
  { $unwind: "$oferta" },
  { $match: { $expr: { $eq: ["$cpfAceitante", "$oferta.cpfProponente"] } } },
  { $project: { _id: 1 } }
]);

// Oferta CONCRETIZADA precisa ter concretização PAGO.
verificar("oferta CONCRETIZADA possui concretização PAGO", "ofertas", [
  { $match: { status: "CONCRETIZADA" } },
  { $lookup: { from: "concretizacoes", let: { id: { $toString: "$_id" } },
      pipeline: [{ $match: { $expr: { $and: [{ $eq: ["$idOferta", "$$id"] }, { $eq: ["$statusPagamento", "PAGO"] }] } } }],
      as: "c" } },
  { $match: { c: { $size: 0 } } }, { $project: { _id: 1 } }
]);

// trg_validar_usuarios_avaliacao + trg_impedir_autoavaliacao.
verificar("avaliação entre os participantes e sem autoavaliação", "avaliacoes", [
  { $lookup: { from: "concretizacoes", let: { c: { $toObjectId: "$_id.idConcretizacao" } },
      pipeline: [{ $match: { $expr: { $eq: ["$_id", "$$c"] } } }], as: "c" } },
  { $unwind: "$c" },
  { $lookup: { from: "ofertas", let: { o: { $toObjectId: "$c.idOferta" } },
      pipeline: [{ $match: { $expr: { $eq: ["$_id", "$$o"] } } }], as: "o" } },
  { $unwind: "$o" },
  { $match: { $expr: { $not: { $or: [
      { $and: [{ $eq: ["$_id.cpfAvaliador", "$c.cpfAceitante"] }, { $eq: ["$_id.cpfAvaliado", "$o.cpfProponente"] }] },
      { $and: [{ $eq: ["$_id.cpfAvaliador", "$o.cpfProponente"] }, { $eq: ["$_id.cpfAvaliado", "$c.cpfAceitante"] }] }
  ] } } } },
  { $project: { _id: 1 } }
]);

// trg_atualizar_media_avaliacao_usuario: média gravada bate com a agregação.
verificar("usuarios.avaliacaoMedia = média das avaliações recebidas", "usuarios", [
  { $lookup: { from: "avaliacoes", localField: "_id", foreignField: "_id.cpfAvaliado", as: "av" } },
  { $project: { gravada: { $toDouble: "$avaliacaoMedia" },
      calculada: { $round: [{ $ifNull: [{ $avg: { $map: { input: "$av", in: { $toDouble: "$$this.nota" } } } }, 0] }, 2] } } },
  { $match: { $expr: { $gt: [{ $abs: { $subtract: ["$gravada", "$calculada"] } }, 0.005] } } }
]);

// CHECKs antigos.
verificar("CHECK saldo >= 0 e avaliacaoMedia entre 0 e 5", "usuarios", [
  { $match: { $or: [{ saldo: { $lt: NumberDecimal("0") } }, { avaliacaoMedia: { $lt: NumberDecimal("0") } }, { avaliacaoMedia: { $gt: NumberDecimal("5") } }] } }
]);
verificar("CHECK nota entre 0 e 5", "avaliacoes", [
  { $match: { $or: [{ nota: { $lt: NumberDecimal("0") } }, { nota: { $gt: NumberDecimal("5") } }] } }
]);
verificar("CHECK completude entre 0 e 100", "albuns", [
  { $match: { $or: [{ completude: { $lt: NumberDecimal("0") } }, { completude: { $gt: NumberDecimal("100") } }] } }
]);
verificar("CHECK quantidade > 0 (posses e itens)", "posses", [{ $match: { quantidade: { $lte: 0 } } }]);
verificar("CHECK quantidadeOfertada > 0", "ofertas", [
  { $unwind: "$itensOfertados" }, { $match: { "itensOfertados.quantidadeOfertada": { $lte: 0 } } }, { $project: { _id: 1 } }
]);
verificar("UNIQUE figurinha por troca (uq_item_solicitado_figurinha_oferta)", "ofertas", [
  { $unwind: "$itensSolicitados" },
  { $group: { _id: { oferta: "$_id", fig: "$itensSolicitados.figurinha" }, n: { $sum: 1 } } },
  { $match: { n: { $gt: 1 } } }
]);

print("");
print(falhas === 0 ? "Nenhuma referência quebrada ou regra violada." : "Total de problemas: " + falhas);
