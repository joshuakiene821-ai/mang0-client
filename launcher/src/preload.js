const { contextBridge, ipcRenderer } = require('electron');

contextBridge.exposeInMainWorld('mang0', {
  estado: () => ipcRenderer.invoke('estado'),
  salvarOpcoes: o => ipcRenderer.invoke('salvar-opcoes', o),
  login: () => ipcRenderer.invoke('login'),
  cancelarLogin: () => ipcRenderer.invoke('cancelar-login'),
  sair: () => ipcRenderer.invoke('sair'),
  jogar: servidor => ipcRenderer.invoke('jogar', servidor),
  abrirPasta: () => ipcRenderer.invoke('abrir-pasta'),
  on: (canal, fn) => {
    if (['codigo', 'status', 'log', 'fechou'].includes(canal)) ipcRenderer.on(canal, (_e, d) => fn(d));
  }
});
