# Forge Edit (ForgeSDK) — Indev 0.0.06

**Forge Edit** es un proyecto independiente, comunitario y de código abierto para Android cuyo objetivo es llevar un entorno de creación 3D inspirado en **Roblox Studio** directamente a dispositivos móviles.

> **Aviso importante:** Este proyecto NO está desarrollado, respaldado, patrocinado ni afiliado oficialmente con Roblox Corporation. Todas las marcas y nombres pertenecen a sus respectivos propietarios. Forge Edit nunca solicita contraseñas ni cookies `.ROBLOSECURITY`.

## Características actuales (`Indev 0.0.06`)
- **Autenticación oficial Roblox OAuth 2.0 (PKCE):** inicio de sesión seguro en el navegador con servidor local de callback (`http://localhost:48291/callback`), carga de perfil real, avatar y experiencias del usuario.
- **Interfaz Studio 2026 adaptada a Android horizontal:** menús desplegables (`Archivo`, `Plugins`, `Ayuda`), barra lateral plegable, `Inicio` con saludo dinámico, `Recorrido rápido`, `Mis experiencias recientes`, `Plantillas`, `Descubre Studio`, `Agentes MCP` (`MCP` + `Permisos`) y sección `Info`.
- **Editor 3D WebGL interactivo:**
  - Baseplate cuadriculado procedural con niebla atmosférica y `SpawnLocation`.
  - Cámara táctil libre (joystick virtual, giro 360° y controles de altura).
  - Creación de `Parts`, `Explorer (v0.11)` y `Properties` editables en tiempo real.
  - Herramientas `Move` / `Scale` (ejes RGB), selector de `Color` y materiales procedurales (`SmoothPlastic`, `Neon`, `Metal`, `Wood`, `Brick`, `Grid`).
- **Creator Store Toolbox en vivo:** búsqueda real en `apis.roblox.com` con nombres e imágenes oficiales.

## Estructura del proyecto
- `AndroidManifest.xml` — Configuración del paquete, orientación horizontal y deep link OAuth 2.0.
- `src/com/forgeedit/preview/MainActivity.java` — Host Android inmersivo, puente OAuth 2.0 PKCE, servidor local de callback, consulta de perfil/experiencias y Creator Store Toolbox.
- `assets/index.html` — Interfaz completa de Studio, motor 3D WebGL, configuración, idiomas (`ES / EN / PT`) y controles táctiles.
- `assets/` — Tipografía geométrica offline, miniaturas de plantillas y `WidgetIcons`.
- `res/` — Estilos de pantalla completa e ícono de la aplicación.

## Comunidad y Creador
- **Creador:** [Alex (Roblox ID: 10829754229)](https://www.roblox.com/es/users/10829754229/profile)
- **Discord oficial:** [discord.gg/4C47zdafqJ](https://discord.gg/4C47zdafqJ)

## Licencia
Publicado bajo la licencia [MIT](LICENSE).
