"""Run JVM checks and validate the complete Italian/English Android resources."""
import argparse
from pathlib import Path
import runpy
import subprocess
from toolchain import ROOT,java_tool
from check_catalog import verify as verify_catalog

def main():
    parser=argparse.ArgumentParser(description=__doc__)
    parser.add_argument('--jdk',type=Path)
    args=parser.parse_args()
    runpy.run_path(str(ROOT/'app/verify_languages.py'),run_name='__main__')
    source=ROOT/'app/src/it/helioveer/app'
    tests=ROOT/'app/tests/it/helioveer/app'
    output=ROOT/'app/build/test-classes';output.mkdir(parents=True,exist_ok=True)
    names=('AutomationState','SolarSchedule','SolarScene','ThemeTransition','ScheduleSettings','AppearanceSettings','PhoneEventTiming','PhoneTextMatcher','LanguageSettings','CityQuery','NavigationState','OfflineNames')
    files=[str(source/(name+'.java')) for name in names]+[str(p) for p in sorted(tests.glob('*.java'))]
    subprocess.run([java_tool('javac',args.jdk),'-encoding','UTF-8','-d',str(output),*files],check=True)
    for name in ('CoreChecks','LanguageChecks','NavigationChecks','OfflineCatalogChecks','PhoneTextMatcherChecks','SolarSceneChecks'):
        subprocess.run([java_tool('java',args.jdk),'-cp',str(output),'it.helioveer.app.'+name],check=True)
    verify_catalog(java_tool('java',args.jdk),output)

if __name__=='__main__':main()
