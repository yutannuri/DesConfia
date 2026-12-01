
-- ==========================================================
-- DESCONFIA — BANCO DE DADOS
-- Nosso sistema de armazenamento automático de informações.
--
-- Imagine que estamos construindo um armazém no Minecraft.
-- Cada item precisa ter seu lugar, sua identificação e uma
-- maneira organizada de ser encontrado.
--
-- Banco de dados é basicamente isso, só que com informação.
-- ==========================================================


-- Antes de reconstruir nosso armazém, vamos desativar
-- temporariamente as conexões entre os setores.
-- Assim evitamos problemas ao desmontar as tabelas.

PRAGMA foreign_keys = OFF;

DROP TABLE IF EXISTS analises;
DROP TABLE IF EXISTS regras;
DROP TABLE IF EXISTS conteudos;
DROP TABLE IF EXISTS categorias;
DROP TABLE IF EXISTS usuarios;

PRAGMA foreign_keys = ON;


-- ==========================================================
-- 1. USUÁRIOS
-- Pense em cada jogador que utiliza nosso servidor.
-- Cada um precisa ter sua própria identificação.
-- ==========================================================

CREATE TABLE usuarios (

    id INTEGER PRIMARY KEY AUTOINCREMENT,

    nome VARCHAR(100) NOT NULL,

    email VARCHAR(150) NOT NULL UNIQUE,

    senha_hash VARCHAR(255),

    data_cadastro DATETIME DEFAULT CURRENT_TIMESTAMP

);


-- ==========================================================
-- 2. CATEGORIAS
-- Imagine um depósito separado por tipos de itens.
--
-- Minérios em um setor, alimentos em outro e ferramentas
-- em outro. Aqui fazemos a mesma coisa com informações.
-- ==========================================================

CREATE TABLE categorias (

    id INTEGER PRIMARY KEY AUTOINCREMENT,

    nome VARCHAR(100) NOT NULL,

    descricao TEXT

);


-- ==========================================================
-- 3. CONTEÚDOS EDUCATIVOS
-- Agora temos os setores e precisamos guardar os itens.
--
-- Cada conteúdo pertence a uma categoria.
-- É como guardar uma espada no setor de equipamentos,
-- em vez de jogar tudo em um baú aleatório.
-- ==========================================================

CREATE TABLE conteudos (

    id INTEGER PRIMARY KEY AUTOINCREMENT,

    categoria_id INTEGER NOT NULL,

    titulo VARCHAR(150) NOT NULL,

    descricao TEXT NOT NULL,

    conteudo TEXT NOT NULL,

    data_criacao DATETIME DEFAULT CURRENT_TIMESTAMP,

    FOREIGN KEY (categoria_id)
        REFERENCES categorias(id)

);


-- ==========================================================
-- 4. REGRAS DE ANÁLISE
-- Aqui ficam as instruções do nosso sistema de triagem.
--
-- Pense em um classificador automático de itens:
-- ele identifica características e decide em qual
-- categoria cada coisa deve ser organizada.
--
-- Nosso sistema procura padrões em mensagens suspeitas.
-- ==========================================================

CREATE TABLE regras (

    id INTEGER PRIMARY KEY AUTOINCREMENT,

    nome VARCHAR(120) NOT NULL,

    padrao VARCHAR(255) NOT NULL,

    explicacao TEXT NOT NULL,

    ativa BOOLEAN DEFAULT TRUE

);


-- ==========================================================
-- 5. HISTÓRICO DE ANÁLISES
-- Aqui registramos o que passou pelo nosso sistema.
--
-- É como um livro de registros do servidor:
-- sabemos o que foi processado e quando aconteceu.
-- ==========================================================

CREATE TABLE analises (

    id INTEGER PRIMARY KEY AUTOINCREMENT,

    usuario_id INTEGER,

    mensagem TEXT NOT NULL,

    quantidade_alertas INTEGER DEFAULT 0,

    resultado TEXT,

    data_analise DATETIME DEFAULT CURRENT_TIMESTAMP,

    FOREIGN KEY (usuario_id)
        REFERENCES usuarios(id)

);


