#!/usr/bin/env python3
"""Generate only the explicit UI phrase catalog. User/provider strings are never inputs.

Append phrases to catalog.tsv (source key, Dutch, English); encode embedded newlines
as literal \\n. Run with --check for a read-only consistency/placeholder check.
"""
from pathlib import Path
import argparse
import json
import re
import xml.sax.saxutils as xml

HERE = Path(__file__).resolve().parent
TOOLKIT = HERE.parent

def outputs():
    rows = {}
    for line in (HERE / 'catalog.tsv').read_text().splitlines():
        if not line or line.startswith('#'):
            continue
        source, nl, en = (value.replace('\\n', '\n') for value in line.split('\t'))
        if source in rows:
            raise ValueError('Duplicate source key: ' + source)
        placeholders = lambda value: sorted(re.findall(r'%[0-9]+\$[sd]', value))
        if placeholders(nl) != placeholders(en):
            raise ValueError('Mismatched placeholders: ' + source)
        rows[source] = (nl, en)
    items = list(rows.items())
    result = {}
    for folder, column in [('values-nl', 0), ('values', 1)]:
        lines = ['<resources>']
        for n, (_, translations) in enumerate(items):
            value = xml.escape(translations[column]).replace("'", "\\'").replace('"', '\\"').replace('\n', '\\n')
            value = re.sub(r'^ +| +$', lambda match: '\\u0020' * len(match.group(0)), value)
            extra = ' formatted="false"' if '%' in value and not re.search(r'%[0-9]+\$[sd]', value) else ''
            lines.append(f' <string name="locale_{n}"{extra}>{value}</string>')
        lines.append('</resources>')
        result[TOOLKIT / 'src/main/res' / folder / 'locale.xml'] = '\n'.join(lines) + '\n'
    aliases = [line.split('\t') for line in (HERE / 'aliases.tsv').read_text().splitlines() if line and not line.startswith('#')]
    named = ''.join('  ' + json.dumps(source, ensure_ascii=False).replace('$', '\\$') + ' to R.string.' + resource + ',\n' for source, resource in aliases)
    entries = named + ',\n'.join('  ' + json.dumps(source, ensure_ascii=False).replace('$', '\\$') + ' to R.string.locale_' + str(n) for n, (source, _) in enumerate(items))
    result[TOOLKIT / 'src/main/java/nl/tader/toolkit/LocaleCatalog.kt'] = 'package nl.tader.toolkit\n\n/** Explicit UI-owned source phrases. Never applied to document/message text. */\ninternal object LocaleCatalog {\n val ids=mapOf(\n' + entries + '\n )\n}\n'
    return result

if __name__ == '__main__':
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument('--check', action='store_true')
    args = parser.parse_args()
    stale = []
    for path, value in outputs().items():
        if args.check:
            if not path.exists() or path.read_text() != value:
                stale.append(str(path))
        else:
            path.write_text(value)
    if stale:
        raise SystemExit('Regenerate locale catalog: ' + ', '.join(stale))
    print('Locale catalog and English/Dutch placeholders are consistent')
