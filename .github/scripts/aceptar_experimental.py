"""Marca como aceptada la advertencia de ajustes experimentales del mundo de prueba."""
import gzip, sys

ruta = sys.argv[1]
datos = gzip.open(ruta).read()
nombre = b'confirmedExperimentalSettings'
etiqueta = b'\x01' + len(nombre).to_bytes(2, 'big') + nombre
if etiqueta in datos:
    datos = datos.replace(etiqueta + b'\x00', etiqueta + b'\x01')
else:
    inicio = b'\x0a\x00\x04Data'
    assert inicio in datos
    datos = datos.replace(inicio, inicio + etiqueta + b'\x01', 1)
gzip.open(ruta, 'wb').write(datos)
