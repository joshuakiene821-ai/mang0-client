const { app, BrowserWindow, ipcMain, shell, safeStorage } = require('electron');
const path = require('path');
const fs = require('fs');
const auth = require('./auth');
const game = require('./game');
const { PARCEIRO, MC_VERSION } = require('./config');

let win;
let jogando = false;
let cancelarLogin = false;

const ROOT = () => path.join(app.getPath('appData'), '.mang0client');
const ARQ_CONTAS = () => path.join(app.getPath('userData'), 'contas.bin');
const ARQ_OPCOES = () => path.join(app.getPath('userData'), 'opcoes.json');

const PADRAO = { ram: 4, sodium: true, perfil: { versao: MC_VERSION, tipo: 'fabric' } };

function lerOpcoes() {
  try { return { ...PADRAO, ...JSON.parse(fs.readFileSync(ARQ_OPCOES(), 'utf8')) }; } catch { return { ...PADRAO }; }
}
function salvarOpcoes(o) { fs.mkdirSync(path.dirname(ARQ_OPCOES()), { recursive: true }); fs.writeFileSync(ARQ_OPCOES(), JSON.stringify(o, null, 2)); }

// ---------------------------------------------------------------- contas (criptografadas pelo sistema)

function lerContas() {
  try {
    const bin = fs.readFileSync(ARQ_CONTAS());
    const txt = safeStorage.isEncryptionAvailable() ? safeStorage.decryptString(bin) : bin.toString('utf8');
    const d = JSON.parse(txt);
    return { lista: d.lista || [], ativa: d.ativa || 0 };
  } catch { return { lista: [], ativa: 0 }; }
}
function salvarContas(d) {
  const txt = JSON.stringify(d);
  const bin = safeStorage.isEncryptionAvailable() ? safeStorage.encryptString(txt) : Buffer.from(txt, 'utf8');
  fs.mkdirSync(path.dirname(ARQ_CONTAS()), { recursive: true });
  fs.writeFileSync(ARQ_CONTAS(), bin);
}
function publicas(d) {
  return { lista: d.lista.map(c => ({ name: c.mc.name, uuid: c.mc.uuid })), ativa: d.ativa };
}

/** Token do Minecraft valido da conta ativa (renova quando precisa). */
async function contaAtivaValida() {
  const d = lerContas();
  const c = d.lista[d.ativa];
  if (!c) return null;
  if (c.mc.expiresAt - Date.now() > 5 * 60 * 1000) return c.mc;
  const ms = await auth.refreshMicrosoft(c.refreshToken);
  const mc = await auth.minecraftLogin(ms.access_token);
  d.lista[d.ativa] = { refreshToken: ms.refresh_token || c.refreshToken, mc };
  salvarContas(d);
  return mc;
}

function mandar(canal, dado) { if (win && !win.isDestroyed()) win.webContents.send(canal, dado); }

function criarJanela() {
  win = new BrowserWindow({
    width: 1240, height: 700, minWidth: 1000, minHeight: 620,
    backgroundColor: '#101014', title: 'Mang0 Client', autoHideMenuBar: true,
    icon: path.join(__dirname, '..', 'build', 'icon.png'),
    webPreferences: { preload: path.join(__dirname, 'preload.js'), contextIsolation: true, nodeIntegration: false, sandbox: true }
  });
  win.loadFile(path.join(__dirname, 'ui', 'index.html'));
  win.webContents.setWindowOpenHandler(({ url }) => { if (/^https:\/\//.test(url)) shell.openExternal(url); return { action: 'deny' }; });
}

// ---------------------------------------------------------------- IPC

ipcMain.handle('estado', async () => ({
  contas: publicas(lerContas()),
  opcoes: lerOpcoes(),
  ultimo: game.ultimoServidor(ROOT()),
  parceiro: PARCEIRO,
  versaoMod: MC_VERSION,
  versao: app.getVersion()
}));

ipcMain.handle('versoes', async () => {
  try { return await game.listarVersoes(); } catch { return [MC_VERSION]; }
});

ipcMain.handle('servidor-status', (_e, host) => game.statusServidor(host));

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
    const d = lerContas();
    const i = d.lista.findIndex(c => c.mc.uuid === mc.uuid);
    const nova = { refreshToken: ms.refresh_token, mc };
    if (i >= 0) { d.lista[i] = nova; d.ativa = i; } else { d.lista.push(nova); d.ativa = d.lista.length - 1; }
    salvarContas(d);
    return { ok: true, name: mc.name };
  } catch (e) {
    return { ok: false, erro: e.message };
  }
});

ipcMain.handle('cancelar-login', () => { cancelarLogin = true; });

ipcMain.handle('trocar-conta', (_e, uuid) => {
  const d = lerContas();
  const i = d.lista.findIndex(c => c.mc.uuid === uuid);
  if (i >= 0) { d.ativa = i; salvarContas(d); }
  return publicas(d);
});

ipcMain.handle('remover-conta', (_e, uuid) => {
  const d = lerContas();
  d.lista = d.lista.filter(c => c.mc.uuid !== uuid);
  d.ativa = Math.min(d.ativa, Math.max(0, d.lista.length - 1));
  salvarContas(d);
  return publicas(d);
});

ipcMain.handle('abrir-pasta', () => { fs.mkdirSync(ROOT(), { recursive: true }); shell.openPath(ROOT()); });

ipcMain.handle('jogar', async (_e, servidor) => {
  if (jogando) return { ok: false, erro: 'O jogo já está abrindo.' };
  jogando = true;
  try {
    const conta = await contaAtivaValida();
    if (!conta) { jogando = false; return { ok: false, erro: 'Entre com a conta Microsoft primeiro.' }; }
    const opcoes = lerOpcoes();
    const r = await game.play({
      root: ROOT(), account: conta, settings: opcoes, perfil: opcoes.perfil, servidor: servidor || '',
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
