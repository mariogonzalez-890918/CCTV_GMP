# Integración oficial de nube — GMP CCTV

Estado: investigación y diagnóstico, no reproducción remota habilitada.
El SDK de video Android Java DoLynk 3.9.0 fue proporcionado para evaluación;
su ZIP coincide con el hash del portal. No se incluyen código ni binarios del
fabricante, claves ni datos de cámaras en el repositorio.

## DMSS / Dahua

Para un producto DoLynk autorizado, la guía SDK 3.9.0 (págs. 132–133)
documenta autenticación de producto, inicialización OpenSdkEngine,
configuración P2P y consulta de dispositivos y canales. La consulta de
dispositivos del producto NO es una garantía de importación de la cuenta DMSS.

1. Esperar revisión de Open Application / Operational Services.
2. Confirmar en el portal el paquete de CCTV/video, método de consentimiento
   del usuario DMSS, permisos de lectura y flujo de credenciales de alcance
   limitado. Confirmar licencia para distribuir el SDK dentro de una APK.
3. Probar la API oficial en Tools / API Debug si está disponible; seleccionar
   el producto y probar la consulta oficial de dispositivos
   `/open-api/api-iot/device/getDeviceList`. No modificar la vinculación actual.
4. Si se necesita un diagnóstico local alternativo, usar la herramienta
   de solo lectura descrita a continuación.
5. Tras comprobar el alcance autorizado, integrar el SDK nativo, probar
   un canal por datos móviles y luego reproducción simultánea con distintas
   marcas. No marcar el proveedor como conectado hasta verificar el resultado.
6. Publicar solo cuando las pruebas reales y los requisitos de firma estable
   estén satisfechos.

### Diagnóstico local opcional

Requiere Python 3.9 o posterior en Windows, macOS o Linux. No requiere una
instalación de servidor, ni Python en el teléfono. Desde la raíz del proyecto:

```powershell
py -3 tools/probar_dolynk.py
```

En Linux/macOS usar `python3 tools/probar_dolynk.py`.

La herramienta realiza dos solicitudes oficiales al servidor regional:
autenticación del producto y consulta de la primera página de dispositivos.
Las claves se introducen localmente sin eco, no se escriben en archivos y
no se imprimen. Usar claves regeneradas, no claves expuestas. Solo devuelve
la cantidad de dispositivos o un error resumido. Una lista vacía no prueba
que las cámaras estén desconectadas: puede indicar falta de autorización,
alcance o servicio de Open Application. No se prueban imágenes ni video.

```shell
python3 -m unittest discover -s tools -p 'test_probar_dolynk.py' -v
```

Las pruebas simulan el transporte HTTP; no usan una cuenta ni prueban
la conectividad real. Si falla, revisar la consola DoLynk; no pegar secretos
ni respuestas privadas en chats, GitHub o archivos de registro.

### Protección de claves

No incorporar la clave secreta de producto en el APK o GitHub, incluso si se
ofusca. Para producción, confirmar la alternativa autorizada del proveedor
(p. ej., credenciales delegadas/cortas); si exige firma de servidor, será
necesario reevaluar el requisito de no tener un servidor propio. La función
de diagnóstico es local y exclusivamente para la persona administradora.

## Otros proveedores

| Marca | Vía oficial | Confirmar |
| --- | --- | --- |
| Tapo | [Tapo Open API/SDK](https://www.tapo.com/tr/blog/350/) · [TP-Link México](https://www.tp-link.com/mx/about-us/contact/) | SDK Android con video cloud para los modelos instalados y método de autorización de cuenta. |
| ArchLive / Uniarch | [EZCloud App SDK](https://global.uniview.com/Topics/EZCloud_Platform/) · [contacto México](https://global.uniview.com/es/About_Us/Contact_Us/) | Acceso P2P a dispositivos ArchLive, autorización de cuenta y requisitos de licencia. |
| Yoosee | [IoT Video](https://yoosee.app/video-iot-platform/) · [programa empresarial](https://www.yoosee.com/business.html) | SDK Android CloudLink P2P para cuentas existentes y permiso de distribución. |

No es posible afirmar compatibilidad de todas las cámaras sin conocer sus
modelos, las capacidades del contrato y el resultado de las pruebas. No
extraer sesiones privadas de las apps instaladas ni sustituir silenciosamente
la visualización remota por RTSP local.
