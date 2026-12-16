# Demo scenarios

One runnable scenario per pattern: steps to follow and what you should see.

**Frontend steps** (the default): start the backend (port 8080), then run `npm run dev` in the frontend folder and open
http://localhost:5173. Every seed user's password is `password123`:

| User | Email | Role |
|---|---|---|
| Omar | `omar@nexa.home` | owner |
| Mona | `mona@nexa.home` | member |
| Cleaner | `cleaner@nexa.home` | guest |

- All tabs of one browser share the same login. To use two or three users at once, open each in a different browser or browser profile
  (one of them can be a private window).
- The steps assume fresh seed data. To reset it, stop the backend and delete `backend/data/`.

**API only steps**: a few checks cannot be done on the frontend. They keep their endpoints and say why. Run them in Swagger
(`http://localhost:8080/swagger-ui.html`): log in with `POST /auth/login` as the user in the step, click **Authorize** and paste the token.

## Abstract Factory (Yassin)

Log in as Omar.

1. Open **Devices** and click **Add device**. Pick **VoltHome**: **Power plug** can be picked and **Climate** is disabled.
   Pick **LumaX**: **Climate** is disabled with "Not made by LumaX". Each factory says which kinds it makes.
2. Pick **VoltHome**, then **Power plug**. Name it `Kettle Plug`, choose **Kitchen · Floor 1**, enter `2000` as the rated load and click
   **Add Kettle Plug**. The new card appears under Kitchen and is `OFF`.
3. Turn on the switch on its card: the status is `ONLINE` and it shows 2,000 W.

> **API only:** `POST /homes/home-maadi/devices` with `{ "vendor": "LUMAX", "kind": "CLIMATE", "name": "Test AC", "roomId": "room-kitchen" }`:
> 400 `UNSUPPORTED_DEVICE`.
> **Why not on the frontend:** the kinds a vendor does not make are disabled in the form, so this request cannot be sent.

## Adapter (Yassin)

The same controls work on devices from different vendors, even though their SDKs are different. Log in as Omar and open **Devices**.

1. **Living Floor Lamp** (VoltHome): turn it on and drag the brightness to 60%. It shows 5 W (4.8 W rounded, 60% of 8 W).
2. **Living Ceiling Light** (LumaX): drag the brightness to 50%. It shows 6 W (50% of 12 W).
3. **Living Room AC** (ThermaCore): press **-** until the setpoint is 22.5°. Each press is half a degree.

> **API only:** after step 1, `GET /devices/dev-living-lamp`: `powerWatts` is exactly 4.8.
> **Why not on the frontend:** it rounds watts to whole numbers.

> **Not visible on the frontend or in the API:** the values each SDK receives (`dim 0.6` and 4800 mW for VoltHome, 225 for ThermaCore).
> The adapter converts them before they leave the backend, so show this in the adapter classes.

## Proxy (Adam)

Use two browsers: Cleaner in one and Omar in the other. Cleaner is a guest with the Kitchen and Living lights only, 07:00 to 23:59
Cairo time, so run this inside those hours.

1. As Cleaner, on the **Dashboard**, turn the **Kitchen Light** off: it works and the light is `OFF`.
2. Still as Cleaner, look at what is locked: **TV Plug** says "Not shared with guests", and **Bedroom** is under **Other rooms**.
   Stay on this page and do not refresh it until step 6. It only loads the permissions when it opens or after an action, so in the next
   steps it still offers controls that the Proxy now refuses.
3. *Time window.* As Omar, open **Household**, go to **Guest permissions · Cleaner**, set the time window to 02:00 to 02:01 and click
   **Save permissions**. As Cleaner, switch the **Kitchen Light**: an **Access denied** message says
   "guest access is only allowed 02:00 to 02:01" and the light does not change.
4. *Device.* As Omar, set the window back to 07:00 to 23:59, untick the device **Living Floor Lamp** and save.
   As Cleaner, switch the **Living Floor Lamp**: "guests may not control Living Floor Lamp". The card is then locked.
5. *Room.* As Omar, untick the room **Kitchen** and save. As Cleaner, switch the **Kitchen Light**:
   "guests may not control devices in this room (Kitchen Light)".
6. As Omar, put the permissions back: rooms **Kitchen** and **Living Room**, devices **Kitchen Light**, **Living Ceiling Light** and
   **Living Floor Lamp**, no days selected, 07:00 to 23:59. Save, then refresh Cleaner's page: the lights can be used again.
7. As Omar, open **Devices** and turn the **Bedroom Lamp** off: it works, because owners are not limited. Then click
   **Undo "Turn off Bedroom Lamp"** on the **Dashboard**: the lamp is on again. Undo goes through the Proxy too.

