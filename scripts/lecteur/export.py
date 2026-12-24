"""Écrit le modèle pour Klémo : par couche, les biais, les échelles, puis les poids sur un octet, rangés par sortie.

    python scripts/lecteur/export.py DOSSIER
"""
import pathlib, pickle, sys, numpy as np
MODEL = pathlib.Path(__file__).resolve().parents[2]/'app/src/main/res/raw/ink_reader.bin'
def quantize(w, axis):
    s = np.maximum(np.abs(w).max(axis=axis, keepdims=True), 1e-9)/127; return np.clip(np.round(w/s), -127, 127).astype(np.int8), s
def export(params, path):
    out = b''; back = []
    for i, (w, b) in enumerate(params):
        w = np.asarray(w)
        if w.ndim == 4: o = w.transpose(3, 2, 0, 1)                                 # sortie, entrée, ligne, colonne
        else: o = w.reshape(3, 3, 40, -1).transpose(3, 2, 0, 1)
        q, s = quantize(o.reshape(o.shape[0], -1), 1)
        out += np.asarray(b, '<f4').tobytes() + s.astype('<f4').tobytes() + q.tobytes()
        r = (q*s).reshape(o.shape); back.append(((r.transpose(2, 3, 1, 0) if w.ndim == 4 else r.transpose(2, 3, 1, 0).reshape(w.shape)).astype(np.float32), np.asarray(b)))
    open(path, 'wb').write(out); return back
if __name__ == '__main__':
    export(pickle.load(open(sys.argv[1]+'/params.pkl', 'rb')), MODEL); print(MODEL.stat().st_size, 'octets')
