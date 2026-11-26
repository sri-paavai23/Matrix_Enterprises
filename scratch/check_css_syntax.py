import re

css_path = 'src/main/resources/styles/matrix-desktop.css'
with open(css_path, 'r', encoding='utf-8') as f:
    lines = f.readlines()

print(f"Total lines: {len(lines)}")

# Check unmatched braces
open_braces = 0
for i, line in enumerate(lines, 1):
    open_braces += line.count('{')
    open_braces -= line.count('}')
    if open_braces < 0:
        print(f"Error: unmatched closing brace at line {i}")
if open_braces != 0:
    print(f"Error: total open braces mismatch: {open_braces}")
else:
    print("Braces match: OK")

# Check declarations
in_rule = False
current_selector = ""
current_props = {}
duplicates = []

for i, line in enumerate(lines, 1):
    stripped = line.strip()
    if '{' in stripped:
        in_rule = True
        current_selector = stripped.split('{')[0].strip()
        current_props = {}
    elif '}' in stripped:
        in_rule = False
    elif in_rule and ':' in stripped:
        prop = stripped.split(':')[0].strip()
        if prop in current_props:
            duplicates.append((current_selector, prop, current_props[prop], i))
        current_props[prop] = i

print("Duplicate properties within same rule block:", len(duplicates))
for d in duplicates:
    print("  ", d)

