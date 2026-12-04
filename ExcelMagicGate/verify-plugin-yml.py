#!/usr/bin/env python3
"""Build acceptance check (added Nov 30, 2026, rebuild of 0.3.6):
extract plugin.yml from the built jar and parse it with a real YAML
parser (PyYAML safe_load), the same class of parse Bukkit's
PluginDescriptionFile performs. Fails the build if the descriptor
does not parse. Usage: verify-plugin-yml.py <jar>"""
import sys, zipfile, yaml
jar = sys.argv[1]
with zipfile.ZipFile(jar) as z:
    raw = z.read('plugin.yml')
d = yaml.safe_load(raw)
assert d['name'] == 'ExcelMagicGate', d.get('name')
print(f"YAML-PARSE OK: {jar} plugin.yml parses; name={d['name']} version={d['version']}")
