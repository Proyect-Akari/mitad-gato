"""Imita generateContent para probar la charla y los encargos sin clave ni conexión."""
import json
from http.server import BaseHTTPRequestHandler, HTTPServer


class Falso(BaseHTTPRequestHandler):
    def do_POST(self):
        cuerpo = json.loads(self.rfile.read(int(self.headers["Content-Length"])))
        ok = bool(cuerpo["contents"]) and bool(cuerpo["systemInstruction"]) and self.headers["x-goog-api-key"] == "prueba"
        print("pedido", self.path, "correcto" if ok else "incompleto", flush=True)
        dicho = cuerpo["contents"][-1]["parts"][0]["text"]
        if "mesa" in dicho:
            respuesta = {"dice": "Voy.", "acciones": [
                {"tipo": "juntar", "objetivo": "madera", "cantidad": 2},
                {"tipo": "fabricar", "objetivo": "mesa", "cantidad": 1},
                {"tipo": "dar", "objetivo": "mesa", "cantidad": 1}]}
        else:
            respuesta = {"dice": "Te sigo.", "acciones": [{"tipo": "seguir"}]}
        texto = json.dumps(respuesta)
        salida = json.dumps({"candidates": [{"content": {"parts": [{"text": texto}]}}]}).encode()
        self.send_response(200 if ok else 400)
        self.send_header("Content-Type", "application/json")
        self.send_header("Content-Length", str(len(salida)))
        self.end_headers()
        self.wfile.write(salida)


HTTPServer(("127.0.0.1", 8765), Falso).serve_forever()
