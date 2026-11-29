/*
 * Seed de dados de teste do marketplace de figurinhas (MongoDB).
 *
 * Uso:
 *   mongosh "$MONGODB_URI" database/mongodb/seed.js
 *   (docker compose local) docker exec marketplace-mongo mongosh --quiet marketplaceFigurinhas /seed/seed.js
 *
 * ATENÇÃO: apaga o banco inteiro antes de inserir os dados.
 *
 * Todos os usuários usam a senha: senha1234
 * (hash BCrypt no formato do DelegatingPasswordEncoder do Spring Security).
 *
 * Datas em -03:00: a aplicação fixa o fuso America/Sao_Paulo (MarketplaceApplication)
 * e lê os ISODate como LocalDateTime nesse fuso.
 */

print("ATENÇÃO: o banco '" + db.getName() + "' será APAGADO e recriado com dados de teste.");
db.dropDatabase();

/* =========================================================
 * Índices (os mesmos que a aplicação cria via @Indexed/@CompoundIndex,
 * com os mesmos nomes, para o seed funcionar sem a aplicação)
 * ========================================================= */

db.usuarios.createIndex({ email: 1 }, { name: "email", unique: true });
db.posses.createIndex({ cpfUsuario: 1, figurinhaId: 1 }, { name: "uq_posse_usuario_figurinha", unique: true });
db.ofertas.createIndex({ tipo: 1, status: 1 }, { name: "idx_oferta_tipo_status" });
db.ofertas.createIndex({ cpfProponente: 1 }, { name: "idx_oferta_proponente" });
db.ofertas.createIndex({ status: 1, prazoLimite: 1 }, { name: "idx_oferta_status_prazo" });
db.ofertas.createIndex({ "itensOfertados.idPosse": 1 }, { name: "idx_oferta_item_posse" });
db.concretizacoes.createIndex({ idOferta: 1 }, { name: "idOferta", unique: true });
db.concretizacoes.createIndex({ cpfAceitante: 1 }, { name: "cpfAceitante" });
db.propostas_troca.createIndex({ idOferta: 1, status: 1 }, { name: "idx_proposta_troca_oferta" });
db.propostas_troca.createIndex({ cpfSolicitante: 1, status: 1 }, { name: "idx_proposta_troca_solicitante" });

/* =========================================================
 * Auxiliares
 * ========================================================= */

const D = (v) => NumberDecimal(String(v));
const oid = (prefixo, n) => ObjectId(prefixo + String(n).padStart(24 - prefixo.length, "0"));
const fid = (codigo, tipo) => ({ codigo: codigo, tipo: tipo });
const chave = (codigo, tipo) => codigo + "|" + tipo;

/* =========================================================
 * figurinhas — catálogo (mesmo conteúdo de postgres-legado/04-seed-figurinhas.sql)
 * ========================================================= */

