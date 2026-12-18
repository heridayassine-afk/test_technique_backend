"""Print a RED/GREEN line per test case from Gradle's JUnit XML reports.

Usage: python3 -I test_report.py build/test-results/test
"""
import glob
import sys
import xml.etree.ElementTree as ElementTree


def main(report_dir: str) -> int:
    files = sorted(glob.glob(f"{report_dir}/*.xml"))
    if not files:
        print(f"No report found in {report_dir}: did the tests compile and run?")
        return 2

    green = total = 0
    for path in files:
        suite = ElementTree.parse(path).getroot()
        class_name = suite.get("name").split(".")[-1]
        for case in suite.iter("testcase"):
            total += 1
            # Compare with None: an element without children is falsy.
            problem = case.find("failure")
            if problem is None:
                problem = case.find("error")
            if problem is None:
                green += 1
                print(f"GREEN {class_name}.{case.get('name')}")
            else:
                message = (problem.get("message") or problem.get("type") or "").splitlines()[0][:120]
                print(f"RED   {class_name}.{case.get('name')} | {message}")

    print(f"-- {green} green / {total}")
    return 0 if green == total else 1


if __name__ == "__main__":
    sys.exit(main(sys.argv[1] if len(sys.argv) > 1 else "build/test-results/test"))
