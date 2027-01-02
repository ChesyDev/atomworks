"""Makes the other lang files out of tools/translations.

Every line is "English<TAB>translation". A line with {} is a pattern for many names, like "{} Ingot".
It takes the name from its own line, {2} is the optional second form in a third column.
"""
import re

from gen.generator import ROOT

FOLDER = ROOT / 'tools/translations'


def read(path):
    lines = [line.split('\t') for line in path.read_text(encoding='utf-8').splitlines() if line]
    texts = {line[0]: line[1:] for line in lines if '{}' not in line[0]}
    patterns = [(re.compile(re.escape(line[0]).replace(r'\{\}', '(.+)')), line[1]) for line in lines if '{}' in line[0]]
    return texts, patterns


def translate(english, texts, patterns):
    if english in texts:
        return texts[english][0]
    for pattern, text in patterns:
        match = pattern.fullmatch(english)
        if match and match[1] in texts:
            forms = texts[match[1]]
            result = text.replace('{}', forms[0]).replace('{2}', forms[-1])
            return result[:1].upper() + result[1:]
    return None


def translations(lang):
    """Texts without a translation are left out, the game shows them in English."""
    for path in sorted(FOLDER.glob('*.tsv')):
        texts, patterns = read(path)
        result = {key: translate(value, texts, patterns) for key, value in sorted(lang.items())}
        missing = sorted({lang[key] for key, value in result.items() if value is None})
        if missing:
            print('WARNING %s misses %d texts: %s' % (path.stem, len(missing), missing[:5]))
        yield path.stem, {key: value for key, value in result.items() if value is not None}