const CATALOGO = [
  ["BRA01", "COMUM", "Alisson", "8.00"],
  ["BRA02", "COMUM", "Marquinhos", "7.50"],
  ["BRA03", "COMUM", "Gabriel Magalhães", "7.00"],
  ["BRA04", "COMUM", "Bruno Guimarães", "9.00"],
  ["BRA05", "COMUM", "Rodrygo", "12.00"],
  ["BRA06", "COMUM", "Raphinha", "11.00"],
  ["BRA07", "LEGEND_PRATA", "Vinícius Júnior", "42.00"],
  ["BRA10", "LEGEND_OURO", "Neymar Júnior", "65.00"],
  ["ARG01", "COMUM", "Emiliano Martínez", "9.00"],
  ["ARG02", "COMUM", "Cristian Romero", "7.00"],
  ["ARG03", "COMUM", "Lisandro Martínez", "6.50"],
  ["ARG04", "COMUM", "Enzo Fernández", "9.00"],
  ["ARG05", "COMUM", "Alexis Mac Allister", "9.50"],
  ["ARG09", "LEGEND_BRONZE", "Julián Álvarez", "25.00"],
  ["ARG10", "LEGEND_OURO", "Lionel Messi", "90.00"],
  ["ARG11", "COMUM", "Lautaro Martínez", "12.00"],
  ["POR01", "COMUM", "Diogo Costa", "6.00"],
  ["POR02", "COMUM", "Rúben Dias", "8.00"],
  ["POR03", "COMUM", "Nuno Mendes", "7.00"],
  ["POR06", "COMUM", "João Palhinha", "6.50"],
  ["POR07", "LEGEND_OURO", "Cristiano Ronaldo", "85.00"],
  ["POR08", "COMUM", "Bruno Fernandes", "11.00"],
  ["POR10", "LEGEND_BRONZE", "Bernardo Silva", "24.00"],
  ["POR11", "COMUM", "Rafael Leão", "10.00"],
  ["FRA01", "COMUM", "Mike Maignan", "7.00"],
  ["FRA02", "COMUM", "William Saliba", "8.00"],
  ["FRA03", "COMUM", "Theo Hernández", "8.00"],
  ["FRA06", "COMUM", "Eduardo Camavinga", "9.00"],
  ["FRA07", "COMUM", "Antoine Griezmann", "10.00"],
  ["FRA08", "COMUM", "Aurélien Tchouaméni", "8.50"],
  ["FRA10", "LEGEND_OURO", "Kylian Mbappé", "70.00"],
  ["FRA11", "LEGEND_BRONZE", "Ousmane Dembélé", "23.00"],
  ["ENG01", "COMUM", "Jordan Pickford", "5.00"],
  ["ENG02", "COMUM", "Kyle Walker", "6.00"],
  ["ENG03", "COMUM", "John Stones", "6.50"],
  ["ENG04", "COMUM", "Declan Rice", "9.00"],
  ["ENG07", "LEGEND_BRONZE", "Bukayo Saka", "24.00"],
  ["ENG09", "LEGEND_PRATA", "Harry Kane", "38.00"],
  ["ENG10", "LEGEND_PRATA", "Jude Bellingham", "45.00"],
  ["ENG11", "COMUM", "Phil Foden", "11.00"],
  ["ESP01", "COMUM", "Unai Simón", "5.00"],
  ["ESP02", "COMUM", "Dani Carvajal", "6.00"],
  ["ESP03", "COMUM", "Robin Le Normand", "4.50"],
  ["ESP06", "COMUM", "Mikel Merino", "6.00"],
  ["ESP08", "LEGEND_BRONZE", "Pedri", "22.00"],
  ["ESP10", "COMUM", "Dani Olmo", "8.50"],
  ["ESP11", "COMUM", "Nico Williams", "9.00"],
  ["ESP19", "LEGEND_PRATA", "Lamine Yamal", "46.00"],
  ["GER01", "COMUM", "Marc-André ter Stegen", "7.00"],
  ["GER02", "COMUM", "Antonio Rüdiger", "7.00"],
  ["GER03", "COMUM", "Jonathan Tah", "5.50"],
  ["GER06", "COMUM", "Joshua Kimmich", "9.00"],
  ["GER07", "COMUM", "Kai Havertz", "8.00"],
  ["GER08", "COMUM", "Florian Wirtz", "11.00"],
  ["GER10", "LEGEND_PRATA", "Jamal Musiala", "40.00"],
  ["GER11", "COMUM", "Leroy Sané", "8.00"],
  ["ITA01", "COMUM", "Gianluigi Donnarumma", "8.00"],
  ["ITA02", "COMUM", "Giovanni Di Lorenzo", "5.00"],
  ["ITA03", "COMUM", "Alessandro Bastoni", "7.00"],
  ["ITA06", "COMUM", "Nicolò Barella", "9.00"],
  ["ITA08", "COMUM", "Sandro Tonali", "7.50"],
  ["ITA09", "COMUM", "Mateo Retegui", "6.00"],
  ["ITA10", "LEGEND_BRONZE", "Federico Chiesa", "20.00"],
  ["ITA11", "COMUM", "Giacomo Raspadori", "5.00"],
  ["NED01", "COMUM", "Bart Verbruggen", "4.50"],
  ["NED02", "COMUM", "Matthijs de Ligt", "7.00"],
  ["NED03", "LEGEND_BRONZE", "Virgil van Dijk", "25.00"],
  ["NED06", "COMUM", "Frenkie de Jong", "9.00"],
  ["NED08", "COMUM", "Ryan Gravenberch", "7.00"],
  ["NED09", "COMUM", "Cody Gakpo", "8.00"],
  ["NED10", "COMUM", "Memphis Depay", "7.00"],
  ["NED11", "COMUM", "Xavi Simons", "9.50"],
  ["BEL01", "COMUM", "Thibaut Courtois", "8.00"],
  ["BEL02", "COMUM", "Timothy Castagne", "4.00"],
  ["BEL03", "COMUM", "Arthur Theate", "4.50"],
  ["BEL07", "LEGEND_PRATA", "Kevin De Bruyne", "38.00"],
  ["BEL08", "COMUM", "Youri Tielemans", "6.50"],
  ["BEL09", "COMUM", "Romelu Lukaku", "9.00"],
  ["BEL10", "COMUM", "Jérémy Doku", "8.50"],
  ["BEL11", "COMUM", "Leandro Trossard", "7.00"],
  ["URU01", "COMUM", "Sergio Rochet", "4.00"],
  ["URU02", "COMUM", "Ronald Araújo", "8.00"],
  ["URU03", "COMUM", "José María Giménez", "6.00"],
  ["URU05", "LEGEND_BRONZE", "Federico Valverde", "25.00"],
  ["URU06", "COMUM", "Manuel Ugarte", "7.00"],
  ["URU09", "LEGEND_COMUM", "Luis Suárez", "16.00"],
  ["URU10", "COMUM", "Giorgian de Arrascaeta", "7.00"],
  ["URU11", "COMUM", "Darwin Núñez", "9.00"],
  ["CRO01", "COMUM", "Dominik Livaković", "5.00"],
  ["CRO02", "COMUM", "Joško Gvardiol", "8.50"],
  ["CRO03", "COMUM", "Josip Šutalo", "4.50"],
  ["CRO08", "COMUM", "Mateo Kovačić", "7.00"],
  ["CRO09", "COMUM", "Andrej Kramarić", "6.00"],
  ["CRO10", "LEGEND_OURO", "Luka Modrić", "55.00"],
  ["CRO11", "COMUM", "Ivan Perišić", "6.00"],
  ["CRO14", "COMUM", "Ivan Rakitić", "6.50"],
  ["MAR01", "COMUM", "Yassine Bounou", "6.00"],
  ["MAR02", "LEGEND_PRATA", "Achraf Hakimi", "32.00"],
  ["MAR03", "COMUM", "Noussair Mazraoui", "6.00"],
  ["MAR04", "COMUM", "Nayef Aguerd", "5.00"],
  ["MAR07", "COMUM", "Hakim Ziyech", "7.00"],
  ["MAR08", "COMUM", "Sofyan Amrabat", "6.00"],
  ["MAR10", "LEGEND_COMUM", "Brahim Díaz", "15.00"],
  ["MAR19", "COMUM", "Youssef En-Nesyri", "6.50"],
  ["USA01", "COMUM", "Matt Turner", "4.00"],
  ["USA02", "COMUM", "Sergiño Dest", "5.50"],
  ["USA03", "COMUM", "Antonee Robinson", "6.00"],
  ["USA04", "COMUM", "Tyler Adams", "5.50"],
  ["USA07", "COMUM", "Giovanni Reyna", "6.50"],
  ["USA08", "COMUM", "Weston McKennie", "6.50"],
  ["USA10", "LEGEND_BRONZE", "Christian Pulisic", "21.00"],
  ["USA20", "COMUM", "Folarin Balogun", "6.00"],
  ["MEX01", "COMUM", "Guillermo Ochoa", "5.50"],
  ["MEX02", "COMUM", "Jorge Sánchez", "3.50"],
  ["MEX03", "COMUM", "César Montes", "4.50"],
  ["MEX04", "COMUM", "Edson Álvarez", "6.50"],
  ["MEX07", "COMUM", "Luis Chávez", "5.00"],
  ["MEX09", "COMUM", "Santiago Giménez", "7.00"],
  ["MEX10", "LEGEND_COMUM", "Hirving Lozano", "14.00"],
  ["MEX11", "COMUM", "Julián Quiñones", "5.00"],
  ["CAN01", "COMUM", "Maxime Crépeau", "3.50"],
  ["CAN02", "COMUM", "Alistair Johnston", "4.00"],
  ["CAN04", "COMUM", "Ismaël Koné", "5.00"],
  ["CAN07", "LEGEND_COMUM", "Jonathan David", "15.00"],
  ["CAN08", "COMUM", "Stephen Eustáquio", "5.00"],
  ["CAN09", "COMUM", "Cyle Larin", "4.50"],
  ["CAN10", "COMUM", "Tajon Buchanan", "5.50"],
  ["CAN19", "LEGEND_BRONZE", "Alphonso Davies", "22.00"],
  ["JPN01", "COMUM", "Zion Suzuki", "4.50"],
  ["JPN02", "COMUM", "Takehiro Tomiyasu", "6.50"],
  ["JPN03", "COMUM", "Ko Itakura", "5.00"],
  ["JPN06", "COMUM", "Wataru Endo", "6.00"],
  ["JPN07", "LEGEND_COMUM", "Kaoru Mitoma", "14.00"],
  ["JPN08", "COMUM", "Daichi Kamada", "5.50"],
  ["JPN10", "LEGEND_BRONZE", "Takefusa Kubo", "20.00"],
  ["JPN11", "COMUM", "Ritsu Doan", "5.00"],
  ["KOR01", "COMUM", "Jo Hyeon-woo", "3.50"],
  ["KOR02", "COMUM", "Kim Min-jae", "7.00"],
  ["KOR03", "COMUM", "Seol Young-woo", "3.50"],
  ["KOR06", "COMUM", "Hwang In-beom", "4.50"],
  ["KOR07", "LEGEND_PRATA", "Son Heung-min", "30.00"],
  ["KOR09", "COMUM", "Cho Gue-sung", "5.00"],
  ["KOR10", "LEGEND_COMUM", "Lee Kang-in", "15.00"],
  ["KOR11", "COMUM", "Hwang Hee-chan", "5.50"],
  ["NOR01", "COMUM", "Ørjan Nyland", "3.00"],
  ["NOR02", "COMUM", "Kristoffer Ajer", "4.50"],
  ["NOR03", "COMUM", "Leo Østigård", "4.00"],
  ["NOR06", "COMUM", "Sander Berge", "5.00"],
  ["NOR07", "LEGEND_BRONZE", "Martin Ødegaard", "24.00"],
  ["NOR08", "COMUM", "Fredrik Aursnes", "4.50"],
  ["NOR09", "LEGEND_OURO", "Erling Haaland", "68.00"],
  ["NOR11", "COMUM", "Alexander Sørloth", "6.00"],
  ["EGY01", "COMUM", "Mohamed El Shenawy", "3.50"],
  ["EGY02", "COMUM", "Mohamed Hany", "3.00"],
  ["EGY03", "COMUM", "Ahmed Hegazi", "3.50"],
  ["EGY06", "COMUM", "Hamdi Fathi", "3.50"],
  ["EGY07", "COMUM", "Mahmoud Trezeguet", "5.00"],
  ["EGY09", "COMUM", "Mostafa Mohamed", "4.50"],
  ["EGY10", "LEGEND_OURO", "Mohamed Salah", "58.00"],
  ["EGY11", "COMUM", "Omar Marmoush", "7.00"],
  ["POL01", "COMUM", "Wojciech Szczęsny", "5.50"],
  ["POL02", "COMUM", "Jan Bednarek", "4.00"],
  ["POL03", "COMUM", "Jakub Kiwior", "4.50"],
  ["POL06", "COMUM", "Piotr Zieliński", "6.00"],
  ["POL07", "COMUM", "Nicola Zalewski", "5.00"],
  ["POL09", "LEGEND_OURO", "Robert Lewandowski", "52.00"],
  ["POL10", "COMUM", "Sebastian Szymański", "5.00"],
  ["POL11", "COMUM", "Karol Świderski", "4.00"],
  ["NGA01", "COMUM", "Stanley Nwabali", "3.50"],
  ["NGA02", "COMUM", "Ola Aina", "4.50"],
  ["NGA03", "COMUM", "Calvin Bassey", "5.00"],
  ["NGA06", "COMUM", "Wilfred Ndidi", "5.50"],
  ["NGA07", "COMUM", "Ademola Lookman", "7.00"],
  ["NGA09", "LEGEND_PRATA", "Victor Osimhen", "33.00"],
  ["NGA10", "COMUM", "Alex Iwobi", "5.00"],
  ["NGA11", "COMUM", "Samuel Chukwueze", "6.00"]
];

