# -*- coding: utf-8 -*-
import os
import re

root = r'd:\Rebuild4PR\miniprogram\src'
# emoji / dingbats / misc symbols often used as icons
pat = re.compile(
    '['
    '\U0001F300-\U0001FAFF'
    '\u2190-\u21FF'
    '\u2300-\u23FF'
    '\u2460-\u24FF'
    '\u2500-\u257F'
    '\u25A0-\u25FF'
    '\u2600-\u27BF'
    '\u2B00-\u2BFF'
    '\uFE0F'
    ']'
)
# keep common punctuation arrows out of report if needed - still report › ‹ etc via separate
arrow_pat = re.compile(r'[›‹＋✓×✕✖⚠]')

for dp, _, fs in os.walk(root):
    for f in fs:
        if not f.endswith(('.vue', '.js')):
            continue
        p = os.path.join(dp, f)
        with open(p, encoding='utf-8') as fh:
            lines = fh.readlines()
        hits = []
        for i, line in enumerate(lines, 1):
            if 'showToast' in line:
                continue
            found = pat.findall(line) + arrow_pat.findall(line)
            if found:
                hits.append((i, ''.join(sorted(set(found))), line.strip()[:120]))
        if hits:
            print(p)
            for h in hits[:15]:
                print(f'  L{h[0]} {h[1]} | {h[2]}')
            if len(hits) > 15:
                print(f'  ... +{len(hits)-15} more')
