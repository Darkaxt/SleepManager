# Key Mapper

With **Key Mapper 4.7.0 or newer**, SleepManager can pause active key mappings during sleep and resume them on wake.

- Install or update Key Mapper, then enable **Key Mapper** under **App Integrations** in SleepManager. The integration is **off by default**.
- SleepManager uses Key Mapper's mapping-state broadcasts to check whether mappings are **Running** or **Paused** before taking action.
- If mappings were already paused manually, SleepManager leaves them paused, including after wake.
- If the current mapping state has not yet been reported, SleepManager makes **no automatic pause request**. Open Key Mapper to let it announce its state before testing.
- SleepManager pauses/resumes mappings through Key Mapper's supported interface. It does **not** disable Key Mapper's accessibility service, stop its process or remove mappings.

Only Key Mapper **4.7.0+** exposes the state API needed for this integration. Older versions are not compatible.

See the [technical integration contract](https://github.com/Baggio94/SleepManager/blob/main/docs/keymapper-integration.md).
