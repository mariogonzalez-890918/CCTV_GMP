# GMP CCTV

Aplicación Android independiente de videovigilancia multimarca. Repositorio único: [CCTV_GMP](https://github.com/mariogonzalez-890918/CCTV_GMP).

## Estado de 0.1.2

**Base de pruebas técnicas, no versión de integración P2P terminada.**

Logo original de GMP integrado en el icono de Android y la cabecera de la aplicación.

- Pantalla Vincular: detección de las cuatro aplicaciones instaladas mediante visibilidad limitada de paquetes; el estado de instalación se distingue del estado de cuenta.
- Importación de enlaces RTSP explícitos compartidos por otras apps mediante Android, con confirmación y cifrado local. Las invitaciones de nube no se importan.
- Visor simultáneo RTSP (H.264, según las capacidades de Media3 y del teléfono).
- Cuadrículas 1, 4, 9 y 16; ampliación individual, audio de una cámara, reconexión.
- Registro manual, título, ubicación y marca; credenciales cifradas con Android Keystore (no se guardan en GitHub).
- Interfaz española, Android 8 o superior.
- Comprobación automática de nuevas versiones al abrir/volver a la app (intervalo mínimo de 15 minutos); comprobación manual en Ajustes.
- Descarga del APK desde GitHub Releases sin entrar al sitio, por HTTPS, SHA-256, package ID, versión y certificado de firma verificados antes de abrir el instalador oficial de Android.
- No usa ni abre las cuatro aplicaciones originales. No copia sus SDK privados.
- No cuenta todavía con grabaciones remotas, PTZ, escaneo QR, descubrimiento ONVIF ni acceso remoto por nube. Estas funciones no se presentan como disponibles.

## Conexión remota (objetivo prioritario)

| Plataforma | Ruta autorizada a evaluar | Estado |
| --- | --- | --- |
| DMSS/Dahua | [DoLynk Developer](https://www.dahuatech.com/products/software/dolynk-cloud/doylnk-product/eco) | Solicitar SDK Android, permisos, licencia y compatibilidad con cuentas y equipos DMSS |
| Tapo | [Tapo Open API / Partner SDK](https://www.tapo.com/tr/blog/350/) | Solicitar integración de video, modelos y autorización de cuenta |
| ArchLive/Uniarch | [Uniview EZCloud](https://global.uniview.com/Topics/EZCloud_Platform/) / [Unisee](https://global-open.uniview.com/) | Confirmar región, modelos ArchLive y App SDK |
| Yoosee | [Programa de integración Gwell](https://www.yoosee.com/business.html) | Solicitar SDK Android vigente y permiso de integración CloudLink P2P |

No sustituir acceso P2P por RTSP sin informar: RTSP funciona solo si se dispone de acceso directo al dispositivo y una transmisión compatible. No abrir sus puertos a Internet. La versión base no requiere servidor adicional para RTSP local, pero no ofrece aún acceso remoto de fabricantes.

Para la prueba autorizada, registrar modelos/firmware sin compartir credenciales, validar individualmente sobre datos móviles y después verificar simultaneidad entre marcas; confirmar que la app funciona sin instalar las apps originales, respetando autenticación, 2FA y permisos.

## Compilar

JDK 17, Android SDK 35, Gradle 8.9. Abrir el proyecto raíz en Android Studio o ejecutar:
```shell
gradle :app:testDebugUnitTest :app:assembleDebug
```
El APK de debug es exclusivamente de pruebas: no debe distribuirse como la versión final, porque su firma puede variar y no será actualizable por una APK con otra firma. GitHub Actions realiza la compilación de pruebas al modificar main.

## Publicar actualizaciones

**Configurar una sola clave de firma estable**, conservada fuera del repositorio y respaldada de manera segura. En Settings → Secrets and variables → Actions crear los cuatro secretos:

- GMP_KEYSTORE_B64: contenido base64 del almacén de claves
- GMP_STORE_PASSWORD
- GMP_KEY_ALIAS
- GMP_KEY_PASSWORD

Nunca subir la clave ni contraseñas a Git. En Windows se puede utilizar [el configurador de firma](tools/CONFIGURAR_FIRMA_WINDOWS.ps1) para guardar los secretos en GitHub Actions sin publicarlos. La clave y contraseña deben conservarse en una copia privada. Ejecutarlo una vez, no en cada actualización.

Para cada nueva versión:
1. Incrementar versionCode, actualizar versionName (tres enteros separados por puntos) en app/build.gradle y actualizar CHANGELOG.md.
2. Hacer commit en main (también se admite una etiqueta vX.Y.Z para una versión firmada).
3. GitHub Actions compila, prueba y valida. Con los cuatro secretos de firma configurados, publica GMP_CCTV.apk en una release estable vX.Y.Z. Si no hay secretos, solo publica una release preliminar prueba-X.Y.Z, con firma de depuración temporal. No sobrescribe releases existentes.
4. Los usuarios reciben el aviso en la app al abrirla, descargan directamente y confirman en el instalador de Android. La primera vez podría ser necesario habilitar la instalación desde GMP CCTV.
5. Los datos permanecen si la firma y el package ID son los mismos. No cambiar la clave. Al pasar de una APK de pruebas con firma temporal a producción, puede requerirse una única desinstalación, que elimina los datos locales. Las preliminares no se ofrecen mediante el actualizador estable.

El actualizador solo acepta releases no preliminares, etiquetas semánticas, el asset exacto GMP_CCTV.apk con digest SHA-256 proporcionado por GitHub, versión superior y certificado idéntico.
