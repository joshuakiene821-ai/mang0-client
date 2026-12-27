// Login com conta Microsoft -> Xbox Live -> Minecraft (fluxo oficial com "device code").
const { CLIENT_ID } = require('./config');

const MS = 'https://login.microsoftonline.com/consumers/oauth2/v2.0';
const SCOPE = 'XboxLive.signin offline_access';

class LoginError extends Error {}

async function form(url, data) {
  const r = await fetch(url, {
    method: 'POST',
    headers: { 'Content-Type': 'application/x-www-form-urlencoded', Accept: 'application/json' },
    body: new URLSearchParams(data)
  });
  return { status: r.status, body: await r.json().catch(() => ({})) };
}

async function json(url, data, token) {
  const headers = { 'Content-Type': 'application/json', Accept: 'application/json' };
  if (token) headers.Authorization = 'Bearer ' + token;
  const r = await fetch(url, { method: data ? 'POST' : 'GET', headers, body: data ? JSON.stringify(data) : undefined });
  const text = await r.text();
  let body = {};
  try { body = text ? JSON.parse(text) : {}; } catch { body = { raw: text }; }
  return { status: r.status, body };
}

/** Passo 1: pede um codigo para a pessoa digitar no site da Microsoft. */
async function startDeviceLogin() {
  if (!CLIENT_ID || CLIENT_ID.startsWith('COLOQUE')) {
    throw new LoginError('O launcher ainda nao tem o Client ID da Microsoft configurado.');
  }
  const { status, body } = await form(`${MS}/devicecode`, { client_id: CLIENT_ID, scope: SCOPE });
  if (status !== 200) throw new LoginError('A Microsoft recusou o pedido de login: ' + (body.error_description || status));
  return body; // { device_code, user_code, verification_uri, interval, expires_in, message }
}

/** Passo 2: espera a pessoa confirmar no site. */
async function waitDeviceLogin(dc, isCancelled) {
  let interval = (dc.interval || 5) * 1000;
  const fim = Date.now() + (dc.expires_in || 900) * 1000;
  while (Date.now() < fim) {
    if (isCancelled && isCancelled()) throw new LoginError('Login cancelado.');
    await new Promise(r => setTimeout(r, interval));
    const { status, body } = await form(`${MS}/token`, {
      grant_type: 'urn:ietf:params:oauth:grant-type:device_code', client_id: CLIENT_ID, device_code: dc.device_code
    });
    if (status === 200) return body; // { access_token, refresh_token, ... }
    if (body.error === 'authorization_pending') continue;
    if (body.error === 'slow_down') { interval += 5000; continue; }
    if (body.error === 'expired_token') throw new LoginError('O codigo expirou. Tente de novo.');
    if (body.error === 'authorization_declined') throw new LoginError('O login foi recusado.');
    throw new LoginError('Erro no login da Microsoft: ' + (body.error_description || body.error || status));
  }
  throw new LoginError('O codigo expirou. Tente de novo.');
}

async function refreshMicrosoft(refreshToken) {
  const { status, body } = await form(`${MS}/token`, {
    grant_type: 'refresh_token', client_id: CLIENT_ID, refresh_token: refreshToken, scope: SCOPE
  });
  if (status !== 200) throw new LoginError('Sua sessao expirou. Entre de novo com a conta Microsoft.');
  return body;
}

/** Passo 3: troca o token da Microsoft pelo login do Minecraft. */
async function minecraftLogin(msAccessToken) {
  const xbl = await json('https://user.auth.xboxlive.com/user/authenticate', {
    Properties: { AuthMethod: 'RPS', SiteName: 'user.auth.xboxlive.com', RpsTicket: 'd=' + msAccessToken },
    RelyingParty: 'http://auth.xboxlive.com', TokenType: 'JWT'
  });
  if (xbl.status !== 200) throw new LoginError('Falha no login do Xbox Live (' + xbl.status + ').');
  const uhs = xbl.body.DisplayClaims.xui[0].uhs;

  const xsts = await json('https://xsts.auth.xboxlive.com/xsts/authorize', {
    Properties: { SandboxId: 'RETAIL', UserTokens: [xbl.body.Token] },
    RelyingParty: 'rp://api.minecraftservices.com/', TokenType: 'JWT'
  });
  if (xsts.status !== 200) {
    const x = String(xsts.body.XErr || '');
    if (x === '2148916233') throw new LoginError('Essa conta Microsoft nao tem perfil do Xbox. Entre uma vez em xbox.com para criar.');
    if (x === '2148916235') throw new LoginError('O Xbox Live nao esta disponivel no seu pais.');
    if (x === '2148916236' || x === '2148916237') throw new LoginError('Essa conta precisa de verificacao de idade no xbox.com.');
    if (x === '2148916238') throw new LoginError('Conta de menor de idade: um adulto precisa adicionar ela a uma Familia Microsoft.');
    throw new LoginError('Falha no Xbox (XSTS ' + (x || xsts.status) + ').');
  }

  const mc = await json('https://api.minecraftservices.com/authentication/login_with_xbox', {
    identityToken: `XBL3.0 x=${uhs};${xsts.body.Token}`
  });
  if (mc.status === 403) {
    throw new LoginError('A Mojang ainda nao liberou este launcher para logar no Minecraft. Aguarde a aprovacao do app.');
  }
  if (mc.status !== 200) throw new LoginError('Falha no login do Minecraft (' + mc.status + ').');

  const perfil = await json('https://api.minecraftservices.com/minecraft/profile', null, mc.body.access_token);
  if (perfil.status === 404) throw new LoginError('Essa conta nao tem o Minecraft: Java Edition.');
  if (perfil.status !== 200) throw new LoginError('Nao consegui ler o perfil do Minecraft (' + perfil.status + ').');

  return {
    accessToken: mc.body.access_token,
    expiresAt: Date.now() + (mc.body.expires_in || 86400) * 1000,
    uuid: perfil.body.id,
    name: perfil.body.name
  };
}

module.exports = { startDeviceLogin, waitDeviceLogin, refreshMicrosoft, minecraftLogin, LoginError };
