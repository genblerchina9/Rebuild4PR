import sys, re, os

dir_path = 'D:/Rebuild4PR/docs/reportFiles20190114'
files = [f for f in os.listdir(dir_path) if f.endswith('.rpx') and '_arg' not in f and not f.endswith('.rpxbak')]

for fname in sorted(files):
    fpath = os.path.join(dir_path, fname)
    with open(fpath, 'rb') as f:
        data = f.read()

    # Extract ASCII strings (>= 4 chars)
    ascii_strings = [s.decode('ascii') for s in re.findall(rb'[\x20-\x7e]{4,}', data)]

    full_text = data.decode('latin-1')

    # Find SQL statements
    sqls = []
    for m in re.finditer(r'\bSELECT\b', full_text, re.IGNORECASE):
        start = m.start()
        chunk = full_text[start:start+3000]
        chunk_clean = re.sub(r'[^\x20-\x7e]', ' ', chunk)
        chunk_clean = re.sub(r'\s+', ' ', chunk_clean).strip()
        if 'FROM' in chunk_clean.upper() and len(chunk_clean) > 40:
            # Keep unique SQLs
            short = chunk_clean[:500]
            if short not in sqls:
                sqls.append(short)

    # Find table names from SQL
    tables = set()
    for sql in sqls:
        for tm in re.finditer(r'(?:FROM|JOIN)\s+([a-zA-Z_]\w*(?:\.\w+)*)', sql, re.IGNORECASE):
            t = tm.group(1)
            upper = t.upper()
            if upper not in ('SELECT', 'WHERE', 'AND', 'OR', 'SET', 'INTO', 'VALUES', 'ON', 'AS', 'NOT', 'IN', 'IS', 'NULL', 'EXISTS', 'BY', 'GROUP', 'ORDER', 'HAVING', 'DUAL'):
                tables.add(t)

    # Find parameters (arg1, arg2 etc)
    args = sorted(set(s for s in ascii_strings if re.match(r'^arg\d+$', s)))

    # Find ds1.XXX column references
    columns = sorted(set(s for s in ascii_strings if re.match(r'^ds\d+\.\w+$', s)))

    # Find Chinese text via UTF-8 byte scanning - optimized
    chinese_texts = []
    i = 0
    while i < len(data) - 2:
        b = data[i]
        if 0xe4 <= b <= 0xe9:
            seq = bytearray()
            j = i
            while j < len(data) - 2:
                if 0xe4 <= data[j] <= 0xe9 and (data[j+1] & 0xc0) == 0x80 and (data[j+2] & 0xc0) == 0x80:
                    seq.extend(data[j:j+3])
                    j += 3
                elif 0x20 <= data[j] < 0x7f:
                    seq.append(data[j])
                    j += 1
                else:
                    break
            if len(seq) >= 6:
                try:
                    decoded = seq.decode('utf-8')
                    if re.search(r'[一-鿿]{2,}', decoded):
                        clean = decoded.strip()
                        if clean not in chinese_texts:
                            chinese_texts.append(clean)
                except:
                    pass
            i = j + 1
        else:
            i += 1

    print('=' * 80)
    print(f'FILE: {fname}')
    if chinese_texts:
        print(f'CHINESE: {chinese_texts[:25]}')
    print(f'COLUMNS: {columns[:20]}')
    print(f'TABLES: {sorted(tables)}')
    print(f'ARGS: {args}')
    if sqls:
        for i, sql in enumerate(sqls[:4]):
            print(f'SQL[{i}]: {sql[:400]}')
    else:
        print('NO SQL FOUND')
    print()
