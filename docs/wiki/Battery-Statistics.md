# Battery Statistics

SleepManager tracks battery behavior during sleep sessions and provides both recent and long-term standby information.

- **Last Sleep** — shows the battery change during the most recent sleep session, along with its duration and drain rate.
- **Measured mAh** — when Android exposes charge-counter data, SleepManager can estimate the actual amount of battery used during sleep.
- **Battery Health** — compares reported full-charge capacity with battery design capacity when Android exposes trustworthy values; suspect readings are shown as unavailable rather than as a misleading percentage.
- **Deep Sleep** — shows how much of the sleep session the device spent in deep sleep.
- **7-Day Average** — calculates the average sleep drain rate from eligible recent sleep sessions.
- **Estimated Standby** — estimates how long the device could remain in standby based on the measured average drain.
- **Best / Worst Drain** — shows the best and worst measured standby drain rates from eligible sessions.

Short sleep sessions still appear in **Last Sleep**, but only non-charging sleep sessions of at least **3 hours** are used for long-term averages and standby estimates.

When more precise battery data is available, SleepManager uses it automatically.
