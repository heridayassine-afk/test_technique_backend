"""Check that two translations of a Markdown doc share the same skeleton.

Compares, in order: heading levels, Mermaid block count, and table row references
(BR-/RG-, F-, T-, O-, L-). French RG-xx is mapped to English BR-xx.

Usage: python3 -I doc_parity.py <doc.md> <translation.md>
"""
import re
import sys

REF = re.compile(r"^\| ~*((?:BR|RG|F|T|O|L)-\d+)")


def skeleton(path: str) -> list[str]:
    items = []
    with open(path, encoding="utf-8") as handle:
        for line in handle:
            heading = re.match(r"^(#{1,4}) ", line)
            if heading:
                items.append(heading.group(1))
            elif line.startswith("```mermaid"):
                items.append("mermaid")
            else:
                ref = REF.match(line)
                if ref:
                    items.append(ref.group(1).replace("RG-", "BR-"))
    return items


def main(english: str, french: str) -> int:
    en, fr = skeleton(english), skeleton(french)
    if en == fr:
        print(f"OK: same structure ({sum(i.startswith('#') for i in en)} headings, "
              f"{en.count('mermaid')} diagrams, {sum('-' in i for i in en)} references)")
        return 0
    for index, (left, right) in enumerate(zip(en, fr)):
        if left != right:
            print(f"Mismatch at item {index}: {english} has {left!r}, {french} has {right!r}")
            break
    else:
        print(f"Different lengths: {len(en)} vs {len(fr)} items")
    return 1


if __name__ == "__main__":
    sys.exit(main(sys.argv[1], sys.argv[2]))
