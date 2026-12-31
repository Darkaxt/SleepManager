# Syncthing-Fork

SleepManager can stop Syncthing-Fork before sleep and send **FOLLOW** on wake so Syncthing-Fork can resume according to its own run conditions.

In Syncthing-Fork, enable:

**Settings → Behaviour → Service Control by Broadcast**

Then enable **Syncthing-Fork** in SleepManager, under **Sleep → Sync apps**.

SleepManager uses the version that is installed. If both Syncthing-Fork and its legacy version are installed, choose which one to stop on the same page.
