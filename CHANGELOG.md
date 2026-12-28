## GMP CCTV 0.1.2 — Vincular aplicaciones

- Nueva pantalla Vincular con detección local de DMSS, Tapo, ArchLive/Uniarch y Yoosee, sin permisos amplios ni lectura de datos de otras apps.
- Estado por plataforma: instalada/no detectada y cuenta no vinculada hasta disponer del SDK correspondiente.
- Inicio en Vincular si no hay equipos; RTSP directo pasa a ser una opción secundaria.
- Recepción de enlaces RTSP explícitos mediante Compartir de Android, con revisión del usuario antes de guardar cifrado.
- Las invitaciones de nube, ID y sesiones privadas no se importan ni se declaran como vinculados.
- Aún no hay acceso P2P autorizado: es necesario conseguir los SDK y probar video remoto con cada fabricante.

## GMP CCTV 0.1.1 — identidad GMP

- Logo oficial proporcionado por el usuario en el icono de Android y en la cabecera de la aplicación.
- Fondo blanco para mantener el contraste y las proporciones del logo original.
- Publicación automatizada: versión firmada definitiva si se ha configurado una clave estable; en caso contrario, compilación de prueba identificada como preliminar.
- La versión 0.1.0 de prueba utilizaba una firma temporal. Puede ser necesario desinstalarla antes de instalar la primera versión con firma definitiva.
- Integración de nubes/P2P de las cuatro marcas todavía pendiente.

## GMP CCTV 0.1.0 — base de pruebas técnicas

- Visor Android de conexiones RTSP directas H.264 en equipos compatibles.
- Cuadrículas de 1, 4, 9 y 16, ampliación, registro cifrado y edición de equipos.
- Consulta de actualizaciones en GitHub Releases, verificación SHA-256, paquete y firma antes de instalar.
- Nube/P2P de DMSS, Tapo, ArchLive y Yoosee: **pendiente de SDK, autorización y prueba real**.
- No es una versión con compatibilidad remota completa.
