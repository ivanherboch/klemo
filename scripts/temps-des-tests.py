"""Quels tests prennent le plus de temps ? À lancer après une suite complète : python3 scripts/temps-des-tests.py [combien]"""

import sys
import xml.etree.ElementTree as ET
from pathlib import Path

RESULTS = Path(__file__).parent.parent / "app/build/test-results/testDebugUnitTest"


def show(title: str, times: list[tuple[float, str]], most: int) -> None:
    print(f"\n{title}")
    for seconds, name in sorted(times, reverse=True)[:most]:
        print(f"{seconds:7.1f} s  {name}")


def main() -> None:
    most = int(sys.argv[1]) if len(sys.argv) > 1 else 15
    classes, tests = [], []
    for file in RESULTS.glob("*.xml"):
        suite = ET.parse(file).getroot()
        classes.append((float(suite.get("time")), suite.get("name").split(".")[-1]))
        tests += [(float(case.get("time")), f"{case.get('classname').split('.')[-1]}.{case.get('name')}") for case in suite.iter("testcase")]
    if not tests:
        sys.exit("Aucun résultat : lancer d'abord ./gradlew :app:testDebugUnitTest")
    print(f"{len(tests)} tests, {sum(seconds for seconds, _ in tests):.0f} s de calcul, réparties sur plusieurs processus")
    show("Par classe", classes, most)
    show("Par test", tests, most)


if __name__ == "__main__":
    main()
