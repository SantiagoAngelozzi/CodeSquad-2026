#!/usr/bin/env python3
import urllib.request
import json
import sys

SUPABASE_URL = "https://yribuxzgggvnfaeghesv.supabase.co"
SUPABASE_ANON_KEY = "eyJhbGciOiJIUzI1NiIsInR5cCI6IkpXVCJ9.eyJpc3MiOiJzdXBhYmFzZSIsInJlZiI6InlyaWJ1eHpnZ2d2bmZhZWdoZXN2Iiwicm9sZSI6ImFub24iLCJpYXQiOjE3ODgyMDQ4NDQsImV4cCI6MjEwMzc4MDg0NH0.MCHc94edANX7rapMhPWdgiTBnQVx1nOFGyEP2Nk1o6M"

HEADERS = {
    "apikey": SUPABASE_ANON_KEY,
    "Authorization": f"Bearer {SUPABASE_ANON_KEY}",
    "Accept": "application/json"
}

PALABRAS_CLAVE_POSTRE = [
    "postre", "torta", "flan", "helado", "dulce", "brownie",
    "tiramisu", "cheesecake", "volcan", "panqueque", "chocotorta", "budin"
]

def fetch_table(table_name):
    url = f"{SUPABASE_URL}/rest/v1/{table_name}?select=*&order=nombre.asc"
    req = urllib.request.Request(url, headers=HEADERS)
    try:
        with urllib.request.urlopen(req) as resp:
            return json.loads(resp.read().decode())
    except Exception as e:
        print(f"Error al consultar {table_name}: {e}")
        return []

def es_postre(item):
    texto = f"{item.get('nombre', '')} {item.get('descripcion', '')}".lower()
    return any(k in texto for k in PALABRAS_CLAVE_POSTRE)

def main():
    print("=" * 70)
    print("  VERIFICACIÓN DE CARTA - SABORES RESTAURANTE")
    print("=" * 70)
    
    platos_raw = fetch_table("platos")
    bebidas_raw = fetch_table("bebidas")

    comidas = [p for p in platos_raw if not es_postre(p)]
    postres = [p for p in platos_raw if es_postre(p)]

    print(f"\n🥘 COMIDAS SALADAS ({len(comidas)} registradas en Supabase):")
    for i, c in enumerate(comidas, 1):
        print(f"  {i:2d}. {c.get('nombre')} - ${c.get('precio'):,.2f} | {c.get('tiempo_elaboracion_min')} min")
        print(f"      Desc: {c.get('descripcion')}")
        print(f"      Fotos: {'✓' if c.get('foto1_url') else '✗'} | {'✓' if c.get('foto2_url') else '✗'} | {'✓' if c.get('foto3_url') else '✗'}")

    print(f"\n🍰 POSTRES ({len(postres)} registrados en Supabase):")
    for i, p in enumerate(postres, 1):
        print(f"  {i:2d}. {p.get('nombre')} - ${p.get('precio'):,.2f} | {p.get('tiempo_elaboracion_min')} min")
        print(f"      Desc: {p.get('descripcion')}")
        print(f"      Fotos: {'✓' if p.get('foto1_url') else '✗'} | {'✓' if p.get('foto2_url') else '✗'} | {'✓' if p.get('foto3_url') else '✗'}")

    print(f"\n🍷 BEBIDAS ({len(bebidas_raw)} registradas en Supabase):")
    for i, b in enumerate(bebidas_raw, 1):
        print(f"  {i:2d}. {b.get('nombre')} - ${b.get('precio'):,.2f} | {b.get('tiempo_elaboracion_min')} min")
        print(f"      Desc: {b.get('descripcion')}")
        print(f"      Fotos: {'✓' if b.get('foto1_url') else '✗'} | {'✓' if b.get('foto2_url') else '✗'} | {'✓' if b.get('foto3_url') else '✗'}")

    print("\n" + "=" * 70)
    print(f"RESUMEN: {len(comidas)} Comidas, {len(postres)} Postres, {len(bebidas_raw)} Bebidas. Total: {len(comidas) + len(postres) + len(bebidas_raw)} productos.")
    print("=" * 70)

if __name__ == "__main__":
    main()