const figurinhas = {};
void db.figurinhas.insertMany(CATALOGO.map(([codigo, tipo, nome, valor]) => {
  figurinhas[chave(codigo, tipo)] = { nome: nome, valor: Number(valor) };
  return { _id: fid(codigo, tipo), nome: nome, valorDeMercado: D(valor) };
}));
const TOTAL_FIGURINHAS = CATALOGO.length;

/* =========================================================
 * usuarios — endereço embutido
 * ========================================================= */

const SENHA = "{bcrypt}$2a$10$cWUgNYnYl/dtKk6ai6jGX.w5AALqNEbOZcN7rvAJXdQq0nLVsjVmq"; // senha1234

const U = {
  ana:    "12345678909",
  bruno:  "98765432100",
  carla:  "45612378955",
  diego:  "32165498791",
  elisa:  "74185296355",
  felipe: "15975348625"
};

const usuario = (cpf, nome, email, telefone, logradouro, numero, cidade, cep) => ({
  _id: cpf, nome: nome, email: email, telefone: telefone,
  saldo: D("0.00"), avaliacaoMedia: D("0.00"),
  endereco: { logradouro: logradouro, numero: numero, caixaPostal: String(numero), cidade: cidade, cep: cep },
  senha: SENHA
});

db.usuarios.insertMany([
  usuario(U.ana,    "Ana Souza",     "ana@exemplo.com",    "19991110001", "Rua 3",            120, "Rio Claro",  "13500000"),
  usuario(U.bruno,  "Bruno Lima",    "bruno@exemplo.com",  "11992220002", "Av. Paulista",     900, "São Paulo",  "01310100"),
  usuario(U.carla,  "Carla Mendes",  "carla@exemplo.com",  "19993330003", "Rua Barão Jaguara", 45, "Campinas",   "13015000"),
  usuario(U.diego,  "Diego Rocha",   "diego@exemplo.com",  "19994440004", "Av. 24",           310, "Rio Claro",  "13506000"),
  usuario(U.elisa,  "Elisa Martins", "elisa@exemplo.com",  "19995550005", "Rua do Rosário",    78, "Piracicaba", "13400000"),
  usuario(U.felipe, "Felipe Alves",  "felipe@exemplo.com", "19996660006", "Rua Santa Cruz",    12, "Limeira",    "13480000")
]);

