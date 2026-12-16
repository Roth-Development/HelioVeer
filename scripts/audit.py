"""Reject private workspace artifacts and credentials from the Git publication set."""
from pathlib import Path
import re
import subprocess
import xml.etree.ElementTree as ET
from toolchain import ROOT

def main():
    result=subprocess.run(['git','-c','safe.directory='+ROOT.as_posix(),'-C',str(ROOT),'ls-files','--cached','-z'],capture_output=True,check=True)
    files=[Path(name) for name in result.stdout.decode('utf-8').split('\0') if name]
    assert files,'Stage the publication files before running the audit.'
    forbidden={'analysis','diagnostic','signing','backups','shared_prefs','.tools','build','__pycache__'}
    suffixes={'.keystore','.jks','.p12','.pfx','.pem','.key','.sqlite','.db','.log','.jsonl','.apk','.aab','.pyc'}
    patterns={
        'GitHub token':rb'\b(?:gh[pousr]_[A-Za-z0-9]{30,}|github_pat_[A-Za-z0-9_]{30,})\b',
        'private key':rb'-----BEGIN (?:[A-Z ]+ )?PRIVATE KEY-----',
        'cloud access key':rb'\b(?:AKIA|ASIA)[A-Z0-9]{16}\b',
        'credential in URL':rb'https?://[^\s/@:]+:[^\s/@]+@',
        'personal Windows path':rb'[A-Za-z]:[\\/]Users[\\/][A-Za-z0-9_.-]+',
        'personal home path':rb'/(?:Users|home)/[A-Za-z0-9_.-]+/',
    }
    for relative in files:
        assert not forbidden.intersection(relative.parts),f'Private artifact: {relative.as_posix()}'
        assert relative.suffix.lower() not in suffixes,f'Private/binary output: {relative.as_posix()}'
        assert not relative.name.startswith('.env'),f'Environment file: {relative.as_posix()}'
        payload=(ROOT/relative).read_bytes()
        for label,pattern in patterns.items():
            assert not re.search(pattern,payload),f'{label} in {relative.as_posix()}'
    android='{http://schemas.android.com/apk/res/android}'
    manifest=ET.parse(ROOT/'app/AndroidManifest.xml').getroot()
    assert manifest.attrib.get('package')=='it.helioveer.app','Official publication must use it.helioveer.app'
    assert manifest.find('application').attrib.get(android+'label')=='@string/app_name','Publication must use the original application label'
    strings=ET.parse(ROOT/'app/res/values/strings.xml').getroot()
    assert strings.find("string[@name='app_name']").text.strip('"')=='HelioVeer','Do not publish the preview application name'
    assert manifest.find('application').attrib.get(android+'debuggable')=='false','Default manifest must disable debugging'
    assert manifest.find('instrumentation') is None,'Do not publish local instrumentation entry points'
    assert not any('LabControlReceiver' in r.attrib.get(android+'name','') for r in manifest.iter('receiver')),'Do not expose laboratory receiver'
    accessibility=ET.parse(ROOT/'app/res/xml/accessibility_service.xml').getroot()
    assert accessibility.attrib.get(android+'packageNames')=='com.google.android.projection.gearhead','Accessibility service must restrict android:packageNames to com.google.android.projection.gearhead'
    print(f'PASS: {len(files)} tracked files audited; no matching credentials/private artifacts; production manifest and accessibility service scope verified')

if __name__=='__main__':main()
