# Demo scenarios

One runnable scenario per pattern: steps to follow and what you should see.

Start the backend (see the README) and the frontend, and open http://localhost:5173. The demo users are:

| User | Email | Role |
|---|---|---|
| Omar | `omar@nexa.home` | owner |
| Mona | `mona@nexa.home` | member |
| Cleaner | `cleaner@nexa.home` | guest |

- All tabs of one browser share the same login. To use two users at once, open each in a different browser or a private window.
- The steps assume fresh demo data (the README says how to reset it).

## Abstract Factory (Yassin)

Log in as Omar.

1. Open **Devices** and click **Add device**. Pick **VoltHome**: **Power plug** can be picked and **Climate** is disabled. Pick **LumaX**: **Climate** is disabled with "Not made by LumaX". Each factory says which kinds it makes.
2. Pick **VoltHome**, then **Power plug**. Name it `Kettle Plug`, choose **Kitchen · Floor 1**, enter `2000` as the rated load and click **Add Kettle Plug**. The new card appears under **Kitchen** and is OFF.
3. Turn on the switch on its card: the status is ONLINE and it shows 2,000 W.

## Adapter (Yassin)

The same controls work on devices from different vendors, even though their SDKs are different. Log in as Omar and open **Devices**.

1. **Living Floor Lamp** (VoltHome): turn it on and drag the brightness to 60%. It shows 5 W (60% of 8 W).
2. **Living Ceiling Light** (LumaX): drag the brightness to 50%. It shows 6 W (50% of 12 W).
3. **Living Room AC** (ThermaCore): press **-** until the setpoint is 22.5°. Each press is half a degree.

## Proxy (Adam)

Use two browsers: Cleaner in one and Omar in the other. Cleaner is a guest with the Kitchen and Living lights only, 07:00 to 23:59 Cairo time, so run this inside those hours.

1. As Cleaner, on the **Dashboard**, turn the **Kitchen Light** off: it works.
2. Still as Cleaner, the **TV Plug** says "Not shared with guests" and **Bedroom** is under **Other rooms**: the guest's limits are applied.
3. As Omar, open **Household**, go to **Guest permissions · Cleaner**, set the time window to 02:00 to 02:01 and click **Save permissions**. As Cleaner, without refreshing the page, switch the **Kitchen Light**: an **Access denied** message says "guest access is only allowed 02:00 to 02:01" and the light does not change.
4. As Omar, set the time window back to 07:00 to 23:59 and save. Refresh Cleaner's page: the lights can be used again.

## Composite (Nejar)

The home is one tree (home, floors, rooms, groups, devices), and the same button works on a floor and on a room, however deep the devices are. Log in as Omar.

1. Open the **Dashboard**. **Maadi Apartment** shows **Floor 1** (Living Room, Kitchen) and **Floor 2** (Bedroom). Every floor and room has a power button.
2. Open **Rooms** and pick **Living Room**. Click **New group**, name it `Lights`, tick **Living Ceiling Light** and click **Create group**. Open the options (⋯) of **Lights**, click **Add subgroup**, name it `Lamps`, tick **Living Floor Lamp** and click **Create subgroup**.
3. Back on the **Dashboard**, click **Turn off room** on **Living Room**: every device in the room is OFF, including the two lights inside the groups.
4. Click **Turn off floor** on **Floor 1**: every device of the Living Room and the Kitchen is OFF. It is one command, so **Undo “Turn off Floor 1”** at the top of the page brings both rooms back.

## Command (Nejar)

Every action is a command, so it can be undone, redone and read in the history. Log in as Omar, and do the Undo and Redo steps on the **Dashboard** without leaving the page.

1. Open **Devices** and turn the **Kitchen Light** off. On the **Dashboard**, click **Undo “Turn off Kitchen Light”**: the light is on again. Click **Redo “Turn off Kitchen Light”**: it is off again.
2. Open **Scenes** and click **Run** on **Movie Night**. On the **Dashboard**: the Kitchen Light is off, the Living Ceiling Light is at 20%, the Living Floor Lamp is on at 30% and the TV Plug is on.
3. Click **Undo “Movie Night”**: all of its steps are reversed together. Click **Redo “Movie Night”**: the whole scene runs again.
4. Open **Command history**: every action above is one row, newest first, with who ran it.