/* =========================================================
 * posses — 3 a 8 por usuário
 * ========================================================= */

const POSSES = {
  [U.ana]:    [["BRA10","LEGEND_OURO",2], ["BRA07","LEGEND_PRATA",1], ["BRA05","COMUM",3], ["ARG04","COMUM",2], ["FRA07","COMUM",1], ["ENG04","COMUM",2]],
  [U.bruno]:  [["ARG10","LEGEND_OURO",1], ["ARG09","LEGEND_BRONZE",3], ["ARG11","COMUM",2], ["POR08","COMUM",1], ["BRA05","COMUM",1]],
  [U.carla]:  [["POR07","LEGEND_OURO",2], ["POR10","LEGEND_BRONZE",1], ["ESP08","LEGEND_BRONZE",2], ["GER08","COMUM",4], ["ITA06","COMUM",1], ["NED03","LEGEND_BRONZE",1], ["BRA10","LEGEND_OURO",1]],
  [U.diego]:  [["ENG10","LEGEND_PRATA",2], ["ENG09","LEGEND_PRATA",1], ["ENG07","LEGEND_BRONZE",1], ["MAR02","LEGEND_PRATA",1]],
  [U.elisa]:  [["ESP19","LEGEND_PRATA",2], ["FRA10","LEGEND_OURO",1], ["FRA11","LEGEND_BRONZE",2], ["CRO10","LEGEND_OURO",1], ["URU05","LEGEND_BRONZE",1], ["NOR09","LEGEND_OURO",1], ["EGY10","LEGEND_OURO",1], ["JPN07","LEGEND_COMUM",3]],
  [U.felipe]: [["NOR09","LEGEND_OURO",2], ["KOR07","LEGEND_PRATA",1], ["USA10","LEGEND_BRONZE",1], ["CAN19","LEGEND_BRONZE",2], ["MEX10","LEGEND_COMUM",1]]
};

