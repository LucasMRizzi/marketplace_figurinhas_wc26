-- Catálogo inicial de figurinhas para o marketplace.
-- Compatível com PostgreSQL/Neon e seguro para executar mais de uma vez.
-- Os valores são dados demonstrativos e podem ser ajustados pelo administrador.

BEGIN;

INSERT INTO figurinha (codigo, tipo, nome, valor_de_mercado)
VALUES
    -- Brasil
    ('BRA01', 'COMUM',        'Alisson',                 8.00),
    ('BRA02', 'COMUM',        'Marquinhos',              7.50),
    ('BRA03', 'COMUM',        'Gabriel Magalhães',       7.00),
    ('BRA04', 'COMUM',        'Bruno Guimarães',         9.00),
    ('BRA05', 'COMUM',        'Rodrygo',                12.00),
    ('BRA06', 'COMUM',        'Raphinha',               11.00),
    ('BRA07', 'LEGEND_PRATA', 'Vinícius Júnior',        42.00),
    ('BRA10', 'LEGEND_OURO',  'Neymar Júnior',          65.00),

    -- Argentina
    ('ARG01', 'COMUM',        'Emiliano Martínez',       9.00),
    ('ARG02', 'COMUM',        'Cristian Romero',         7.00),
    ('ARG03', 'COMUM',        'Lisandro Martínez',       6.50),
    ('ARG04', 'COMUM',        'Enzo Fernández',          9.00),
    ('ARG05', 'COMUM',        'Alexis Mac Allister',     9.50),
    ('ARG09', 'LEGEND_BRONZE','Julián Álvarez',         25.00),
    ('ARG10', 'LEGEND_OURO',  'Lionel Messi',           90.00),
    ('ARG11', 'COMUM',        'Lautaro Martínez',       12.00),

    -- Portugal
    ('POR01', 'COMUM',        'Diogo Costa',             6.00),
    ('POR02', 'COMUM',        'Rúben Dias',              8.00),
    ('POR03', 'COMUM',        'Nuno Mendes',             7.00),
    ('POR06', 'COMUM',        'João Palhinha',           6.50),
    ('POR07', 'LEGEND_OURO',  'Cristiano Ronaldo',      85.00),
    ('POR08', 'COMUM',        'Bruno Fernandes',        11.00),
    ('POR10', 'LEGEND_BRONZE','Bernardo Silva',         24.00),
    ('POR11', 'COMUM',        'Rafael Leão',            10.00),

    -- França
    ('FRA01', 'COMUM',        'Mike Maignan',            7.00),
    ('FRA02', 'COMUM',        'William Saliba',          8.00),
    ('FRA03', 'COMUM',        'Theo Hernández',          8.00),
    ('FRA06', 'COMUM',        'Eduardo Camavinga',       9.00),
    ('FRA07', 'COMUM',        'Antoine Griezmann',      10.00),
    ('FRA08', 'COMUM',        'Aurélien Tchouaméni',     8.50),
    ('FRA10', 'LEGEND_OURO',  'Kylian Mbappé',          70.00),
    ('FRA11', 'LEGEND_BRONZE','Ousmane Dembélé',        23.00),

    -- Inglaterra
    ('ENG01', 'COMUM',        'Jordan Pickford',         5.00),
    ('ENG02', 'COMUM',        'Kyle Walker',             6.00),
    ('ENG03', 'COMUM',        'John Stones',             6.50),
    ('ENG04', 'COMUM',        'Declan Rice',             9.00),
    ('ENG07', 'LEGEND_BRONZE','Bukayo Saka',            24.00),
    ('ENG09', 'LEGEND_PRATA', 'Harry Kane',             38.00),
    ('ENG10', 'LEGEND_PRATA', 'Jude Bellingham',        45.00),
    ('ENG11', 'COMUM',        'Phil Foden',             11.00),

    -- Espanha
    ('ESP01', 'COMUM',        'Unai Simón',              5.00),
    ('ESP02', 'COMUM',        'Dani Carvajal',           6.00),
    ('ESP03', 'COMUM',        'Robin Le Normand',        4.50),
    ('ESP06', 'COMUM',        'Mikel Merino',            6.00),
    ('ESP08', 'LEGEND_BRONZE','Pedri',                  22.00),
    ('ESP10', 'COMUM',        'Dani Olmo',               8.50),
    ('ESP11', 'COMUM',        'Nico Williams',           9.00),
    ('ESP19', 'LEGEND_PRATA', 'Lamine Yamal',           46.00),

    -- Alemanha
    ('GER01', 'COMUM',        'Marc-André ter Stegen',   7.00),
    ('GER02', 'COMUM',        'Antonio Rüdiger',         7.00),
    ('GER03', 'COMUM',        'Jonathan Tah',            5.50),
    ('GER06', 'COMUM',        'Joshua Kimmich',          9.00),
    ('GER07', 'COMUM',        'Kai Havertz',             8.00),
    ('GER08', 'COMUM',        'Florian Wirtz',          11.00),
    ('GER10', 'LEGEND_PRATA', 'Jamal Musiala',          40.00),
    ('GER11', 'COMUM',        'Leroy Sané',              8.00),

    -- Itália
    ('ITA01', 'COMUM',        'Gianluigi Donnarumma',    8.00),
    ('ITA02', 'COMUM',        'Giovanni Di Lorenzo',     5.00),
    ('ITA03', 'COMUM',        'Alessandro Bastoni',      7.00),
    ('ITA06', 'COMUM',        'Nicolò Barella',          9.00),
    ('ITA08', 'COMUM',        'Sandro Tonali',           7.50),
    ('ITA09', 'COMUM',        'Mateo Retegui',           6.00),
    ('ITA10', 'LEGEND_BRONZE','Federico Chiesa',        20.00),
    ('ITA11', 'COMUM',        'Giacomo Raspadori',       5.00),

    -- Países Baixos
    ('NED01', 'COMUM',        'Bart Verbruggen',         4.50),
    ('NED02', 'COMUM',        'Matthijs de Ligt',        7.00),
    ('NED03', 'LEGEND_BRONZE','Virgil van Dijk',        25.00),
    ('NED06', 'COMUM',        'Frenkie de Jong',         9.00),
    ('NED08', 'COMUM',        'Ryan Gravenberch',        7.00),
    ('NED09', 'COMUM',        'Cody Gakpo',              8.00),
    ('NED10', 'COMUM',        'Memphis Depay',           7.00),
    ('NED11', 'COMUM',        'Xavi Simons',             9.50),

    -- Bélgica
    ('BEL01', 'COMUM',        'Thibaut Courtois',        8.00),
    ('BEL02', 'COMUM',        'Timothy Castagne',        4.00),
    ('BEL03', 'COMUM',        'Arthur Theate',           4.50),
    ('BEL07', 'LEGEND_PRATA', 'Kevin De Bruyne',        38.00),
    ('BEL08', 'COMUM',        'Youri Tielemans',         6.50),
    ('BEL09', 'COMUM',        'Romelu Lukaku',           9.00),
    ('BEL10', 'COMUM',        'Jérémy Doku',             8.50),
    ('BEL11', 'COMUM',        'Leandro Trossard',        7.00),

    -- Uruguai
    ('URU01', 'COMUM',        'Sergio Rochet',           4.00),
    ('URU02', 'COMUM',        'Ronald Araújo',           8.00),
    ('URU03', 'COMUM',        'José María Giménez',      6.00),
    ('URU05', 'LEGEND_BRONZE','Federico Valverde',      25.00),
    ('URU06', 'COMUM',        'Manuel Ugarte',           7.00),
    ('URU09', 'LEGEND_COMUM', 'Luis Suárez',            16.00),
    ('URU10', 'COMUM',        'Giorgian de Arrascaeta',  7.00),
    ('URU11', 'COMUM',        'Darwin Núñez',            9.00),

    -- Croácia
    ('CRO01', 'COMUM',        'Dominik Livaković',       5.00),
    ('CRO02', 'COMUM',        'Joško Gvardiol',          8.50),
    ('CRO03', 'COMUM',        'Josip Šutalo',            4.50),
    ('CRO08', 'COMUM',        'Mateo Kovačić',           7.00),
    ('CRO09', 'COMUM',        'Andrej Kramarić',         6.00),
    ('CRO10', 'LEGEND_OURO',  'Luka Modrić',            55.00),
    ('CRO11', 'COMUM',        'Ivan Perišić',            6.00),
    ('CRO14', 'COMUM',        'Ivan Rakitić',            6.50),

    -- Marrocos
    ('MAR01', 'COMUM',        'Yassine Bounou',          6.00),
    ('MAR02', 'LEGEND_PRATA', 'Achraf Hakimi',          32.00),
    ('MAR03', 'COMUM',        'Noussair Mazraoui',       6.00),
    ('MAR04', 'COMUM',        'Nayef Aguerd',            5.00),
    ('MAR07', 'COMUM',        'Hakim Ziyech',            7.00),
    ('MAR08', 'COMUM',        'Sofyan Amrabat',          6.00),
    ('MAR10', 'LEGEND_COMUM', 'Brahim Díaz',            15.00),
    ('MAR19', 'COMUM',        'Youssef En-Nesyri',       6.50),

    -- Estados Unidos
    ('USA01', 'COMUM',        'Matt Turner',             4.00),
    ('USA02', 'COMUM',        'Sergiño Dest',            5.50),
    ('USA03', 'COMUM',        'Antonee Robinson',        6.00),
    ('USA04', 'COMUM',        'Tyler Adams',             5.50),
    ('USA07', 'COMUM',        'Giovanni Reyna',          6.50),
    ('USA08', 'COMUM',        'Weston McKennie',         6.50),
    ('USA10', 'LEGEND_BRONZE','Christian Pulisic',      21.00),
    ('USA20', 'COMUM',        'Folarin Balogun',         6.00),

    -- México
    ('MEX01', 'COMUM',        'Guillermo Ochoa',         5.50),
    ('MEX02', 'COMUM',        'Jorge Sánchez',           3.50),
    ('MEX03', 'COMUM',        'César Montes',            4.50),
    ('MEX04', 'COMUM',        'Edson Álvarez',           6.50),
    ('MEX07', 'COMUM',        'Luis Chávez',             5.00),
    ('MEX09', 'COMUM',        'Santiago Giménez',        7.00),
    ('MEX10', 'LEGEND_COMUM', 'Hirving Lozano',         14.00),
    ('MEX11', 'COMUM',        'Julián Quiñones',         5.00),

    -- Canadá
    ('CAN01', 'COMUM',        'Maxime Crépeau',          3.50),
    ('CAN02', 'COMUM',        'Alistair Johnston',       4.00),
    ('CAN04', 'COMUM',        'Ismaël Koné',             5.00),
    ('CAN07', 'LEGEND_COMUM', 'Jonathan David',         15.00),
    ('CAN08', 'COMUM',        'Stephen Eustáquio',       5.00),
    ('CAN09', 'COMUM',        'Cyle Larin',              4.50),
    ('CAN10', 'COMUM',        'Tajon Buchanan',          5.50),
    ('CAN19', 'LEGEND_BRONZE','Alphonso Davies',        22.00),

    -- Japão
    ('JPN01', 'COMUM',        'Zion Suzuki',             4.50),
    ('JPN02', 'COMUM',        'Takehiro Tomiyasu',       6.50),
    ('JPN03', 'COMUM',        'Ko Itakura',              5.00),
    ('JPN06', 'COMUM',        'Wataru Endo',             6.00),
    ('JPN07', 'LEGEND_COMUM', 'Kaoru Mitoma',           14.00),
    ('JPN08', 'COMUM',        'Daichi Kamada',           5.50),
    ('JPN10', 'LEGEND_BRONZE','Takefusa Kubo',          20.00),
    ('JPN11', 'COMUM',        'Ritsu Doan',              5.00),

    -- Coreia do Sul
    ('KOR01', 'COMUM',        'Jo Hyeon-woo',            3.50),
    ('KOR02', 'COMUM',        'Kim Min-jae',             7.00),
    ('KOR03', 'COMUM',        'Seol Young-woo',          3.50),
    ('KOR06', 'COMUM',        'Hwang In-beom',           4.50),
    ('KOR07', 'LEGEND_PRATA', 'Son Heung-min',          30.00),
    ('KOR09', 'COMUM',        'Cho Gue-sung',            5.00),
    ('KOR10', 'LEGEND_COMUM', 'Lee Kang-in',            15.00),
    ('KOR11', 'COMUM',        'Hwang Hee-chan',          5.50),

    -- Noruega
    ('NOR01', 'COMUM',        'Ørjan Nyland',            3.00),
    ('NOR02', 'COMUM',        'Kristoffer Ajer',         4.50),
    ('NOR03', 'COMUM',        'Leo Østigård',            4.00),
    ('NOR06', 'COMUM',        'Sander Berge',            5.00),
    ('NOR07', 'LEGEND_BRONZE','Martin Ødegaard',        24.00),
    ('NOR08', 'COMUM',        'Fredrik Aursnes',         4.50),
    ('NOR09', 'LEGEND_OURO',  'Erling Haaland',         68.00),
    ('NOR11', 'COMUM',        'Alexander Sørloth',       6.00),

    -- Egito
    ('EGY01', 'COMUM',        'Mohamed El Shenawy',      3.50),
    ('EGY02', 'COMUM',        'Mohamed Hany',            3.00),
    ('EGY03', 'COMUM',        'Ahmed Hegazi',            3.50),
    ('EGY06', 'COMUM',        'Hamdi Fathi',             3.50),
    ('EGY07', 'COMUM',        'Mahmoud Trezeguet',       5.00),
    ('EGY09', 'COMUM',        'Mostafa Mohamed',         4.50),
    ('EGY10', 'LEGEND_OURO',  'Mohamed Salah',          58.00),
    ('EGY11', 'COMUM',        'Omar Marmoush',           7.00),

    -- Polônia
    ('POL01', 'COMUM',        'Wojciech Szczęsny',       5.50),
    ('POL02', 'COMUM',        'Jan Bednarek',            4.00),
    ('POL03', 'COMUM',        'Jakub Kiwior',            4.50),
    ('POL06', 'COMUM',        'Piotr Zieliński',         6.00),
    ('POL07', 'COMUM',        'Nicola Zalewski',         5.00),
    ('POL09', 'LEGEND_OURO',  'Robert Lewandowski',     52.00),
    ('POL10', 'COMUM',        'Sebastian Szymański',     5.00),
    ('POL11', 'COMUM',        'Karol Świderski',         4.00),

    -- Nigéria
    ('NGA01', 'COMUM',        'Stanley Nwabali',         3.50),
    ('NGA02', 'COMUM',        'Ola Aina',                4.50),
    ('NGA03', 'COMUM',        'Calvin Bassey',           5.00),
    ('NGA06', 'COMUM',        'Wilfred Ndidi',           5.50),
    ('NGA07', 'COMUM',        'Ademola Lookman',         7.00),
    ('NGA09', 'LEGEND_PRATA', 'Victor Osimhen',         33.00),
    ('NGA10', 'COMUM',        'Alex Iwobi',              5.00),
    ('NGA11', 'COMUM',        'Samuel Chukwueze',        6.00)
ON CONFLICT (codigo, tipo) DO UPDATE
SET nome = EXCLUDED.nome,
    valor_de_mercado = EXCLUDED.valor_de_mercado;

COMMIT;

-- Conferência rápida após a importação:
SELECT tipo, COUNT(*) AS quantidade
FROM figurinha
GROUP BY tipo
ORDER BY tipo;
