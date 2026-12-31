# RAOfflineProxy

SleepManager can automatically stop **RAOfflineProxy** during sleep and restore it on wake. If RAOfflineProxy is still caching, waiting for its next cache window or has pending RetroAchievements awards to process, SleepManager keeps the proxy and Wi-Fi available until it is safe to stop them, for 5 minutes at most. After that, or when SleepManager is not allowed to control RAOfflineProxy, the proxy is left running and Wi-Fi turns off as chosen.

For reliable background restart on Android 12+, set RAOfflineProxy **Battery usage** to **Unrestricted**:

**Settings → Apps → RAOfflineProxy → Battery usage → Unrestricted**

RAOfflineProxy **v2.0.0-alpha1 or newer** exposing Automation API v1, v2 or v3 is supported by SleepManager 0.8.1 and newer.

See the [official Automation API documentation](https://github.com/misantronic/RAOfflineProxy/blob/main/docs/automation-api.md).
