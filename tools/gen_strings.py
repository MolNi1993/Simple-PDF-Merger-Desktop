"""Writes src/main/resources/app/simplepdfmerger/strings/<language>.properties from strings_data.py.

Usage: python3 tools/gen_strings.py          (run from any folder)
The script also checks that every translation uses the same placeholders as the English text.
"""
import os
import re
import sys

HERE = os.path.dirname(os.path.abspath(__file__))
sys.path.insert(0, HERE)
sys.dont_write_bytecode = True
from strings_data import LANGS, S

TARGET = os.path.join(HERE, "..", "src", "main", "resources", "app", "simplepdfmerger", "strings")


def esc(text):
    text = text.replace("\\", "\\\\").replace("\n", "\\n")
    return "\\" + text if text.startswith(" ") else text


english = {key: values[LANGS.index("en")] for key, values in S.items()}
os.makedirs(TARGET, exist_ok=True)
for i, lang in enumerate(LANGS):
    lines = ["# Generated from tools/strings_data.py. Edit the data file, not this file."]
    for key, values in S.items():
        want = sorted(re.findall(r"%\d\$[sd0-9]+", english[key]))
        got = sorted(re.findall(r"%\d\$[sd0-9]+", values[i]))
        assert want == got, (lang, key, want, got)
        lines.append("%s=%s" % (key, esc(values[i])))
    with open(os.path.join(TARGET, lang + ".properties"), "w", encoding="utf-8", newline="\n") as f:
        f.write("\n".join(lines) + "\n")
print(len(S), "texts x", len(LANGS), "languages")
