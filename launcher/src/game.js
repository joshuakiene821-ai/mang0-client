// Baixa Java 21, Fabric, mods e abre o Minecraft.
const fs = require('fs');
const path = require('path');
const os = require('os');
const { Readable } = require('stream');
const { pipeline } = require('stream/promises');
const AdmZip = require('adm-zip');
const tar = require('tar');
const { Client } = require('minecraft-launcher-core');
const { MC_VERSION, GITHUB_REPO } = require('./config');

const UA = { 'User-Agent': 'Mang0Client-Launcher/1.0 (github.com/' + GITHUB_REPO + ')' };

async function getJson(url) {
  const r = await fetch(url, { headers: { ...UA, Accept: 'application/json' } });
  if (!r.ok) throw new Error(`Falha ao acessar ${url} (${r.status})`);
  return r.json();
}

async function download(url, dest, onProgress) {
  fs.mkdirSync(path.dirname(dest), { recursive: true });
  const r = await fetch(url, { headers: UA, redirect: 'follow' });
  if (!r.ok || !r.body) throw new Error(`Falha ao baixar ${url} (${r.status})`);
  const total = Number(r.headers.get('content-length') || 0);
  let feito = 0;
  const tmp = dest + '.part';
  const corpo = Readable.fromWeb(r.body);
  corpo.on('data', c => { feito += c.length; if (onProgress && total) onProgress(feito / total); });
  await pipeline(corpo, fs.createWriteStream(tmp));
  fs.renameSync(tmp, dest);
}

// ---------------------------------------------------------------- Java 21

function acharJava(dir) {
  if (!fs.existsSync(dir)) return null;
  const nome = process.platform === 'win32' ? 'javaw.exe' : 'java';
  const fila = [dir];
  while (fila.length) {
    const d = fila.shift();
    for (const e of fs.readdirSync(d, { withFileTypes: true })) {
      const p = path.join(d, e.name);
      if (e.isDirectory()) fila.push(p);
      else if (e.name === nome && path.basename(path.dirname(p)) === 'bin') return p;
    }
  }
  return null;
}

async function ensureJava(root, status) {
  const dir = path.join(root, 'runtime', 'java21');
  const ja = acharJava(dir);
  if (ja) return ja;
  const plat = process.platform === 'win32' ? 'windows' : process.platform === 'darwin' ? 'mac' : 'linux';
  const arch = process.arch === 'arm64' ? 'aarch64' : 'x64';
  const url = `https://api.adoptium.net/v3/binary/latest/21/ga/${plat}/${arch}/jre/hotspot/normal/eclipse`;
  const arq = path.join(root, 'runtime', plat === 'windows' ? 'java21.zip' : 'java21.tar.gz');
  status('Baixando o Java 21...', 0);
  await download(url, arq, p => status('Baixando o Java 21...', p));
  status('Instalando o Java 21...', null);
  fs.mkdirSync(dir, { recursive: true });
  if (arq.endsWith('.zip')) new AdmZip(arq).extractAllTo(dir, true);
  else await tar.x({ file: arq, cwd: dir });
  fs.rmSync(arq, { force: true });
  const java = acharJava(dir);
  if (!java) throw new Error('Nao achei o Java depois de instalar.');
  if (process.platform !== 'win32') fs.chmodSync(java, 0o755);
  return java;
}

// ---------------------------------------------------------------- Fabric

async function ensureFabric(root, status) {
  status('Preparando o Fabric...', null);
  const loaders = await getJson(`https://meta.fabricmc.net/v2/versions/loader/${MC_VERSION}`);
  const loader = (loaders.find(l => l.loader.stable) || loaders[0]).loader.version;
  const perfil = await getJson(`https://meta.fabricmc.net/v2/versions/loader/${MC_VERSION}/${loader}/profile/json`);
  const dir = path.join(root, 'versions', perfil.id);
  fs.mkdirSync(dir, { recursive: true });
  fs.writeFileSync(path.join(dir, perfil.id + '.json'), JSON.stringify(perfil, null, 2));
  return perfil.id;
}

// ---------------------------------------------------------------- mods