const posses = {}; // "cpf|codigo|tipo" -> documento
let nPosse = 0;
const docsPosse = [];
for (const [cpf, lista] of Object.entries(POSSES)) {
  for (const [codigo, tipo, quantidade] of lista) {
    const doc = { _id: oid("aa", ++nPosse), cpfUsuario: cpf, figurinhaId: fid(codigo, tipo), quantidade: quantidade };
    posses[cpf + "|" + chave(codigo, tipo)] = doc;
    docsPosse.push(doc);
  }
}
db.posses.insertMany(docsPosse);

/* =========================================================
 * desejos — _id composto {usuario, codigo, tipo}
 * ========================================================= */

const DESEJOS = {
  [U.ana]:    [["ARG10","LEGEND_OURO"], ["ESP19","LEGEND_PRATA"], ["NOR09","LEGEND_OURO"], ["ENG10","LEGEND_PRATA"]],
  [U.bruno]:  [["BRA10","LEGEND_OURO"], ["POR07","LEGEND_OURO"], ["FRA10","LEGEND_OURO"]],
  [U.carla]:  [["ENG10","LEGEND_PRATA"], ["ARG09","LEGEND_BRONZE"], ["CRO10","LEGEND_OURO"]],
  [U.diego]:  [["BRA10","LEGEND_OURO"], ["ESP08","LEGEND_BRONZE"], ["KOR07","LEGEND_PRATA"], ["GER08","COMUM"]],
  [U.elisa]:  [["BRA07","LEGEND_PRATA"], ["ARG10","LEGEND_OURO"], ["POR10","LEGEND_BRONZE"]],
  [U.felipe]: [["BRA10","LEGEND_OURO"], ["FRA10","LEGEND_OURO"], ["ESP19","LEGEND_PRATA"], ["JPN07","LEGEND_COMUM"], ["MAR02","LEGEND_PRATA"]]
};

const docsDesejo = [];
for (const [cpf, lista] of Object.entries(DESEJOS)) {
  for (const [codigo, tipo] of lista) {
    docsDesejo.push({ _id: { usuario: cpf, codigo: codigo, tipo: tipo } });
  }
}
db.desejos.insertMany(docsDesejo);

/* =========================================================
 * albuns — figurinhasColadas embutidas; completude pela fórmula do service:
 *   coladas / total de figurinhas do catálogo * 100 (2 casas, HALF_UP)
 * ========================================================= */

const completude = (n) => D((Math.round(n * 100 * 100 / TOTAL_FIGURINHAS) / 100).toFixed(2));
const album = (nome, cpf, coladas) => ({
  _id: { nome: nome, usuario: cpf },
  completude: completude(coladas.length),
  figurinhasColadas: coladas.map(([codigo, tipo]) => fid(codigo, tipo))
});

