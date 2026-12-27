const $ = id => document.getElementById(id);
let estado = null;
let versoes = null;
let tipoLista = 'fabric';

// ---------------------------------------------------------------- telas

function mostrarTela(nome) {
  document.querySelectorAll('.tela').forEach(t => { t.hidden = t.id !== nome; });
  document.querySelectorAll('.item').forEach(a => a.classList.toggle('ativo', a.dataset.tela === nome));
  if (nome === 'versoes') montarVersoes();
  if (nome === 'servidores') montarServidores($('listaGrande'));
}
document.querySelectorAll('.item').forEach(a => a.addEventListener('click', () => mostrarTela(a.dataset.tela)));
$('btnVersao').addEventListener('click', () => mostrarTela('versoes'));
$('btnOpcoesRapidas').addEventListener('click', () => mostrarTela('config'));

function status(texto, p, erro) {
  const s = $('status');
  s.textContent = texto || '';
  s.classList.toggle('erro', !!erro);
  $('barra').hidden = p === undefined || p === null || !!erro;
  if (typeof p === 'number') $('barraCheia').style.width = Math.round(p * 100) + '%';
}

function el(tag, cls, txt) { const e = document.createElement(tag); if (cls) e.className = cls; if (txt !== undefined) e.textContent = txt; return e; }

// ---------------------------------------------------------------- contas no palco

function corpo(uuid, tam) { return `https://mc-heads.net/body/${uuid}/${tam}`; }

function montarContas() {
  const box = $('contas');
  box.textContent = '';
  const { lista, ativa } = estado.contas;
  // a conta ativa fica no meio
  const ordem = lista.map((c, i) => ({ ...c, i }));
  const ativaObj = ordem.splice(ativa, 1)[0];
  const esquerda = ordem.slice(0, 1), direita = ordem.slice(1, 2);

  const pessoa = (c, isAtiva) => {
    const d = el('div', 'pessoa' + (isAtiva ? ' ativa' : ''));
    d.appendChild(el('div', 'nome', c.name.toUpperCase()));
    const img = el('img'); img.src = corpo(c.uuid, isAtiva ? 250 : 190); img.alt = c.name;
    d.appendChild(img);
    if (!isAtiva) d.addEventListener('click', async () => { estado.contas = await window.mang0.trocarConta(c.uuid); montarContas(); });
    return d;
  };
  const adicionar = () => {
    const d = el('div', 'pessoa add');
    d.appendChild(el('div', 'nome', 'Adicionar conta'));
    const img = el('img'); img.src = 'https://mc-heads.net/body/MHF_Steve/190'; d.appendChild(img);
    d.appendChild(el('div', 'mais', '+'));
    d.addEventListener('click', login);
    return d;
  };

  esquerda.forEach(c => box.appendChild(pessoa(c, false)));
  if (ativaObj) box.appendChild(pessoa(ativaObj, true));
  direita.forEach(c => box.appendChild(pessoa(c, false)));
  if (lista.length < 3) box.appendChild(adicionar());

  $('btnJogar').disabled = !ativaObj;
  if (!ativaObj) status('Entre com a sua conta Microsoft para jogar.');
}

// ---------------------------------------------------------------- versao escolhida

function rotuloPerfil(p) { return `${p.versao}-${p.tipo === 'vanilla' ? 'Vanilla' : 'Fabric'}`; }

function mostrarPerfil() {
  const p = estado.opcoes.perfil;
  $('nomeVersao').textContent = rotuloPerfil(p);
  const comMang0 = p.versao === estado.versaoMod && p.tipo !== 'vanilla';
  $('subVersao').textContent = (comMang0 ? 'Mang0 Client · ' : 'Minecraft · ') + p.versao;
}

async function montarVersoes() {
  if (!versoes) { $('grade').textContent = 'Carregando...'; versoes = await window.mang0.versoes(); }
  document.querySelectorAll('.tipo').forEach(b => b.classList.toggle('ativo', b.dataset.tipo === tipoLista));
  const filtro = $('busca').value.trim();
  const grade = $('grade');
  grade.textContent = '';
  const atual = estado.opcoes.perfil;
  const temFabric = v => { const [a, m] = v.split('.').map(Number); return a !== 1 || m >= 14; };
  versoes.filter(v => (!filtro || v.includes(filtro)) && (tipoLista === 'vanilla' || temFabric(v))).forEach(v => {
    const mang0 = v === estado.versaoMod && tipoLista === 'fabric';
    const b = el('button', 'ver-btn' + (mang0 ? ' mang0' : '') + (atual.versao === v && atual.tipo === tipoLista ? ' ativo' : ''));
    b.appendChild(el('b', '', v));
    b.appendChild(el('small', '', mang0 ? '★ com Mang0 Client' : tipoLista === 'fabric' ? 'Fabric' : 'Vanilla'));
    b.addEventListener('click', async () => {
      estado.opcoes = await window.mang0.salvarOpcoes({ perfil: { versao: v, tipo: tipoLista } });
      mostrarPerfil();
      mostrarTela('jogar');
    });
    grade.appendChild(b);
  });
}
document.querySelectorAll('.tipo').forEach(b => b.addEventListener('click', () => { tipoLista = b.dataset.tipo; montarVersoes(); }));
$('busca').addEventListener('input', () => montarVersoes());

