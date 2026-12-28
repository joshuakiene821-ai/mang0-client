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

/** Java certo para cada versao: 1.20.5+ = 21, 1.17 a 1.20.4 = 17, antigas = 8. */
function javaDaVersao(v) {
  const [, m = 0, p = 0] = v.split('.').map(Number);
  if (m > 20 || (m === 20 && p >= 5) || v.split('.')[0] !== '1') return 21;
  if (m >= 17) return 17;
  return 8;
}

async function ensureJava(root, major, status) {
  const dir = path.join(root, 'runtime', 'java' + major);
  const ja = acharJava(dir);
  if (ja) return ja;
  const plat = process.platform === 'win32' ? 'windows' : process.platform === 'darwin' ? 'mac' : 'linux';
  let arch = process.arch === 'arm64' ? 'aarch64' : 'x64';
  if (major === 8 && plat === 'mac') arch = 'x64'; // Java 8 nao tem versao para Mac M1
  const url = `https://api.adoptium.net/v3/binary/latest/${major}/ga/${plat}/${arch}/jre/hotspot/normal/eclipse`;
  const arq = path.join(root, 'runtime', plat === 'windows' ? `java${major}.zip` : `java${major}.tar.gz`);
  status(`Baixando o Java ${major}...`, 0);
  await download(url, arq, p => status(`Baixando o Java ${major}...`, p));
  status(`Instalando o Java ${major}...`, null);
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

async function ensureFabric(root, versao, status) {
  status('Preparando o Fabric...', null);
  const loaders = await getJson(`https://meta.fabricmc.net/v2/versions/loader/${versao}`);
  if (!loaders.length) throw new Error(`O Fabric nao existe para a ${versao}. Escolha "Vanilla".`);
  const loader = (loaders.find(l => l.loader.stable) || loaders[0]).loader.version;
  const perfil = await getJson(`https://meta.fabricmc.net/v2/versions/loader/${versao}/${loader}/profile/json`);
  const dir = path.join(root, 'versions', perfil.id);
  fs.mkdirSync(dir, { recursive: true });
  fs.writeFileSync(path.join(dir, perfil.id + '.json'), JSON.stringify(perfil, null, 2));
  return perfil.id;
}

// ---------------------------------------------------------------- mods

// mods do Modrinth; guarda num manifesto qual arquivo e de qual mod (para atualizar/remover)
function lerManifesto(modsDir) {
  try { return JSON.parse(fs.readFileSync(path.join(modsDir, '.mang0-mods.json'), 'utf8')); } catch { return {}; }
}
function gravarManifesto(modsDir, m) {
  fs.writeFileSync(path.join(modsDir, '.mang0-mods.json'), JSON.stringify(m, null, 2));
}

async function modModrinth(slug, modsDir, status, versao, man) {
  try {
    const q = `loaders=${encodeURIComponent('["fabric"]')}&game_versions=${encodeURIComponent(JSON.stringify([versao]))}`;
    const versoes = await getJson(`https://api.modrinth.com/v2/project/${slug}/version?${q}`);
    if (!versoes.length) return; // sem versao para esse Minecraft: pula
    const arq = versoes[0].files.find(f => f.primary) || versoes[0].files[0];
    const destino = path.join(modsDir, arq.filename);
    if (man[slug] && man[slug] !== arq.filename) fs.rmSync(path.join(modsDir, man[slug]), { force: true });
    if (!fs.existsSync(destino)) {
      status(`Baixando ${slug}...`, 0);
      await download(arq.url, destino, p => status(`Baixando ${slug}...`, p));
    }
    man[slug] = arq.filename;
  } catch (e) {
    if (slug === 'fabric-api') throw e; // os de desempenho sao opcionais
  }
}

function tirarMod(slug, modsDir, man) {
  if (man[slug]) { fs.rmSync(path.join(modsDir, man[slug]), { force: true }); delete man[slug]; }
}

// pacote de desempenho (todos so mexem no cliente, funcionam em qualquer servidor)
const MODS_FPS = ['sodium', 'lithium', 'ferrite-core', 'entityculling', 'immediatelyfast', 'modernfix', 'dynamic-fps', 'moreculling'];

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

async function ensureMods(gameDir, versao, settings, status) {
  const modsDir = path.join(gameDir, 'mods');
  fs.mkdirSync(modsDir, { recursive: true });
  const man = lerManifesto(modsDir);
  // versoes antigas do launcher baixavam o sodium sem manifesto
  if (!man.sodium) for (const f of fs.readdirSync(modsDir)) if (/^sodium-fabric/.test(f)) fs.rmSync(path.join(modsDir, f), { force: true });
  await modModrinth('fabric-api', modsDir, status, versao, man);
  for (const slug of MODS_FPS) {
    if (settings.sodium) await modModrinth(slug, modsDir, status, versao, man);
    else tirarMod(slug, modsDir, man);
  }
  gravarManifesto(modsDir, man);
  // o Mang0 Client e feito para a 1.21.11
  if (versao === MC_VERSION) await modMang0(modsDir, status);
}

// ---------------------------------------------------------------- versoes

let cacheVersoes = null;
async function listarVersoes() {
  if (cacheVersoes) return cacheVersoes;
  const m = await getJson('https://piston-meta.mojang.com/mc/game/version_manifest_v2.json');
  cacheVersoes = m.versions.filter(v => v.type === 'release').map(v => v.id);
  return cacheVersoes;
}

/** Cada versao + tipo tem a sua pasta (mods, configs e mundos separados). */
function pastaDoPerfil(root, perfil) {
  return path.join(root, 'instances', `${perfil.versao}-${perfil.tipo}`);
}

// ---------------------------------------------------------------- status de servidor

async function statusServidor(host) {
  try {
    const d = await getJson(`https://api.mcsrvstat.us/3/${encodeURIComponent(host)}`);
    return { online: !!d.online, jogadores: d.players ? d.players.online : 0, max: d.players ? d.players.max : 0, icone: d.icon || null };
  } catch { return { online: false, jogadores: 0, max: 0, icone: null }; }
}

// ---------------------------------------------------------------- ultimo servidor

function ultimoServidor(root) {
  try {
    const arq = path.join(pastaDoPerfil(root, { versao: MC_VERSION, tipo: 'fabric' }), 'config', 'mang0client.json');
    const c = JSON.parse(fs.readFileSync(arq, 'utf8'));
    return typeof c.lastServer === 'string' && c.lastServer.trim() ? c.lastServer.trim() : null;
  } catch { return null; }
}

// ---------------------------------------------------------------- jogar

function argsServidor(versao, servidor) {
  if (!servidor) return [];
  const [, m = 0] = versao.split('.').map(Number);
  if (versao.split('.')[0] !== '1' || m >= 20) return ['--quickPlayMultiplayer', servidor];
  const [host, porta = '25565'] = servidor.split(':');
  return ['--server', host, '--port', porta];
}

async function play({ root, account, settings, perfil, servidor, status, log, onClose }) {
  fs.mkdirSync(root, { recursive: true });
  const versao = perfil.versao || MC_VERSION;
  const fabric = perfil.tipo !== 'vanilla';
  const gameDir = pastaDoPerfil(root, { versao, tipo: fabric ? 'fabric' : 'vanilla' });
  fs.mkdirSync(gameDir, { recursive: true });

  const javaPath = await ensureJava(root, javaDaVersao(versao), status);
  let custom;
  if (fabric) {
    custom = await ensureFabric(root, versao, status);
    await ensureMods(gameDir, versao, settings, status);
  }
  const ramMax = Math.max(2, Math.min(Number(settings.ram) || 4, Math.floor(os.totalmem() / 1073741824) - 1));

  const client = new Client();
  client.on('debug', l => log(String(l)));
  client.on('data', l => log(String(l)));
  client.on('progress', p => { if (p && p.total) status(`Baixando o Minecraft ${versao} (${p.type})...`, p.task / p.total); });
  client.on('close', code => onClose(code));

  status(servidor ? `Abrindo o ${versao} e entrando em ${servidor}...` : `Abrindo o ${versao}...`, null);
  const proc = await client.launch({
    root,
    javaPath,
    authorization: {
      access_token: account.accessToken, client_token: account.uuid, uuid: account.uuid, name: account.name,
      user_properties: '{}', meta: { type: 'msa', demo: false }
    },
    version: custom ? { number: versao, type: 'release', custom } : { number: versao, type: 'release' },
    memory: { max: ramMax + 'G', min: '1G' },
    customLaunchArgs: argsServidor(versao, servidor),
    overrides: { detached: false, gameDirectory: gameDir }
  });
  if (!proc) throw new Error('O Minecraft nao abriu. Veja o Registro.');
  return { servidor };
}

module.exports = { play, ultimoServidor, listarVersoes, statusServidor };