db.albuns.insertMany([
  album("Copa 2026", U.ana, [["BRA10","LEGEND_OURO"], ["BRA07","LEGEND_PRATA"], ["BRA05","COMUM"], ["ARG04","COMUM"]]),
  album("Seleção Brasileira", U.ana, [["BRA05","COMUM"]]),
  album("Copa 2026", U.bruno, [["ARG10","LEGEND_OURO"], ["ARG09","LEGEND_BRONZE"]]),
  album("Copa 2026", U.carla, [["POR07","LEGEND_OURO"], ["POR10","LEGEND_BRONZE"], ["ESP08","LEGEND_BRONZE"], ["GER08","COMUM"], ["ITA06","COMUM"]]),
  album("Lendas", U.carla, [["NED03","LEGEND_BRONZE"]]),
  album("Copa 2026", U.diego, [["ENG10","LEGEND_PRATA"], ["ENG09","LEGEND_PRATA"]]),
  album("Copa 2026", U.elisa, [["ESP19","LEGEND_PRATA"], ["FRA10","LEGEND_OURO"], ["FRA11","LEGEND_BRONZE"], ["CRO10","LEGEND_OURO"], ["URU05","LEGEND_BRONZE"], ["NOR09","LEGEND_OURO"], ["EGY10","LEGEND_OURO"]]),
  album("Copa 2026", U.felipe, [["NOR09","LEGEND_OURO"], ["KOR07","LEGEND_PRATA"]]),
  album("Américas", U.felipe, [["USA10","LEGEND_BRONZE"], ["CAN19","LEGEND_BRONZE"], ["MEX10","LEGEND_COMUM"]])
]);

/* =========================================================
 * ofertas — Oferta + Venda + Troca + Item_Ofertado + Item_Solicitado
 * ========================================================= */

let nItem = 0;
const itemOfertado = (cpf, codigo, tipo, quantidade, condicao) => {
  const posse = posses[cpf + "|" + chave(codigo, tipo)];
  const fig = figurinhas[chave(codigo, tipo)];
  if (!posse) throw new Error("Posse inexistente: " + cpf + " " + codigo);
  if (quantidade > posse.quantidade) throw new Error("Quantidade maior que a possuída: " + codigo);
  return {
    idItem: oid("bb", ++nItem).toHexString(),
    idPosse: posse._id.toHexString(),
    figurinha: fid(codigo, tipo),
    nomeFigurinha: fig.nome,
    valorUnitario: D(fig.valor.toFixed(2)),
    quantidadeOfertada: quantidade,
    condicao: condicao,
    foto: null
  };
};

const itemSolicitado = (codigo, tipo, quantidade) => ({
  idItemSolicitado: oid("cc", ++nItem).toHexString(),
  figurinha: fid(codigo, tipo),
  nomeFigurinha: figurinhas[chave(codigo, tipo)].nome,
  quantidade: quantidade
});

const somaItens = (itens) => itens.reduce((t, i) => t + Number(i.valorUnitario.toString()) * i.quantidadeOfertada, 0);

const oferta = (n, tipo, status, cpf, descricao, criacao, prazo, itens, extra) => {
  const doc = {
    _id: oid("dd", n), tipo: tipo, status: status, descricao: descricao,
    dataCriacao: ISODate(criacao), prazoLimite: ISODate(prazo),
    valorDeMercado: D(somaItens(itens).toFixed(2)),
    cpfProponente: cpf,
    itensOfertados: itens,
    itensSolicitados: []
  };
  if (tipo === "VENDA") doc.valorDaProposta = D(extra);
  if (tipo === "TROCA") doc.itensSolicitados = extra;
  return doc;
};

