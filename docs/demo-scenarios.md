# Demo scenarios

One runnable scenario per pattern: steps to follow and what you should see.
The steps use Swagger (`/swagger-ui.html`). Log in as `omar@nexa.home` / `password123` and click **Authorize** first.

## Abstract Factory (Yassin)

1. `GET /vendors`: VoltHome offers POWER, LumaX does not offer CLIMATE.
2. `POST /homes/home-maadi/devices` with
   `{ "vendor": "VOLTHOME", "kind": "POWER", "name": "Kettle Plug", "roomId": "room-kitchen", "params": { "loadWatts": "2000" } }`.
   Returns 201 and the plug is OFF.
3. `POST /devices/{id}/on` with the new id: status is ONLINE and `powerWatts` is 2000.
4. Repeat step 2 with `"vendor": "LUMAX", "kind": "CLIMATE"`: 400 `UNSUPPORTED_DEVICE`.

## Adapter (Yassin)

The same two calls work on lamps from different vendors, even though their SDKs are different.

1. `POST /devices/dev-living-lamp/on` (VoltHome), then `PATCH /devices/dev-living-lamp/settings` with `{ "brightness": 60 }`.
   `powerWatts` is 4.8 (60% of 8 W). The SDK received `dim 0.6` and reported 4800 mW.
2. `PATCH /devices/dev-living-ceiling/settings` (LumaX) with `{ "brightness": 50 }`: `powerWatts` is 6 (50% of 12 W).
3. `PATCH /devices/dev-living-ac/settings` (ThermaCore) with `{ "setpoint": 22.5 }`: the SDK stores 225, the API shows 22.5.

## Proxy
_TODO Adam_

## Composite
_TODO Nejar_

## Command
_TODO Nejar_

## Observer
_TODO Basma_

## Builder
_TODO Basma_

## Strategy (Sorour)

Log in as Omar. Policies change the devices through the same undoable commands as scenes.

1. `GET /homes/home-maadi/energy/policy`: `active` is `COMFORT`, `available` is `COMFORT`, `ECO`, `AWAY`.
2. `PUT /homes/home-maadi/energy/policy` with `{ "policy": "ECO" }`. Then `GET /devices/dev-living-ac`: the setpoint is 26 (it was 24).
   `GET /devices/dev-living-ceiling`: brightness is 60 (it was 80). A light that is already at 60 or lower is left alone.
3. `GET /homes/home-maadi/energy/compare`: three rows, highest consumption first. COMFORT has `savedKwh` 0, ECO and AWAY show how much they save in kWh and EGP (1.68 EGP per kWh).
4. `PUT /homes/home-maadi/energy/policy` with `{ "policy": "AWAY" }`: everything is switched off except the Fridge Plug. `compare` still shows the savings.
5. `POST /homes/home-maadi/undo`, then `GET /homes/home-maadi/energy/policy`: the devices and the active policy are back to what they were before AWAY.
6. Log in as Cleaner and repeat step 2: `403 FORBIDDEN`.
7. `GET /homes/home-maadi/energy/top-consumers` and `GET /homes/home-maadi/energy/daily?days=7` for the reports.


## State (Sorour)

1. `GET /devices/dev-bedroom-ac`: `status` is `FAULT` with `statusMessage` "needs attention: compressor not responding".
2. `POST /devices/dev-bedroom-ac/on`: `409 DEVICE_UNAVAILABLE`. The FaultState refuses it.
3. `POST /devices/dev-bedroom-ac/reconnect`: the AC is `OFF` again.
4. `POST /devices/dev-bedroom-ac/on`: now `ONLINE`.
5. `POST /devices/dev-bedroom-ac/fault` with `{ "reason": "demo failure" }`: `FAULT` again. A fault device can still be switched off (`POST /devices/dev-bedroom-ac/off`).
6. `POST /devices/dev-bedroom-ac/offline`: `OFFLINE`, `readings` is empty and `powerWatts` is 0. Any command gives `409 DEVICE_UNAVAILABLE` ("unreachable").
7. `GET /devices/dev-bedroom-ac/history`: every change above is listed, newest first.


## Chain of Responsibility (Sorour)

Log in as Omar (owner) and keep a second Swagger tab for Mona (member).

1. `POST /devices/dev-bedroom-ac/reconnect`, then `POST /devices/dev-bedroom-ac/fault` with `{ "reason": "compressor stuck" }`.
2. `GET /homes/home-maadi/alerts?onlyOpen=true`: a new `CRITICAL` alert, `escalated` is false. `GET /notifications` as Omar shows it, and as Mona it does not.
3. Wait 30 seconds without acknowledging. `GET /homes/home-maadi/alerts`: `escalated` is true, and `GET /notifications` as Mona now shows it too (and as Cleaner).
4. Repeat step 1 with a new fault, then quickly `POST /homes/home-maadi/alerts/{alertId}/acknowledge`: it never escalates.
5. `POST /devices/dev-bedroom-ac/offline`: a `WARNING` alert, pushed to `/topic/homes/home-maadi/alerts` but nobody is notified.
6. `POST /devices/dev-bedroom-ac/reconnect`: an `INFO` alert "is back to normal", and the earlier alerts of that device become `resolved`.
7. `POST /homes/home-maadi/alerts/{alertId}/resolve` closes any other open alert by hand. Cleaner gets `403 FORBIDDEN` on both acknowledge and resolve.
