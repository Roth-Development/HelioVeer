"""Check all Android dictionaries and their format contracts before building."""
from pathlib import Path
import re
import xml.etree.ElementTree as ET

ROOT=Path(__file__).resolve().parent
LOCALES=('values','values-it','values-de')

def strings(folder):
    elements=ET.parse(ROOT/'res'/folder/'strings.xml').getroot().findall('string')
    result={node.attrib['name']:node.text or '' for node in elements}
    assert len(result)==len(elements),f'Duplicate string resource in {folder}'
    return result

def verify():
    dictionaries={folder:strings(folder) for folder in LOCALES}
    canonical=dictionaries['values']
    placeholders=re.compile(r'%(?:\d+\$)?[-#+ 0,(]*\d*(?:\.\d+)?[a-zA-Z]')
    sources='\n'.join(path.read_text(encoding='utf-8') for path in (ROOT/'src').rglob('*.java'))
    references=set(re.findall(r'(?<![\w.])R\.string\.(\w+)',sources))
    for folder,entries in dictionaries.items():
        missing=canonical.keys()-entries.keys()
        extra=entries.keys()-canonical.keys()
        assert not missing and not extra,f'Incomplete language dictionary in {folder}: missing={sorted(missing)}, extra={sorted(extra)}'
        for key in canonical:
            assert entries[key].strip().strip('"').strip(),f'Empty resource in {folder}: {key}'
            assert sorted(placeholders.findall(canonical[key]))==sorted(placeholders.findall(entries[key])),f'Format mismatch in {folder}: {key}'
        missing_refs=references-entries.keys()
        assert not missing_refs,f'Missing resources in {folder}: {sorted(missing_refs)}'
    print(f'PASS: {len(canonical)} English/Italian/German resources; matching placeholders and source references',flush=True)
    return len(canonical)

if __name__=='__main__':verify()
