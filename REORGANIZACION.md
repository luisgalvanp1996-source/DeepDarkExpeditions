# DeepDarkExpeditions 0.3.0 — reorganización de paquetes

Esta copia contiene únicamente la reorganización de las clases existentes. Se conserva la versión 0.3.0 y no se agrega lógica nueva.

## Movimientos

- `ConfigManager` → `config`
- `ExpeditionManager` → `expedition`
- `MapManager` → `maps`
- `WorldManager`, `EmptyChunkGenerator`, `DeepDarkBiomeProvider` → `worlds`
- `PortalManager` → `portals`
- `DeepDarkExpeditions` permanece en el paquete raíz.

No se crearon paquetes ni clases vacías para `players`, `rewards`, `storage`, `denizen`, `commands` o `integrations`. Se añadirán cuando exista funcionalidad real.

`plugin.yml` conserva `main: dev.server404.deepdarkexpeditions.DeepDarkExpeditions`; los recursos y los archivos Gradle no se modificaron.

## Estado

La reorganización de fuentes e imports está aplicada. **Todavía no se declara compilada ni validada**: este entorno no tiene Gradle instalado ni acceso a la configuración Gradle del equipo.

## Siguiente prueba en Server2

Desde `A:\proyectos\java\DeepDarkExpeditions` (o la carpeta donde se coloque este proyecto):

```powershell
gradle --no-daemon clean build
```

Si compila, sustituir temporalmente el JAR de Server2, iniciar el servidor y verificar: `/dde version`, `/dde status`, `/dde worlds`, `/dde world status deepdark_a`, `/dde world status deepdark_b`. Después probar carga/descarga con las mismas comprobaciones de 0.3.0. No desplegar todavía en Server PRINCIPAL.
