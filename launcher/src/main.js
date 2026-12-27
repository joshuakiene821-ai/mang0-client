const { app, BrowserWindow, ipcMain, shell, safeStorage } = require('electron');
const path = require('path');
const fs = require('fs');
const auth = require('./auth');
const game = require('./game');
const { PARCEIRO } = require('./config');

let win;
let jogando = false;
let cancelarLogin = false;

const ROOT = () => path.join(app.getPath('appData'), '.mang0client');
const ARQ_CONTA = () => path.join(app.getPath('userData'), 'conta.bin');
const ARQ_OPCOES = () => path.join(app.getPath('userData'), 'opcoes.json');

const PADRAO = { ram: 4, sodium: true, entrarUltimo: true, servidor: '' };

function lerOpcoes() {
  try { return { ...PADRAO, ...JSON.parse(fs.readFileSync(ARQ_OPCOES(), 'utf8')) }; } catch { return { ...PADRAO }; }
}
function salvarOpcoes(o) { fs.mkdirSync(path.dirname(ARQ_OPCOES()), { recursive: true }); fs.writeFileSync(ARQ_OPCOES(), JSON.stringify(o, null, 2)); }

// a conta fica criptografada pelo sistema (Windows/Mac/Linux keychain)
function salvarConta(c) {
  const dados = Buffer.from(JSON.stringify(c), 'utf8');
  const bin = safeStorage.isEncryptionAvailable() ? safeStorage.encryptString(dados.toString('utf8')) : dados;
  fs.mkdirSync(path.dirname(ARQ_CONTA()), { recursive: true });
  fs.writeFileSync(ARQ_CONTA(), bin);
}
function lerConta() {
  try {
    const bin = fs.readFileSync(ARQ_CONTA());
    const txt = safeStorage.isEncryptionAvailable() ? safeStorage.decryptString(bin) : bin.toString('utf8');
    return JSON.parse(txt);
  } catch { return null; }
}
function apagarConta() { fs.rmSync(ARQ_CONTA(), { force: true }); }

function mandar(canal, dado) { if (win && !win.isDestroyed()) win.webContents.send(canal, dado); }

/** Garante um token do Minecraft valido (renova com o refresh token quando precisa). */
async function contaValida() {
  const c = lerConta();
  if (!c) return null;
  if (c.mc && c.mc.expiresAt - Date.now() > 5 * 60 * 1000) return c;
  const ms = await auth.refreshMicrosoft(c.refreshToken);
  const mc = await auth.minecraftLogin(ms.access_token);
  const nova = { refreshToken: ms.refresh_token || c.refreshToken, mc };
  salvarConta(nova);
  return nova;
}

function criarJanela() {
  win = new BrowserWindow({
    width: 960, height: 600, minWidth: 820, minHeight: 520,
    backgroundColor: '#0e0e14', title: 'Mang0 Client', autoHideMenuBar: true,
    icon: path.join(__dirname, '..', 'build', 'icon.png'),
    webPreferences: { preload: path.join(__dirname, 'preload.js'), contextIsolation: true, nodeIntegration: false, sandbox: true }
  });
  win.loadFile(path.join(__dirname, 'ui', 'index.html'));
  win.webContents.setWindowOpenHandler(({ url }) => { if (/^https:\/\//.test(url)) shell.openExternal(url); return { action: 'deny' }; });
}

ipcMain.handle('estado', async () => {
  const c = lerConta();
  return {
    conta: c && c.mc ? { name: c.mc.name, uuid: c.mc.uuid } : null,
    opcoes: lerOpcoes(),
    ultimo: game.ultimoServidor(ROOT()),
    parceiro: PARCEIRO,
    versao: app.getVersion()
  };
});

ipcMain.handle('salvar-opcoes', (_e, o) => { salvarOpcoes({ ...lerOpcoes(), ...o }); return lerOpcoes(); });

ipcMain.handle('login', async () => {
  cancelarLogin = false;
  try {
    const dc = await auth.startDeviceLogin();
    mandar('codigo', { code: dc.user_code, url: dc.verification_uri });
    shell.openExternal(dc.verification_uri);
    const ms = await auth.waitDeviceLogin(dc, () => cancelarLogin);
    mandar('status', { texto: 'Entrando no Minecraft...', p: null });
    const mc = await auth.minecraftLogin(ms.access_token);
    salvarConta({ refreshToken: ms.refresh_token, mc });
    return { ok: true, name: mc.name, uuid: mc.uuid };
  } catch (e) {
    return { ok: false, erro: e.message };
  }
});

ipcMain.handle('cancelar-login', () => { cancelarLogin = true; });
ipcMain.handle('sair', () => { apagarConta(); return true; });
ipcMain.handle('abrir-pasta', () => { fs.mkdirSync(ROOT(), { recursive: true }); shell.openPath(ROOT()); });

ipcMain.handle('jogar', async (_e, servidorEscolhido) => {
  if (jogando) return { ok: false, erro: 'O jogo ja esta abrindo.' };
  jogando = true;
  try {
    const conta = await contaValida();
    if (!conta) { jogando = false; return { ok: false, erro: 'Entre com a conta Microsoft primeiro.' }; }
    const opcoes = lerOpcoes();
    // o botao Jogar manda o servidor escolhido na tela ('' = so abrir o jogo)
    if (servidorEscolhido !== undefined) { opcoes.servidor = servidorEscolhido || ''; opcoes.entrarUltimo = false; }
    const r = await game.play({
      root: ROOT(), account: conta.mc, settings: opcoes,
      status: (texto, p) => mandar('status', { texto, p }),
      log: l => mandar('log', l),
      onClose: code => { jogando = false; mandar('fechou', code); if (win && win.isMinimized()) win.restore(); }
    });
    if (win) win.minimize();
    return { ok: true, servidor: r.servidor };
  } catch (e) {
    jogando = false;
    return { ok: false, erro: e.message };
  }
});

app.whenReady().then(criarJanela);
app.on('window-all-closed', () => { if (process.platform !== 'darwin') app.quit(); });
app.on('activate', () => { if (BrowserWindow.getAllWindows().length === 0) criarJanela(); });
