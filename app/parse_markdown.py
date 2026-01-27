import sys
import os
import json
import re
import yaml
from typing import Any, Dict, List, Optional
from datetime import datetime, date

def default_json_serializer(obj):
    if isinstance(obj, (datetime, date)):
        return obj.isoformat()
    return str(obj)

def parse_markdown_to_ast(md_path: str) -> Dict[str, Any]:
    with open(md_path, encoding='utf-8') as f:
        content = f.read()
    # Intentar parsear como YAML
    try:
        ast = yaml.safe_load(content)
        return ast
    except Exception as e:
        print(f"Error al parsear YAML: {e}")
        sys.exit(1)

def ast_to_json(ast: Dict[str, Any]) -> Dict[str, Any]:
    # Aquí se puede normalizar el AST si es necesario
    # Por ahora, solo lo mapeamos 1:1
    return ast

def main():
    if len(sys.argv) < 2:
        print('Uso: python parse_markdown.py <archivo_markdown>')
        sys.exit(1)
    md_path = sys.argv[1]
    ast = parse_markdown_to_ast(md_path)
    normalized = ast_to_json(ast)
    with open('normalized.json', 'w', encoding='utf-8') as f:
        json.dump(normalized, f, indent=2, ensure_ascii=False, default=default_json_serializer)
    print('Archivo normalized.json generado correctamente.')

if __name__ == '__main__':
    main()
