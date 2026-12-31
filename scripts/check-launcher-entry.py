#!/usr/bin/env python3
"""Preserve old desktop PM query, own launcher exclusion and display launch routing."""
from pathlib import Path
import subprocess,re
root=Path(__file__).resolve().parents[1]
old=subprocess.check_output(['git','show','ee4eca4b793311d1f41e10fb0c38b0ba3155e369:helper/src/com/extbridge/helper/LauncherActivity.java'],cwd=root,text=True)
repo=(root/'helper/src/com/extbridge/helper/sky0458/repo/manager/AndroidLauncherRepository.java').read_text()
domain=(root/'helper/src/com/extbridge/helper/sky0458/domain/LauncherDomain.java').read_text()
for literal in ('Intent.ACTION_MAIN','Intent.CATEGORY_LAUNCHER','queryIntentActivities','ResolveInfo.DisplayNameComparator','Han-Latin; NFD; [:Nonspacing Mark:] Remove; NFC','FLAG_ACTIVITY_NEW_TASK','FLAG_ACTIVITY_RESET_TASK_IF_NEEDED','setLaunchDisplayId(0)','setLaunchWindowingMode'):
    assert literal in old and literal in repo,literal
assert 'ManifestComponents.LAUNCHER.equals(cls)' in repo
assert domain.index('int slot=emptySlot(st)')<domain.index('if(b().launchComponent')<domain.index('b().prepareAppLaunch')<domain.index('repo.launchExternal')
print('PASS desktop launcher PM catalog, Han pinyin, explicit display0 settings and daemon/split/ActivityOptions launch priority')