const O = {};
[
  oferta(1, "VENDA", "PENDENTE", U.ana, "Neymar Legend Ouro, nunca colada.", "2026-11-02T10:00:00-03:00", "2027-03-01T23:59:00-03:00",
    [itemOfertado(U.ana, "BRA10", "LEGEND_OURO", 1, "EXCELENTE")], "70.00"),
  oferta(2, "VENDA", "PENDENTE", U.bruno, "Lote Argentina: Julián Álvarez x2 + Lautaro.", "2026-11-05T14:30:00-03:00", "2027-02-15T23:59:00-03:00",
    [itemOfertado(U.bruno, "ARG09", "LEGEND_BRONZE", 2, "RAZOAVEL"), itemOfertado(U.bruno, "ARG11", "COMUM", 1, "EXCELENTE")], "55.00"),
  oferta(3, "VENDA", "PENDENTE", U.carla, "Cristiano Ronaldo Legend Ouro.", "2026-11-10T09:15:00-03:00", "2027-01-31T23:59:00-03:00",
    [itemOfertado(U.carla, "POR07", "LEGEND_OURO", 1, "EXCELENTE")], "95.00"),
  oferta(4, "VENDA", "CONCRETIZADA", U.ana, "Rice e Griezmann.", "2026-03-02T11:00:00-03:00", "2026-04-02T23:59:00-03:00",
    [itemOfertado(U.ana, "ENG04", "COMUM", 1, "EXCELENTE"), itemOfertado(U.ana, "FRA07", "COMUM", 1, "RAZOAVEL")], "22.00"),
  oferta(5, "VENDA", "CONCRETIZADA", U.elisa, "Kaoru Mitoma repetida.", "2026-04-01T08:00:00-03:00", "2026-05-01T23:59:00-03:00",
    [itemOfertado(U.elisa, "JPN07", "LEGEND_COMUM", 2, "EXCELENTE")], "30.00"),
  oferta(6, "VENDA", "CONCRETIZADA", U.carla, "Florian Wirtz repetidas.", "2026-04-18T16:20:00-03:00", "2026-05-18T23:59:00-03:00",
    [itemOfertado(U.carla, "GER08", "COMUM", 2, "RAZOAVEL")], "20.00"),
  oferta(7, "VENDA", "PENDENTE", U.felipe, "Haaland Legend Ouro, preço de colecionador.", "2026-05-01T12:00:00-03:00", "2027-05-01T23:59:00-03:00",
    [itemOfertado(U.felipe, "NOR09", "LEGEND_OURO", 1, "EXCELENTE")], "1500.00"),
  oferta(8, "VENDA", "EXPIRADA", U.diego, "Hakimi Legend Prata.", "2026-05-10T10:00:00-03:00", "2026-06-01T23:59:00-03:00",
    [itemOfertado(U.diego, "MAR02", "LEGEND_PRATA", 1, "DESGASTADA")], "35.00"),
  oferta(9, "TROCA", "PENDENTE", U.diego, "Troco Bellingham por Neymar.", "2026-11-12T19:00:00-03:00", "2027-02-28T23:59:00-03:00",
    [itemOfertado(U.diego, "ENG10", "LEGEND_PRATA", 1, "EXCELENTE")], [itemSolicitado("BRA10", "LEGEND_OURO", 1)]),
  oferta(10, "TROCA", "PENDENTE", U.elisa, "Lamine Yamal por Messi ou Vini Jr.", "2026-11-15T13:45:00-03:00", "2027-03-15T23:59:00-03:00",
    [itemOfertado(U.elisa, "ESP19", "LEGEND_PRATA", 1, "EXCELENTE")], [itemSolicitado("ARG10", "LEGEND_OURO", 1), itemSolicitado("BRA07", "LEGEND_PRATA", 1)]),
  oferta(11, "TROCA", "CONCRETIZADA", U.felipe, "Son Heung-min por Pedri.", "2026-05-08T10:30:00-03:00", "2026-06-08T23:59:00-03:00",
    [itemOfertado(U.felipe, "KOR07", "LEGEND_PRATA", 1, "RAZOAVEL")], [itemSolicitado("ESP08", "LEGEND_BRONZE", 1)]),
  oferta(12, "TROCA", "EXPIRADA", U.bruno, "Bruno Fernandes por Mbappé.", "2026-06-01T09:00:00-03:00", "2026-07-01T23:59:00-03:00",
    [itemOfertado(U.bruno, "POR08", "COMUM", 1, "EXCELENTE")], [itemSolicitado("FRA10", "LEGEND_OURO", 1)])
].forEach((doc, i) => { O[i + 1] = doc; });
db.ofertas.insertMany(Object.values(O));

/* =========================================================
 * propostas_troca — itens embutidos
 * ========================================================= */

const itemProposta = (cpf, codigo, tipo, quantidade, condicao) => {
  const base = itemOfertado(cpf, codigo, tipo, quantidade, condicao);
  return {
    idItemProposta: base.idItem, idPosse: base.idPosse, figurinha: base.figurinha,
    nomeFigurinha: base.nomeFigurinha, valorUnitario: base.valorUnitario,
    quantidade: quantidade, condicao: condicao, foto: null
  };
};

const P = {
  aceita:   oid("ee", 1),
  pendente: oid("ee", 2),
  recusada: oid("ee", 3)
};

