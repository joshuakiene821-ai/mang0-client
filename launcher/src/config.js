// ID do app registrado no Azure (App registrations > Application (client) ID).
// Ate a Mojang aprovar esse ID, o login para no passo do Minecraft.
module.exports = {
  CLIENT_ID: process.env.MANG0_CLIENT_ID || 'COLOQUE_O_CLIENT_ID_AQUI',
  MC_VERSION: '1.21.11',
  GITHUB_REPO: 'joshuakiene821-ai/mang0-client',
  PARCEIRO: 'royalcraft.fun'
};