-- ==========================================================
-- 6. ABASTECENDO NOSSO ARMAZÉM
-- Um depósito vazio não serve para muita coisa.
--
-- Vamos inserir os primeiros registros para que
-- o Desconfia já tenha informações disponíveis.
-- ==========================================================

INSERT INTO categorias (nome, descricao) VALUES

('Phishing', 'Mensagens e páginas falsas utilizadas para roubar informações.'),

('Golpes financeiros', 'Fraudes envolvendo dinheiro, pagamentos e transferências.'),

('Engenharia social', 'Técnicas de manipulação utilizadas para enganar pessoas.'),

('Deepfakes', 'Conteúdos digitais manipulados para simular pessoas ou situações.');


-- ==========================================================
-- 7. GUARDANDO OS CONTEÚDOS NOS SETORES CORRETOS
-- Cada conteúdo recebe a identificação da categoria
-- à qual pertence. Nada de jogar tudo no mesmo baú!
-- ==========================================================

INSERT INTO conteudos
(categoria_id, titulo, descricao, conteudo)
VALUES

(
    1,
    'Como identificar phishing',
    'Aprenda a reconhecer mensagens fraudulentas.',
    'Observe remetentes desconhecidos, links suspeitos, erros de escrita e solicitações urgentes de informações pessoais.'
),

(
    2,
    'Como evitar golpes financeiros',
    'Proteja seu dinheiro contra fraudes digitais.',
    'Desconfie de promessas de dinheiro fácil, pedidos inesperados de transferência e cobranças com urgência.'
),

(
    3,
    'Entendendo a engenharia social',
    'Conheça as técnicas utilizadas para manipular pessoas.',
    'Criminosos podem utilizar medo, urgência, autoridade ou confiança para convencer vítimas a realizar determinadas ações.'
),

(
    4,
    'O que são deepfakes?',
    'Entenda os riscos dos conteúdos manipulados.',
    'Deepfakes são conteúdos audiovisuais manipulados por técnicas de inteligência artificial. Verifique a origem antes de compartilhar.'
);


-- ==========================================================
-- 8. CONFIGURANDO O CLASSIFICADOR
-- Agora vamos abastecer o sistema com suas regras.
--
-- Cada regra funciona como um filtro de identificação.
-- Se a mensagem apresentar determinado padrão, o sistema
-- registra um possível sinal de alerta.
-- ==========================================================

INSERT INTO regras (nome, padrao, explicacao) VALUES

(
    'Urgência ou pressão psicológica',
    'urgente|imediatamente|última chance|prazo final|conta será bloqueada',
    'A mensagem utiliza urgência ou ameaça para pressionar o destinatário.'
),

(
    'Solicitação de informações pessoais',
    'informe sua senha|digite sua senha|confirme seus dados|envie seu cpf',
    'A mensagem solicita informações pessoais ou credenciais.'
),

(
    'Promessa de vantagem financeira',
    'prêmio|ganhou dinheiro|dinheiro grátis|pix premiado|valor liberado',
    'A mensagem apresenta uma possível promessa de benefício financeiro.'
),

(
    'Links e redirecionamentos',
    'http|www|bit.ly|tinyurl',
    'A mensagem contém possíveis links ou redirecionamentos.'
),

(
    'Falsa representação institucional',
    'banco central|receita federal|suporte oficial|central de atendimento',
    'A mensagem menciona uma instituição ou setor oficial cuja identidade deve ser verificada.'
);


-- ==========================================================
-- FIM DA MONTAGEM
--
-- Nosso armazém está construído.
-- Temos setores, identificadores, conexões e registros.
--
-- Agora falta conectar os mecanismos que vão consultar
-- e movimentar essas informações.
-- ==========================================================
