#!/usr/bin/env python3
"""Diagnóstico local de solo lectura para un producto DoLynk propio.

No instala servicios, no modifica cámaras y no almacena credenciales.
Introduce únicamente las claves de tu producto autorizado en tu equipo.
"""
import getpass
import hashlib
import hmac
import json
import re
import secrets
import string
import sys
import time
import urllib.error
import urllib.request
import uuid
import warnings

HOSTS = {
    "open-api-or.dolynkcloud.com",
    "open-api-sg.dolynkcloud.com",
    "open-api-fk.dolynkcloud.com",
    "open.cloud-dahua.com",
}
TOKEN_PATH = "/open-api/api-base/auth/getAppAccessToken"
DEVICES_PATH = "/open-api/api-iot/device/getDeviceList"


def signature(ak, sk, timestamp, nonce, token=None, body=""):
    if token is None:
        message = ak + timestamp + nonce + "POST"
    else:
        # Cuerpo JSON compacto: el protocolo Java firma SHA-512 hexadecimal
        # en minúsculas y devuelve HMAC-SHA512 en mayúsculas.
        compact = re.sub(r"\s", "", body)
        digest = hashlib.sha512(compact.encode("utf-8")).hexdigest()
        message = ak + token + timestamp + nonce + "POST\n" + digest
    return hmac.new(sk.encode("utf-8"), message.encode("utf-8"),
                    hashlib.sha512).hexdigest().upper()


class NoRedirect(urllib.request.HTTPRedirectHandler):
    def redirect_request(self, *args, **kwargs):
        return None


class DiagnosticError(Exception):
    pass


def response_data(response, operation):
    if not isinstance(response, dict):
        raise DiagnosticError(f"{operation}: formato de respuesta inesperado.")
    if response.get("success") is not True:
        # No mostrar cuerpos de error que puedan contener datos privados.
        code = str(response.get("code", ""))
        safe_code = code if re.fullmatch(r"[A-Za-z0-9_-]{1,32}", code) else "no disponible"
        raise DiagnosticError(f"{operation}: no autorizado o error de API (código {safe_code}).")
    data = response.get("data")
    if not isinstance(data, dict):
        raise DiagnosticError(f"{operation}: la API no devolvió datos válidos.")
    return data


class DoLynk:
    def __init__(self, host, product_id, ak, sk, account, opener=None):
        if host not in HOSTS:
            raise DiagnosticError("Servidor no incluido en la lista oficial del SDK.")
        self.host, self.product_id = host, product_id
        self.ak, self.sk, self.account = ak, sk, account
        self.opener = opener if opener is not None else urllib.request.build_opener(
            NoRedirect()
        )

    def post(self, path, body="", token=None):
        if path not in (TOKEN_PATH, DEVICES_PATH):
            raise DiagnosticError("Operación no permitida en el diagnóstico.")
        ts = str(time.time_ns() // 1_000_000)
        nonce = "".join(secrets.choice(string.ascii_letters + string.digits)
                        for _ in range(32))
        headers = {
            "Content-Type": "application/json",
            "AccessKey": self.ak,
            "Timestamp": ts,
            "Nonce": nonce,
            "X-TraceId-Header": str(uuid.uuid4()),
            "ProductId": self.product_id,
            "Version": "V1" if token is None else "v1",
            "AppAccessToken": self.ak if token is None else token,
            "Sign": signature(self.ak, self.sk, ts, nonce, token, body),
        }
        if token is not None:
            headers.update({"Method": "POST", "Account": self.account})
        request = urllib.request.Request("https://" + self.host + path,
                                         data=body.encode("utf-8"),
                                         headers=headers, method="POST")
        try:
            with self.opener.open(request, timeout=25) as response:
                raw = response.read(8 * 1024 * 1024 + 1)
            if len(raw) > 8 * 1024 * 1024:
                raise DiagnosticError("Respuesta demasiado grande.")
            return json.loads(raw)
        except urllib.error.HTTPError as e:
            raise DiagnosticError(f"Servidor respondió HTTP {e.code}.") from None
        except (urllib.error.URLError, TimeoutError, OSError):
            raise DiagnosticError("No se pudo establecer la conexión HTTPS.") from None
        except (UnicodeError, ValueError):
            raise DiagnosticError("El servidor no devolvió JSON válido.") from None

    def count_devices(self):
        auth = response_data(self.post(TOKEN_PATH), "Autenticación")
        token = auth.get("appAccessToken")
        if not isinstance(token, str) or not token:
            raise DiagnosticError("Autenticación: no se recibió un token válido.")
        print("Autenticación de producto: OK")
        data = response_data(self.post(
            DEVICES_PATH, '{"pageNum":1,"pageSize":"20"}', token),
            "Consulta de dispositivos")
        total = data.get("totalRows")
        groups = data.get("pageData")
        if groups is None and total == 0:
            groups = []
        if not isinstance(groups, list):
            raise DiagnosticError("Consulta: formato de lista inesperado.")
        count = 0
        for group in groups:
            if not isinstance(group, dict) or not isinstance(group.get("deviceList"), list):
                raise DiagnosticError("Consulta: formato de grupo inesperado.")
            count += len(group["deviceList"])
        return total if type(total) is int and total >= count else None, count


def main():
    print("GMP CCTV - prueba local DoLynk (solo lectura)")
    print("Usa las claves regeneradas de tu producto; no las compartas ni guardes.")
    try:
        host = input("Servidor API [open-api-or.dolynkcloud.com]: ").strip().lower()
        host = host.removeprefix("https://").rstrip("/") or "open-api-or.dolynkcloud.com"
        product = input("Product ID: ").strip()
        account = input("Account (cuenta registrada en DoLynk): ").strip()
        with warnings.catch_warnings():
            warnings.simplefilter("error", getpass.GetPassWarning)
            ak = getpass.getpass("Access Key (oculta): ").strip()
            sk = getpass.getpass("Secret Access Key (oculta): ").strip()
        if not all((product, account, ak, sk)):
            raise DiagnosticError("Completa los datos del producto.")
        total, first = DoLynk(host, product, ak, sk, account).count_devices()
        print("Consulta de dispositivos: OK")
        print(f"Dispositivos en primera página: {first}")
        if total is not None:
            print(f"Total reportado: {total}")
        print("No se muestran seriales, tokens, cámaras ni datos privados.")
        print("Esto verifica la lista del producto; no confirma video ni vinculación DMSS.")
        return 0
    except (DiagnosticError, getpass.GetPassWarning) as exc:
        print(f"Prueba detenida: {exc}", file=sys.stderr)
        return 1
    except (KeyboardInterrupt, EOFError):
        print("\nPrueba cancelada.", file=sys.stderr)
        return 1


if __name__ == "__main__":
    raise SystemExit(main())