db.propostas_troca.insertMany([
  { _id: P.aceita, idOferta: O[11]._id.toHexString(), cpfSolicitante: U.carla, status: "ACEITA",
    dataCriacao: ISODate("2026-05-12T15:00:00-03:00"), dataResposta: ISODate("2026-05-15T18:10:00-03:00"),
    itens: [itemProposta(U.carla, "ESP08", "LEGEND_BRONZE", 1, "EXCELENTE")] },
  { _id: P.pendente, idOferta: O[9]._id.toHexString(), cpfSolicitante: U.ana, status: "PENDENTE",
    dataCriacao: ISODate("2026-11-20T10:00:00-03:00"), dataResposta: null,
    itens: [itemProposta(U.ana, "BRA10", "LEGEND_OURO", 1, "EXCELENTE")] },
  { _id: P.recusada, idOferta: O[10]._id.toHexString(), cpfSolicitante: U.bruno, status: "RECUSADA",
    dataCriacao: ISODate("2026-11-18T09:30:00-03:00"), dataResposta: ISODate("2026-11-19T11:00:00-03:00"),
    itens: [itemProposta(U.bruno, "BRA05", "COMUM", 1, "RAZOAVEL")] }
]);

/* =========================================================
 * concretizacoes — PAGO para as ofertas concretizadas e 1 RECUSADO
 * ========================================================= */

const C = {
  4:  oid("ff", 4),
  5:  oid("ff", 5),
  6:  oid("ff", 6),
  7:  oid("ff", 7),
  11: oid("ff", 11)
};

db.concretizacoes.insertMany([
  { _id: C[4], idOferta: O[4]._id.toHexString(), cpfAceitante: U.diego, statusPagamento: "PAGO",
    dataAceite: ISODate("2026-03-05T17:40:00-03:00"), codigoTransacao: "FAKE-seed-0004" },
  { _id: C[5], idOferta: O[5]._id.toHexString(), cpfAceitante: U.bruno, statusPagamento: "PAGO",
    dataAceite: ISODate("2026-04-10T20:05:00-03:00"), codigoTransacao: "FAKE-seed-0005" },
  { _id: C[6], idOferta: O[6]._id.toHexString(), cpfAceitante: U.ana, statusPagamento: "PAGO",
    dataAceite: ISODate("2026-04-22T13:25:00-03:00"), codigoTransacao: "FAKE-seed-0006" },
  { _id: C[7], idOferta: O[7]._id.toHexString(), cpfAceitante: U.carla, statusPagamento: "RECUSADO",
    dataAceite: ISODate("2026-05-03T09:00:00-03:00"), motivoRecusa: "Pagamento recusado pelo gateway de testes." },
  { _id: C[11], idOferta: O[11]._id.toHexString(), cpfAceitante: U.carla, statusPagamento: "PAGO",
    dataAceite: ISODate("2026-05-15T18:10:00-03:00"), codigoTransacao: "TROCA-" + P.aceita.toHexString() }
]);

/* =========================================================
 * avaliacoes — entre proponente e aceitante das concretizações PAGO
 * ========================================================= */

const avaliacao = (avaliador, avaliado, c, nota, comentario, data) => ({
  _id: { cpfAvaliador: avaliador, cpfAvaliado: avaliado, idConcretizacao: c.toHexString() },
  nota: D(nota), comentario: comentario, data: ISODate(data)
});

db.avaliacoes.insertMany([
  avaliacao(U.diego, U.ana,    C[4],  "5.0", "Chegou rápido e bem embalado.",        "2026-03-09T10:00:00-03:00"),
  avaliacao(U.ana,   U.diego,  C[4],  "4.5", "Pagamento imediato, recomendo.",       "2026-03-09T12:00:00-03:00"),
  avaliacao(U.bruno, U.elisa,  C[5],  "4.0", "Tudo certo, só demorou um pouco.",     "2026-04-15T18:00:00-03:00"),
  avaliacao(U.elisa, U.bruno,  C[5],  "5.0", "Comprador excelente.",                 "2026-04-16T09:30:00-03:00"),
  avaliacao(U.ana,   U.carla,  C[6],  "3.5", "Uma figurinha veio com marca de uso.", "2026-04-28T21:00:00-03:00"),
  avaliacao(U.carla, U.felipe, C[11], "4.5", "Troca justa e rápida.",                "2026-05-18T14:00:00-03:00"),
  avaliacao(U.felipe, U.carla, C[11], "4.0", "Boa troca.",                           "2026-05-19T08:45:00-03:00")
]);

/* =========================================================
 * usuarios.avaliacaoMedia — mesma regra do AvaliacaoService
 * (antigo trigger trg_atualizar_media_avaliacao_usuario)
 * ========================================================= */

db.avaliacoes.aggregate([
  { $group: { _id: "$_id.cpfAvaliado", media: { $avg: "$nota" } } }
]).forEach((r) => {
  const media = Number(r.media.toString()).toFixed(2);
  db.usuarios.updateOne({ _id: r._id }, { $set: { avaliacaoMedia: D(media) } });
});

/* ========================================================= */

print("Seed concluído:");
db.getCollectionNames().sort().forEach((c) => print("  " + c.padEnd(16) + db[c].countDocuments()));
