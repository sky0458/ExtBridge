#!/usr/bin/env python3
"""Actual daemon IPC/security and boot platform ownership; never execute privilege operations."""
from pathlib import Path
root=Path(__file__).resolve().parents[1]/'bridge/src/com/extbridge/daemon'
read=lambda n:(root/n).read_text()
d=read('app/DaemonApplication.java')
peer=read('repo/manager/AndroidDaemonPeerChannel.java')
ctl=read('repo/manager/AndroidDaemonControlServer.java')
priv=read('repo/manager/AndroidShellPrivilege.java')
services=read('repo/manager/AndroidDaemonServices.java')
assert peer.index('if (verifiedUid.getAsInt() <= 0) return;')<peer.index('b.putBinder("cb", callback.get())')<peer.index('transport.isVerifiedHelperProviderOwner()')<peer.index('transport.sendBinderFallbackBroadcast(b)')
assert 'if (token == tok)' in peer and 'tok.linkToDeath(' in peer and 'onDeath.run()' in peer
assert peer.index('if (!trustedCaller.test(senderUid)) return;')<peer.index('needAllowed.test(now)')
assert ctl.index('trustedServer.test(peer.getUid())')<ctl.index('write("SHUTDOWN\\n"')
assert ctl.index('if (cred == null || !trustedCaller.test(cred.getUid()))')<ctl.index('String cmd = br.readLine();')
assert 'new LocalSocketAddress("com.extbridge.daemon.ctl"' in ctl and 'return true; // No command sent' in ctl
assert priv.index('android.system.Os.setgid(2000)')<priv.index('android.system.Os.setuid(2000)')<priv.index('curUid != 2000')<priv.index('System.exit(1)')
assert 'getMethod("setDisplayId", int.class)' in services and 'injectInputEvent' in services and 'replaceContentOnDisplay' in services
assert 'createDaemonBinder()' in d and 'PEER.registerNeedBinder(sysCtx)' in d and 'CONTROL_SERVER.start()' in d
assert 'sHelperProcToken' not in d and 'sCtlServerSocket' not in d and 'class BridgeBinder' not in d
print('PASS actual peer/control socket trust gates, root drop fail-closed and Binder entry composition')