// ---------------------------------------------------------------- servidores

function listaDeServidores() {
  const l = [{ host: estado.parceiro, nome: '★ RoyalCraft', parceiro: true }];
  if (estado.ultimo && estado.ultimo.toLowerCase() !== estado.parceiro) l.push({ host: estado.ultimo, nome: estado.ultimo, sub: 'último servidor' });
  return l;
}

function montarServidores(box) {
  box.textContent = '';
  for (const s of listaDeServidores()) {
    const linha = el('div', 'srv' + (s.parceiro ? ' parceiro' : ''));
    const img = el('img'); img.src = 'logo.png'; linha.appendChild(img);
    const info = el('div', 'info');
    info.appendChild(el('b', '', s.nome));
    const sub = el('small', '', s.parceiro ? 'parceiro · ...' : (s.sub || '') + ' · ...');
    info.appendChild(sub);
    linha.appendChild(info);
    linha.appendChild(el('div', 'play'));
    linha.title = 'Jogar em ' + s.host;
    linha.addEventListener('click', () => jogar(s.host));
    box.appendChild(linha);
    window.mang0.servidorStatus(s.host).then(st => {
      if (st.icone) img.src = st.icone;
      linha.classList.toggle('on', st.online);
      sub.textContent = st.online ? `${st.jogadores} conectados` : 'offline';
    });
  }
}

$('btnEntrarSrv').addEventListener('click', () => { const h = $('novoSrv').value.trim(); if (h) { mostrarTela('jogar'); jogar(h); } });

// ---------------------------------------------------------------- config

function montarConfig() {
  const o = estado.opcoes;
  $('ram').value = o.ram; $('ramTxt').textContent = o.ram + ' GB';
  $('sodium').checked = !!o.sodium;
  const box = $('listaContas');
  box.textContent = '';
  estado.contas.lista.forEach((c, i) => {
    const l = el('div', 'conta-linha');
    const img = el('img'); img.src = `https://mc-heads.net/avatar/${c.uuid}/30`; l.appendChild(img);
    l.appendChild(el('b', '', c.name));
    if (i === estado.contas.ativa) l.appendChild(el('span', 'tag', 'em uso'));
    const rm = el('button', '', 'Remover');
    rm.addEventListener('click', async () => { estado.contas = await window.mang0.removerConta(c.uuid); montarContas(); montarConfig(); });
    l.appendChild(rm);
    box.appendChild(l);
  });
  if (!estado.contas.lista.length) box.appendChild(el('p', 'sub', 'Nenhuma conta ainda.'));
}

$('ram').addEventListener('input', () => { $('ramTxt').textContent = $('ram').value + ' GB'; });
$('ram').addEventListener('change', async () => { estado.opcoes = await window.mang0.salvarOpcoes({ ram: Number($('ram').value) }); });
$('sodium').addEventListener('change', async () => { estado.opcoes = await window.mang0.salvarOpcoes({ sodium: $('sodium').checked }); });
$('btnPasta').addEventListener('click', () => window.mang0.abrirPasta());
$('btnAddConta').addEventListener('click', login);

// ---------------------------------------------------------------- login e jogar

async function login() {
  $('codigo').textContent = '...';
  $('urlLogin').textContent = '';
  $('statusLogin').textContent = 'Pedindo o código...';
  $('modalLogin').hidden = false;
  const r = await window.mang0.login();
  $('modalLogin').hidden = true;
  if (r.ok) status('Bem-vindo, ' + r.name + '!');
  else status(r.erro, null, true);
  await carregar();
}
$('btnCancelar').addEventListener('click', () => { window.mang0.cancelarLogin(); $('modalLogin').hidden = true; });

async function jogar(servidor) {
  $('btnJogar').disabled = true;
  status('Preparando...', null);
  const r = await window.mang0.jogar(servidor || '');
  if (!r.ok) { status(r.erro, null, true); $('btnJogar').disabled = !estado.contas.lista.length; }
  else status(r.servidor ? 'Jogando em ' + r.servidor : 'Jogo aberto. Bom jogo!');
}
$('btnJogar').addEventListener('click', () => jogar(''));

window.mang0.on('codigo', d => { $('codigo').textContent = d.code; $('urlLogin').textContent = d.url; $('statusLogin').textContent = 'Esperando você confirmar...'; });
window.mang0.on('status', d => { status(d.texto, d.p); if (!$('modalLogin').hidden) $('statusLogin').textContent = d.texto; });
window.mang0.on('log', l => { const e = $('log'); e.textContent += l + '\n'; if (e.textContent.length > 200000) e.textContent = e.textContent.slice(-150000); e.scrollTop = e.scrollHeight; });
window.mang0.on('fechou', async code => {
  status(code === 0 ? 'O jogo foi fechado.' : 'O jogo fechou com erro (' + code + '). Veja o Registro.', null, code !== 0);
  await carregar();
});

async function carregar() {
  estado = await window.mang0.estado();
  $('versaoApp').textContent = 'v' + estado.versao;
  montarContas();
  mostrarPerfil();
  montarServidores($('listaServidores'));
  montarConfig();
}

carregar();