> **API only:** as Cleaner, `POST /homes/home-maadi/scenes/scene-movie-night/run`: `403 ACCESS_DENIED` because of the TV Plug.
> None of the scene's devices change, because the Proxy checks all of them before the first step.
> **Why not on the frontend:** the Scenes page is hidden from guests, so they have no Run button.

> **API only:** as Omar, `POST /devices/dev-bedroom-lamp/off`. As Cleaner, `POST /homes/home-maadi/undo`: `403 ACCESS_DENIED`.
> As Omar the same undo works.
> **Why not on the frontend:** guests have no Undo button and no Command history page.

> **Not visible on the frontend:** the `Access granted` and `ACCESS DENIED` lines for each command. They are in the backend's console.


## Composite (Nejar)

The home is one tree (home, floors, rooms, groups, devices). The same **Turn off** / **Turn on** button works on a floor and on a room, and
the tree gives back every device inside, however deep. Log in as Omar.

1. Open the **Dashboard**. The card **Maadi Apartment** shows **Floor 1** (Living Room, Kitchen) and **Floor 2** (Bedroom), and each room card has
   its devices. Every level has a power button: **Turn off floor** on a floor, **Turn off room** on a room.
2. Open **Rooms** and pick **Living Room**. Click **New group**, name it `Lights`, tick **Living Ceiling Light** and click **Create group**.
   Open the options (**⋯**) of `Lights`, click **Add subgroup**, name it `Lamps`, tick **Living Floor Lamp** and click **Create subgroup**.
   `Lamps` is now a group inside the group `Lights`, inside the room.
3. Back on the **Dashboard**, click **Turn off room** on **Living Room**: every device card in the room is `OFF`, including the two lights that are
   inside the groups. The button now says **Turn on room**.
4. Click **Turn on room**: every device of the room is on again, including the **Living Floor Lamp**, which was off at the start. It is the same
   button whether a device is in a group or not.
5. *Skipped devices.* Click **Turn off floor** on **Floor 2**: the **Bedroom Lamp** is `OFF`. Then click **Turn on floor**: the lamp is on again, but the
   **Bedroom AC** stays `FAULT` and no error is shown. The area action skips what cannot be switched on.
6. *A whole floor.* Click **Turn off floor** on **Floor 1**: the devices of the Living Room and the Kitchen are all `OFF`. It is one command, so
   click **Undo “Turn off Floor 1”** at the top of the page and both rooms are back to what they were.
7. Open **Command history**: each click above is one row (`Turn off Living Room`, `Turn on Living Room`, `Turn off Floor 2`, `Turn on Floor 2`).
   The name of the room or floor is in the command.
8. On **Rooms**, open the options (**⋯**) of `Lights`, click **Delete group** and confirm. The subgroup `Lamps` moves up under the room, and no device
   is deleted: they are all still in **Living Room**.

> **Not visible on the frontend:** there is no power button on a single group or on the whole home, only on floors and rooms. The backend takes
> a group id or the home id too. The watts of each floor and room are added up by the frontend, not by the Composite, and the frontend does not call the
> backend's tree endpoint. Show the `HomeComponent` calls (`devices()`, `powerWatts()`) in the classes.

## Command (Nejar)

Every action is a command, so it can be undone, redone and read in the history. Log in as Omar. Do the Undo and Redo steps on the **Dashboard**
without leaving it: the page remembers what it undid, and it forgets that when you open another page.

1. Open **Devices** and turn the **Kitchen Light** switch off. Open the **Dashboard**: the header has **Undo “Turn off Kitchen Light”**. Click it: the light is
   `ONLINE` again. A button **Redo “Turn off Kitchen Light”** appears. Click **Redo**: the light is off again. Click **Undo** once more to leave it on.
2. *Settings.* On **Devices**, drag the **Living Ceiling Light** brightness to 30% and let go (one command per release). On the **Dashboard** click the
   **Undo** button: the brightness is back at 80%, the value it had before the command.
3. *A scene is one command.* Open **Scenes** and click **Run** on **Movie Night**. Look at the **Dashboard**: the **Kitchen Light** is off, the **Living Ceiling Light** is at 20%,
   the **Living Floor Lamp** is on at 30% and the **TV Plug** is on.
4. Click **Undo “Movie Night”**: all six steps are reversed together. The Kitchen Light is on, the Floor Lamp is off again, the ceiling light is at 80%, and the
   TV Plug stays on because it was already on before the scene. Click **Redo “Movie Night”**: the whole scene runs again.