## Observer (Basma)

Every sensor reading goes to one `SensorHub`, and each observer reacts to it in its own way. Log in as Omar. To send a reading, open **Devices**, click the sensor's name and use **Demo tools › Simulate a reading**.

1. *Alert observer.* On **Kitchen Motion Sensor**, send metric `battery`, value `10`. **Alerts** shows a WARNING "Kitchen Motion Sensor battery is low (10%)".
2. *Rule observer.* On **Living Temperature Probe**, send metric `temperature`, value `28`. The rule **Cool the living room** runs: **Automations › Rule history** shows `temperature = 28.0` with result SUCCESS.
3. *Subscription observer.* As Mona, in another browser, open **Living Temperature Probe** and turn on **Follow this device**. As Omar, send `29`: Mona's value on **My subscriptions** changes live.

## Builder (Basma)

`RuleBuilder` assembles a rule step by step, and only `build()` creates the `Rule`, after checking that nothing required is missing. Log in as Omar and open **Automations**. The rule uses a time range, so run this between 18:00 and 23:59 Cairo time.

1. Click **New rule** and name it `Kitchen night light`. **WHEN:** **Sensor reading**, sensor **Kitchen Motion Sensor**, metric `motion`, operator `>`, threshold `0`.
2. **IF:** **Add condition › Time range**, from 18:00 to 23:59. **THEN:** **Add action**, **Kitchen Light**, **Turn on**. Set **Cooldown** to 30 seconds and click **Create rule**.
3. In **Devices**, turn the **Kitchen Light** off, then send metric `motion`, value `1` from the motion sensor's **Demo tools**. The light turns on, and **Rule history** shows SUCCESS.
4. Open the rule, remove its only action and click **Save rule**: "Add at least one action."

## Strategy (Sorour)

Log in as Omar.

1. Open **Energy**: there is a card for **Comfort**, **Eco** and **Away**, and Comfort is ACTIVE.
2. Click **Switch to Eco**, then open **Devices**: the Living Room AC setpoint is 26.0° (it was 24.0°) and the Living Ceiling Light is at 60% (it was 80%).
3. Back on **Energy**, **Compare policies · per day** shows how much Eco and Away save against Comfort, in kWh and EGP.
4. Click **Switch to Away**, then open **Devices**: every light, AC and plug is off except the Fridge Plug.
5. Open **Command history** and click **Undo** on **Energy policy → Away**: the devices are back and the active policy is Eco again.

## State (Sorour)

Log in as Omar, open **Devices** and click **Bedroom AC**.

1. The status is FAULT, with "Needs attention: compressor not responding". The power switch is disabled.
2. In **Demo tools**, click **Reconnect**: the AC is OFF and the switch can be used again. Turn it on: ONLINE.
3. Click **Set offline**: OFFLINE, the power draw is 0 W and all controls are disabled.
4. **Status history** lists every change above, newest first. Click **Reconnect** to leave the AC working.

## Chain of Responsibility (Sorour)

Use one browser for Omar (owner) and another for Mona (member).

1. As Omar, open **Devices**, then **Bedroom AC**. In **Demo tools**, click **Reconnect** if it is enabled, then type `compressor stuck` under **Force fault** and click **Force**.
2. **Alerts** has a new CRITICAL alert "Bedroom AC needs attention: compressor stuck", and it is under Omar's bell. Mona's bell does not have it.
3. Wait about 35 seconds without acknowledging it: the alert is ESCALATED, and it is now under Mona's bell too.
4. Click **Set offline**: a WARNING "Bedroom AC is unreachable". Click **Reconnect**: an INFO "Bedroom AC is back to normal", and the earlier alerts are RESOLVED.