async function modModrinth(slug, modsDir, prefixo, status) {
  const q = `loaders=${encodeURIComponent('["fabric"]')}&game_versions=${encodeURIComponent(JSON.stringify([MC_VERSION]))}`;
  const versoes = await getJson(`https://api.modrinth.com/v2/project/${slug}/version?${q}`);
  if (!versoes.length) return;
  const arq = versoes[0].files.find(f => f.primary) || versoes[0].files[0];
  const destino = path.join(modsDir, arq.filename);
  if (fs.existsSync(destino)) return;
  for (const f of fs.readdirSync(modsDir)) if (f.startsWith(prefixo) && f !== arq.filename) fs.rmSync(path.join(modsDir, f), { force: true });
  status(`Baixando ${slug}...`, 0);
  await download(arq.url, destino, p => status(`Baixando ${slug}...`, p));
}

async function modMang0(modsDir, status) {
  const rels = await getJson(`https://api.github.com/repos/${GITHUB_REPO}/releases?per_page=30`);
  for (const r of rels) {
    const a = (r.assets || []).find(x => /^mang0-client-.*\.jar$/.test(x.name) && !x.name.includes('sources'));
    if (!a) continue;
    const destino = path.join(modsDir, a.name);
    if (fs.existsSync(destino) && fs.statSync(destino).size === a.size) return;
    for (const f of fs.readdirSync(modsDir)) if (/^mang0-client-.*\.jar$/.test(f)) fs.rmSync(path.join(modsDir, f), { force: true });
    status('Atualizando o Mang0 Client...', 0);
    await download(a.browser_download_url, destino, p => status('Atualizando o Mang0 Client...', p));
    return;
  }
}

async function ensureMods(root, settings, status) {
  const modsDir = path.join(root, 'mods');
  fs.mkdirSync(modsDir, { recursive: true });
  await modModrinth('fabric-api', modsDir, 'fabric-api', status);
  if (settings.sodium) await modModrinth('sodium', modsDir, 'sodium', status);
  else for (const f of fs.readdirSync(modsDir)) if (f.startsWith('sodium')) fs.rmSync(path.join(modsDir, f), { force: true });
  await modMang0(modsDir, status);
}

// ---------------------------------------------------------------- ultimo servidor

function ultimoServidor(root) {
  try {
    const c = JSON.parse(fs.readFileSync(path.join(root, 'config', 'mang0client.json'), 'utf8'));
    return typeof c.lastServer === 'string' && c.lastServer.trim() ? c.lastServer.trim() : null;
  } catch { return null; }
}

// ---------------------------------------------------------------- jogar

async function play({ root, account, settings, status, log, onClose }) {
  fs.mkdirSync(root, { recursive: true });
  const javaPath = await ensureJava(root, status);
  const fabricId = await ensureFabric(root, status);
  await ensureMods(root, settings, status);

  const servidor = settings.entrarUltimo ? (settings.servidor || ultimoServidor(root)) : settings.servidor;
  const args = servidor ? ['--quickPlayMultiplayer', servidor] : [];
  const ramMax = Math.max(2, Math.min(Number(settings.ram) || 4, Math.floor(os.totalmem() / 1073741824) - 1));

  const client = new Client();
  client.on('debug', l => log(String(l)));
  client.on('data', l => log(String(l)));
  client.on('progress', p => {
    if (p && p.total) status(`Baixando o Minecraft (${p.type})...`, p.task / p.total);
  });
  client.on('close', code => onClose(code));

  status(servidor ? `Abrindo o jogo e entrando em ${servidor}...` : 'Abrindo o jogo...', null);
  const proc = await client.launch({
    root,
    javaPath,
    authorization: {
      access_token: account.accessToken,
      client_token: account.uuid,
      uuid: account.uuid,
      name: account.name,
      user_properties: '{}',
      meta: { type: 'msa', demo: false }
    },
    version: { number: MC_VERSION, type: 'release', custom: fabricId },
    memory: { max: ramMax + 'G', min: '1G' },
    customLaunchArgs: args,
    overrides: { detached: false }
  });
  if (!proc) throw new Error('O Minecraft nao abriu. Veja o registro.');
  return { servidor };
}

module.exports = { play, ultimoServidor };