5. Click **Undo “Movie Night”** again, then click **Turn off room** on the **Bedroom** card. The **Redo** button disappears: a new command ends the old redo chain.
6. *Only what was on comes back.* The Bedroom Lamp is now off. Click **Good Night**: every light and AC that was on is off. Open **Command history**.
7. The table shows the newest command first: `Good Night`, then `Turn off Bedroom`, with **Latest command** on the first row. Only the latest row has an **Undo** button.
   Click it: the **Kitchen Light**, the **Living Ceiling Light** and the **Living Room AC** come back, but the **Bedroom Lamp** stays `OFF` (it was off before) and the
   **Bedroom AC** stays in `FAULT`. `Good Night` leaves the list, and **Redo “Good Night”** appears on the page.
8. Log in as Mona in another browser and open **Command history**: the same list, and the **Who** column shows who ran each command. She can use **Undo** too, because the
   history belongs to the whole home.

> **Not visible on the frontend or in the API:** the old values each command keeps for undo (`wasOn`, `oldValues`), and the scene rollback
> when one step fails (`MacroCommand` undoes the steps already done). Show them in `TurnOffCommand`, `ApplySettingsCommand` and `MacroCommand`.
> The history is kept in memory, so after a restart of the backend **Command history** is empty.

## Observer (Basma)

Every sensor reading goes to one SensorHub, and four observers (RuleEngine, ThresholdAlertObserver, LiveReadingsObserver, UserSubscriptionObserver) each react to it in their own way. Log in as Omar.

To send a reading right away, open Devices, click the sensor's name, and use Demo tools › Simulate a reading (pick the metric, type a value, click Send).

Alert observer. Open Devices, click Kitchen Motion Sensor, and in Demo tools send metric battery, value 10. Open Alerts: a WARNING Kitchen Motion Sensor battery is low (10%). Send 10 again: no second alert, it is raised once per crossing. Send 80, then 10 again: a new alert.
Rule observer. Open Automations: the rule Cool the living room runs when the Living Temperature Probe goes above 26. Click Living Temperature Probe in Devices, and send metric temperature, value 24: nothing runs. Send 28: Automations › Rule history shows temperature = 28.0 with result SUCCESS. Send 28 again within 60 seconds: it does not run (cooldown).
Subscription observer. As Mona, open Devices, click Living Temperature Probe and turn on Follow this device. Open My subscriptions: the probe is listed. As Omar, send 29 from Demo tools: Mona's value on My subscriptions changes live.
As Mona, click Unfollow on My subscriptions and send another reading as Omar: Mona's page no longer gets it.

API only: as Mona, POST /subscriptions with { "deviceId": "dev-living-temp", "metric": "temperature" }: 201. The same call again: 409 ALREADY_SUBSCRIBED.
Why not on the frontend: the Follow control shows the device as already followed, so the same request cannot be sent twice.

Not visible on the frontend or in the API: which observer got the reading. If one observer throws, SensorHub prints Observer failed: ... in the backend's console and still calls the others. Show this in SensorHub.notifyObservers.

## Builder (Basma)

RuleBuilder assembles a rule step by step, and only build() creates the Rule, after checking that nothing required is missing. Log in as Omar and open Automations. Step 2 uses a time range, so run this between 18:00 and 23:59 Cairo time.

Click New rule. Rule name: Kitchen night light.
WHEN: pick Sensor reading, sensor Kitchen Motion Sensor, metric motion, operator >, threshold 0.
IF: click Add condition › Time range, from 18:00 to 23:59.
THEN: click Add action, pick Kitchen Light and Turn on. In Settings, set Cooldown to 30 seconds. The In plain words box shows the whole rule. Click Create rule: it appears on Automations, enabled.
In Devices, turn the Kitchen Light off. Open Kitchen Motion Sensor › Demo tools, send metric motion, value 1. The light turns on, and Rule history shows motion = 1.0, SUCCESS, turn on Kitchen Light.
Turn the light off and send motion again within 30 seconds: nothing happens. After 30 seconds it runs again.
On Automations, turn the rule's switch off and send motion again: nothing happens.
Open the rule, remove its only action (the remove button on the action row) and click Save rule: "Add at least one action."

API only: POST /homes/home-maadi/rules with an empty action list: 400 "At least one action is required". With a trigger on a light instead of a sensor: 400 "Trigger device must be a sensor".
Why not on the frontend: the editor checks these fields first, and its sensor picker only lists sensors.

Not visible on the frontend or in the API: the chain new RuleBuilder(name).id(..).forHome(..).when(..).addCondition(..).addAction(..).build() in RuleService.toRule, and that the Rule constructor is package-private. Show this in the code.

## Strategy (Sorour)

Log in as Omar. Policies change the devices through the same undoable commands as scenes.

