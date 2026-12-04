// NVE · cliente: Enhanced Celestials 1.x abre un aviso de EC2 en cada entrada al mundo; lo cancelamos.
// Rhino no deja llamar getClass(): el toString() por defecto de Screen es "paquete.Clase@hash", alcanza para reconocerla.
// Todo va en try/catch: una excepción acá cierra el juego (pasa dentro de Minecraft.setScreen).
// Ojo con Rhino: un const/let dentro de un try en un handler que se llama varias veces tira "redeclaration".
NativeEvents.onEvent('net.neoforged.neoforge.client.event.ScreenEvent$Opening', e => {
  try {
    if (String(e.getNewScreen()).indexOf('EC2AnnouncementScreen') >= 0) e.setCanceled(true)
  } catch (err) {
    console.error('NVE screen: ' + err)
  }
})
