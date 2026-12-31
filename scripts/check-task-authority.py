#!/usr/bin/env python3
"""Frozen upstream PM authorization shape and task selection fences."""
from pathlib import Path
import subprocess,re
ROOT=Path(__file__).resolve().parents[1]
base='ee4eca4b793311d1f41e10fb0c38b0ba3155e369'
old=subprocess.check_output(['git','show',base+':bridge/src/com/extbridge/daemon/ExtBridge.java'],cwd=ROOT,text=True)
repo=(ROOT/'bridge/src/com/extbridge/daemon/repo/manager/AndroidTaskAuthorityRepository.java').read_text()
domain=(ROOT/'bridge/src/com/extbridge/daemon/domain/TaskAuthorityDomain.java').read_text()
def block(s,name):
    a=re.search(r'^    (?:private static|public) [\w<>?]+ '+name+r'\([^\n]*\)\s*\{',s,re.M);assert a,name
    start=s.index('{',a.start());end=s.index('\n    }',start)+6;return s[start:end]
before=block(old,'isAllowedLaunchTarget')
pm=before[before.index('        try {'):]
after=block(repo,'canLaunchComponent')
assert pm.replace('sCtx.getPackageManager()','ctx.getPackageManager()')==after[after.index('        try {'):]
for value in ('PKG_NAME_PATTERN','CLS_NAME_PATTERN'):
    pat=r'private static final Pattern '+value+r' = (.*);'
    assert re.search(pat,old)[1]==re.search(pat,domain)[1]
assert 'readIntField(t, "persistentId", readIntField(t, "id", -1))' in repo
assert 'new String[]{"getTasks","getRecentTasks"}' in repo
assert domain.index('protectedTask(task.pkg)')<domain.index('expectedPkg!=null')<domain.index('task.displayId==external')<domain.index('blockDisplay0Settings&&')
print('PASS legacy PM activity authorization body and strict task authority ordering/identifier fallbacks')