1. Open **Energy**: there is a card for **Comfort**, **Eco** and **Away**, and Comfort is `ACTIVE`.
2. Click **Switch to Eco**, then open **Devices**: the **Living Room AC** setpoint is 26.0° (it was 24.0°) and the **Living Ceiling Light**
   is at 60% (it was 80%). A light that is already at 60% or lower is left alone.
3. Back on **Energy**, look at **Compare policies · per day**: three rows, highest consumption first. Comfort is the baseline, Eco and Away
   show how much they save in kWh and EGP (1.68 EGP per kWh).
4. Click **Switch to Away**, then open **Devices**: every light, AC and plug is off except the **Fridge Plug** (sensors stay on, and the
   Bedroom AC stays in `FAULT`). The comparison on **Energy** still shows the savings.
5. Open **Command history** and click **Undo** on **Energy policy → Away**. On **Devices** the devices are back to what they were before
   Away, and on **Energy** the active policy is Eco again.
6. Still on **Energy**, see **Top 5 right now** (live) and **Daily consumption** (choose **7 days**) for the reports. Fresh data starts at 0.
7. Log in as Cleaner: **Energy** is not in the menu, and opening `/energy` directly says "Energy is for owners and members".

> **API only:** as Cleaner, `PUT /homes/home-maadi/energy/policy` with `{ "policy": "ECO" }`: `403 FORBIDDEN`.
> **Why not on the frontend:** guests never get the policy buttons, so the backend's refusal cannot be triggered there.

## State (Sorour)

Log in as Omar, open **Devices** and click the name **Bedroom AC** to open its page.

1. The status is `FAULT`, and **Controls** says "Needs attention: compressor not responding. Can't turn on until it's fixed."
   The power switch is disabled.
2. In **Demo tools**, click **Reconnect**: the AC is `OFF` and the switch can be used again.
3. Turn the power on: `ONLINE`.
4. In **Demo tools**, type `demo failure` under **Force fault** and click **Force**: `FAULT` again, with the new reason.
5. Click **Set offline**: `OFFLINE`, the temperature is gone, the power draw is 0 W and all controls are disabled.
6. **Status history** lists every change above, newest first.
7. Click **Reconnect** to leave the AC working.

> **API only:** while the AC is in `FAULT` (after step 1 or 4), `POST /devices/dev-bedroom-ac/on`: `409 DEVICE_UNAVAILABLE`, refused by the
> FaultState. `POST /devices/dev-bedroom-ac/off` is accepted: a fault device can still be switched off.
> While it is `OFFLINE` (after step 5), both give `409 DEVICE_UNAVAILABLE` ("unreachable").
> **Why not on the frontend:** it disables the power switch while a device is `FAULT` or `OFFLINE`, so neither command can be sent.

## Chain of Responsibility (Sorour)

Use a separate browser for each user: Omar (owner), Mona (member) and Cleaner (guest).

1. As Omar, open **Devices**, then **Bedroom AC**. In **Demo tools**, click **Reconnect** if it is enabled, then type `compressor stuck` under
   **Force fault** and click **Force**.
2. As Omar, open **Alerts**: there is a new `CRITICAL` alert "Bedroom AC needs attention: compressor stuck", not escalated. It is also under the
   bell in the top bar. Mona's bell does not have it (the alert itself is on Mona's pages, but Mona was not notified).
3. Wait about 35 seconds without acknowledging it. The alert now has an `ESCALATED` badge, and it is under Mona's and Cleaner's bells too.
4. As Omar, go back to **Bedroom AC**, click **Reconnect** and force another fault. Within 30 seconds, open **Alerts** and click **Acknowledge**:
   this one never escalates.
5. On **Bedroom AC**, click **Set offline**: **Alerts** has a new `WARNING` "Bedroom AC is unreachable", but nothing new is under anyone's bell.
6. On **Bedroom AC**, click **Reconnect**: **Alerts** has an `INFO` alert "Bedroom AC is back to normal", and the earlier alerts of the AC are
   `RESOLVED` ("Resolved automatically when the device came back").
7. Click **Resolve** on the `INFO` alert to close it by hand. As Cleaner, **Alerts** is view only and has no **Acknowledge** or **Resolve** button.

> **API only:** as Cleaner, `POST /homes/home-maadi/alerts/{alertId}/acknowledge` and `.../resolve`: both `403 FORBIDDEN`.
> The ids are in `GET /homes/home-maadi/alerts`.
> **Why not on the frontend:** guests do not get those buttons, so the backend's refusal cannot be triggered there.

> **Not visible on the frontend:** the `SMS sent to ...` line written for each notification. It is in the backend's console.
