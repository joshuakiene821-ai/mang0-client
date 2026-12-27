const { contextBridge, ipcRenderer } = require('electron');

contextBridge.exposeInMainWorld('mang0', {
  estado: () => ipcRenderer.invoke('estado'),
  versoes: () => ipcRenderer.invoke('versoes'),
  servidorStatus: host => ipcRenderer.invoke('servidor-status', host),
  salvarOpcoes: o => ipcRenderer.invoke('salvar-opcoes', o),
  login: () => ipcRenderer.invoke('login'),
  cancelarLogin: () => ipcRenderer.invoke('cancelar-login'),
  trocarConta: uuid => ipcRenderer.invoke('trocar-conta', uuid),
  removerConta: uuid => ipcRenderer.invoke('remover-conta', uuid),
  jogar: servidor => ipcRenderer.invoke('jogar', servidor),
  abrirPasta: () => ipcRenderer.invoke('abrir-pasta'),
  on: (canal, fn) => {
    if (['codigo', 'status', 'log', 'fechou'].includes(canal)) ipcRenderer.on(canal, (_e, d) => fn(d));
  }
});
