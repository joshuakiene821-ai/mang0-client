const $ = id => document.getElementById(id);
let estado = null;

function mostrarTela(nome) {
  document.querySelectorAll('.tela').forEach(t => { t.hidden = t.id !== nome; });
  document.querySelectorAll('.aba').forEach(a => a.classList.toggle('ativa', a.dataset.tela === nome));
}
document.querySelectorAll('.aba').forEach(a => a.addEventListener('click', () => mostrarTela(a.dataset.tela)));

function status(texto, p, erro) {
  const s = $('status');
  s.textContent = texto || '';
  s.classList.toggle('erro', !!erro);
  $('barra').hidden = p === undefined || p === null || erro;
  if (typeof p === 'number') $('barraCheia').style.width = Math.round(p * 100) + '%';
}

function mostrarConta(conta) {
  $('semConta').hidden = !!conta;
  $('comConta').hidden = !conta;
  if (conta) {
    $('nome').textContent = conta.name;
    $('avatar').src = `https://mc-heads.net/avatar/${conta.uuid}/36`;
  }
  $('btnJogar').disabled = !conta;
}

async function carregar() {
  estado = await window.mang0.estado();
  mostrarConta(estado.conta);
  const o = estado.opcoes;
  $('ram').value = o.ram; $('ramTxt').textContent = o.ram + ' GB';
  $('sodium').checked = !!o.sodium;
  $('entrarUltimo').checked = !!o.entrarUltimo;
  $('ultimoTxt').textContent = estado.ultimo || 'nenhum ainda';
  $('parceiroTxt').textContent = estado.parceiro + ' · parceiro';
  $('versao').textContent = 'Launcher v' + estado.versao;
  const escolha = !o.entrarUltimo ? 'nenhum' : (estado.ultimo ? 'ultimo' : 'parceiro');
  document.querySelector(`input[name=srv][value=${escolha}]`).checked = true;
  if (!estado.conta) status('Entre com a conta Microsoft para jogar.');
}

$('ram').addEventListener('input', () => { $('ramTxt').textContent = $('ram').value + ' GB'; });
$('ram').addEventListener('change', () => window.mang0.salvarOpcoes({ ram: Number($('ram').value) }));
$('sodium').addEventListener('change', () => window.mang0.salvarOpcoes({ sodium: $('sodium').checked }));
$('entrarUltimo').addEventListener('change', () => window.mang0.salvarOpcoes({ entrarUltimo: $('entrarUltimo').checked }));
$('btnPasta').addEventListener('click', () => window.mang0.abrirPasta());

$('btnLogin').addEventListener('click', async () => {
  $('codigo').textContent = '...';
  $('statusLogin').textContent = 'Pedindo o código...';
  $('modalLogin').hidden = false;
  const r = await window.mang0.login();
  $('modalLogin').hidden = true;
  if (r.ok) { status('Bem-vindo, ' + r.name + '!'); await carregar(); }
  else status(r.erro, null, true);
});
$('btnCancelar').addEventListener('click', () => { window.mang0.cancelarLogin(); $('modalLogin').hidden = true; });
$('btnSair').addEventListener('click', async () => { await window.mang0.sair(); await carregar(); });

$('btnJogar').addEventListener('click', async () => {
  const escolha = document.querySelector('input[name=srv]:checked').value;
  let servidor = '';
  if (escolha === 'ultimo') servidor = estado.ultimo || '';
  if (escolha === 'parceiro') servidor = estado.parceiro;
  $('btnJogar').disabled = true;
  status('Preparando...', null);
  const r = await window.mang0.jogar(servidor);
  if (!r.ok) { status(r.erro, null, true); $('btnJogar').disabled = false; }
  else status(r.servidor ? 'Jogando em ' + r.servidor : 'Jogo aberto. Bom jogo!');
});

window.mang0.on('codigo', d => { $('codigo').textContent = d.code; $('urlLogin').textContent = d.url; $('statusLogin').textContent = 'Esperando você confirmar...'; });
window.mang0.on('status', d => { status(d.texto, d.p); if ($('modalLogin').hidden === false) $('statusLogin').textContent = d.texto; });
window.mang0.on('log', l => { const el = $('log'); el.textContent += l + '\n'; if (el.textContent.length > 200000) el.textContent = el.textContent.slice(-150000); el.scrollTop = el.scrollHeight; });
window.mang0.on('fechou', async code => { $('btnJogar').disabled = false; status(code === 0 ? 'O jogo foi fechado.' : 'O jogo fechou com erro (' + code + '). Veja a aba Registro.', null, code !== 0); await carregar(); });

carregar();
