#!/usr/bin/env python3
"""Offline structural checks for EDUCONNECT V8; not an Android compile or device test."""
from pathlib import Path
import re
import sys
import xml.etree.ElementTree as ET

ROOT = Path(__file__).resolve().parents[1]
required = [
    'settings.gradle.kts', 'build.gradle.kts', 'app/build.gradle.kts',
    'app/src/main/AndroidManifest.xml',
    'app/src/main/java/com/educonnect/v8/MainActivity.kt',
    'app/src/main/java/com/educonnect/v8/EduConnectApp.kt',
    'app/src/main/java/com/educonnect/v8/data/AppDatabase.kt',
    'app/src/main/java/com/educonnect/v8/ai/TeacherMbithiService.kt',
    'app/src/main/java/com/educonnect/v8/sync/SyncManager.kt',
]
errors = []
for item in required:
    if not (ROOT / item).is_file():
        errors.append(f'Missing required file: {item}')
for item in ['app/src/main/AndroidManifest.xml', 'app/src/main/res/values/styles.xml']:
    p = ROOT / item
    if p.exists():
        try:
            ET.parse(p)
        except ET.ParseError as exc:
            errors.append(f'Invalid XML {item}: {exc}')
secret_patterns = [
    re.compile(r'AIza[0-9A-Za-z_-]{30,}'),
    re.compile(r'-----BEGIN (?:RSA |EC |OPENSSH )?PRIVATE KEY-----'),
    re.compile(r'(?i)(?:api[_-]?key|bearer[_-]?token)\s*[:=]\s*["\'][^"\']{12,}["\']'),
]
for p in ROOT.rglob('*'):
    if not p.is_file() or '.git' in p.parts or p.suffix.lower() not in {'.kt', '.kts', '.xml', '.properties', '.yml', '.yaml', '.md'}:
        continue
    try:
        content = p.read_text(encoding='utf-8')
    except UnicodeDecodeError:
        continue
    for pattern in secret_patterns:
        if pattern.search(content):
            errors.append(f'Possible hard-coded secret in {p.relative_to(ROOT)}')
            break
if errors:
    print('SOURCE CHECK: FAIL')
    print('\n'.join(f'- {e}' for e in errors))
    sys.exit(1)
print('SOURCE CHECK: PASS')
print(f'Checked {len(required)} required project files and 2 XML resources.')
print('Secret-pattern scan: PASS')
print('Note: this does not replace Gradle compilation, backend integration, or Android device testing.')
