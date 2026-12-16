# Nexa Home API

This is the frozen contract the frontend is built against (MSW mocks use these examples).
**Every member adds their own endpoints here before coding them.** Sections marked _TODO_ belong to other members.

## Conventions

- Base URL: `http://localhost:8080/api/v1`
- JSON in and out. Ids are strings.
- Auth: `Authorization: Bearer <token>` on every call except register/login. Missing or expired token gives **401** with an empty body.
- Roles are **per household** (`OWNER`, `MEMBER`, `GUEST`) and are not in the token. `GET /auth/me` returns them.
- Every error has the same shape:

```json
{ "code": "DEVICE_UNAVAILABLE", "message": "Bedroom AC: needs attention: compressor not responding", "details": {} }
```

| HTTP | code | When |
|---|---|---|
| 400 | `VALIDATION_FAILED` | Body fields invalid; `details` maps field to message |
| 400 | `BAD_REQUEST` | Malformed body, out-of-range setting, unknown setting key |
| 400 | `UNSUPPORTED_DEVICE` | Vendor does not make that device kind |
| 400 | `NOT_A_GUEST` | Setting guest permissions on a non-guest |
| 401 | `BAD_CREDENTIALS` | Wrong email or password |
| 403 | `FORBIDDEN` | Not a member of the household, or role too low |
| 403 | `ACCESS_DENIED` | Device action refused by the Proxy: not a member, or a guest outside their rooms/devices/days/time window. `message` says why, e.g. `Access denied (Proxy): guests may not control devices in this room (Bedroom Lamp)` |
| 404 | `NOT_FOUND` | Unknown id or URL |
| 405 | `METHOD_NOT_ALLOWED` | The URL exists but not with this HTTP method |
| 409 | `EMAIL_TAKEN`, `ALREADY_MEMBER`, `LAST_OWNER`, `DEVICE_UNAVAILABLE`, `ALREADY_SUBSCRIBED` | Conflicts |

## WebSocket (STOMP)

Connect with `@stomp/stompjs` to `ws://localhost:8080/ws` (plain WebSocket, no SockJS). Subscribe to:

| Topic | Payload | Owner |
|---|---|---|
| `/topic/homes/{homeId}/devices` | `DeviceDto` (same shape as `GET /devices/{id}`), pushed on any device change | M2 + M5 |
| `/topic/homes/{homeId}/readings` | `SensorReading`, about every 5 seconds per device | M4 |
| `/topic/users/{userId}/readings` | `SensorReading`, only for the devices this user subscribed to | M4 |
| `/topic/homes/{homeId}/alerts` | `AlertDto`, pushed when a WARNING or CRITICAL alert is raised, escalated or resolved | M5 |

## Seed data

Household `home-maadi` ("Maadi Apartment"). Password for all users is `password123`.

| User | Email | Role |
|---|---|---|
| Omar (`user-omar`) | omar@nexa.home | OWNER |
| Mona (`user-mona`) | mona@nexa.home | MEMBER |
| Cleaner (`user-cleaner`) | cleaner@nexa.home | GUEST: Kitchen + Living lights only, every day 07:00 to 23:59 |

Floors and rooms: `floor-1` has `room-living` and `room-kitchen`; `floor-2` has `room-bedroom`.

| Device id | Name | Vendor | Kind | Start state |
|---|---|---|---|---|
| dev-living-ceiling | Living Ceiling Light | LumaX | LIGHT | on, 80 % |
| dev-living-lamp | Living Floor Lamp | VoltHome | LIGHT | off |
| dev-living-tv | TV Plug | VoltHome | POWER | on (120 W) |
| dev-living-ac | Living Room AC | ThermaCore | CLIMATE | on, setpoint 24 |
| dev-living-temp | Living Temperature Probe | ThermaCore | SENSOR | on |
| dev-kitchen-light | Kitchen Light | LumaX | LIGHT | on |
| dev-kitchen-fridge | Fridge Plug | VoltHome | POWER | on (150 W) |
| dev-kitchen-motion | Kitchen Motion Sensor | LumaX | SENSOR | armed |
| dev-bedroom-lamp | Bedroom Lamp | LumaX | LIGHT | on |
| dev-bedroom-ac | Bedroom AC | ThermaCore | CLIMATE | **FAULT** |
| dev-bedroom-env | Bedroom Climate Sensor | VoltHome | SENSOR | on |

---

## Auth (M2)

### `POST /auth/register` -> 201
```json
// request
{ "name": "Omar", "email": "omar@nexa.home", "password": "password123" }
// response
{ "token": "eyJhbGciOiJIUzI1NiJ9...", "user": { "id": "user-omar", "name": "Omar", "email": "omar@nexa.home" } }
```

### `POST /auth/login` -> 200
Request `{ "email", "password" }`. The response has the same shape as register.

### `GET /auth/me` -> 200
```json
{
  "user": { "id": "user-omar", "name": "Omar", "email": "omar@nexa.home" },
  "households": [ { "id": "home-maadi", "name": "Maadi Apartment", "myRole": "OWNER", "memberCount": 3 } ]
}
```

## Households & access (M2)

Only an **OWNER** can rename or delete the household, invite, change roles, set permissions or remove members.

### `GET /households` -> 200
Returns a list of `{ id, name, myRole, memberCount }`.

### `POST /households` -> 201
Request `{ "name": "Zamalek Flat" }`. The caller becomes OWNER. Returns `{ id, name, myRole, memberCount }`.

### `GET /households/{id}` -> 200
```json
{
  "id": "home-maadi", "name": "Maadi Apartment", "myRole": "OWNER",
  "members": [
    { "userId": "user-omar", "name": "Omar", "email": "omar@nexa.home", "role": "OWNER", "permissions": null },
    { "userId": "user-mona", "name": "Mona", "email": "mona@nexa.home", "role": "MEMBER", "permissions": null },
    { "userId": "user-cleaner", "name": "Cleaner", "email": "cleaner@nexa.home", "role": "GUEST",
      "permissions": {
        "roomIds": ["room-kitchen", "room-living"],
        "deviceIds": ["dev-kitchen-light", "dev-living-ceiling", "dev-living-lamp"],
        "days": [], "from": "07:00", "to": "23:59" } }
  ]
}
```

### `PATCH /households/{id}` -> 200
Request `{ "name": "New Name" }`. Returns `{ id, name, myRole, memberCount }`.

### `DELETE /households/{id}` -> 204
Deletes the household with its members, floors, rooms, groups, devices, scenes and alerts. Cannot be undone, so ask for confirmation.

### `POST /households/{id}/members` -> 201
Request `{ "email": "mona@nexa.home", "role": "MEMBER" }`. The account must already exist. A new GUEST starts with no rooms. Returns a member object.

### `PATCH /households/{id}/members/{uid}/role` -> 200
Request `{ "role": "GUEST" }`. A household always keeps at least one OWNER (`409 LAST_OWNER`).

### `PUT /households/{id}/members/{uid}/permissions` -> 200 (guests only)
```json
{ "roomIds": ["room-kitchen"], "deviceIds": [], "days": ["SATURDAY", "SUNDAY"], "from": "10:00", "to": "14:00" }
```
Rules, enforced by the Proxy:
- `roomIds` lists the rooms the guest may act in.
- If `deviceIds` is not empty, the guest is limited to those devices.
- An empty `days` list means every day.
- `from`/`to` set to `null` means all day. Send both or neither (`400 BAD_REQUEST`).
- `from` is included and `to` is not. If `from` is later than `to`, the window runs over midnight (`22:00` to `06:00`); `days` is
  then checked against the current day, so the hours after midnight count as the next day.
- Days and times are in Cairo time (`nexa.timezone`). A change applies to the guest's next command, without a new login.

#### What the Proxy checks (M1)
Every device command a user sends goes through the `DeviceControlProxy` before it runs: device on/off and settings, scene run,
Good Night, area on/off, energy policy, undo and redo. OWNER and MEMBER are never limited. For a GUEST the checks run in this order, and the first one
that fails gives `403 ACCESS_DENIED`:

| Check | `message` (after `Access denied (Proxy): `) |
|---|---|
| Member of the device's household (any role) | `you are not a member of this household` |
| The device's room is in `roomIds` | `guests may not control devices in this room (Bedroom Lamp)` |
| The device is in `deviceIds`, unless it is empty | `guests may not control TV Plug` |
| Today is in `days`, unless it is empty | `guest access is not allowed on FRIDAY` |
| The time is inside `from`/`to` | `guest access is only allowed 07:00 to 23:59` |

- A command on several devices is all or nothing: if one device is refused, none of them change.
- Endpoints with a `{homeId}` check the membership first, so there a non-member gets `403 FORBIDDEN` instead.
- Reading is not limited: a guest can still list and open every device of the home.
- Automation rules act on the devices directly, not through the Proxy. Only an OWNER or MEMBER can create them.

### `DELETE /households/{id}/members/{uid}` -> 204

## Devices (M2)

### `GET /vendors` -> 200
Use this catalog for the "Add device" modal and disable kinds where `offered` is false.
```json
[
  { "vendor": "LUMAX", "displayName": "LumaX", "kinds": [
      { "kind": "LIGHT", "offered": true }, { "kind": "CLIMATE", "offered": false },
      { "kind": "POWER", "offered": false }, { "kind": "SENSOR", "offered": true } ] },
  { "vendor": "VOLTHOME", "displayName": "VoltHome", "kinds": [ "LIGHT, POWER, SENSOR offered; CLIMATE not" ] },
  { "vendor": "THERMACORE", "displayName": "ThermaCore", "kinds": [ "CLIMATE, SENSOR offered; LIGHT, POWER not" ] }
]
```

### `GET /homes/{homeId}/devices` -> 200
Returns a list of `DeviceDto`, sorted by room and then name. Any member can call it.

### `GET /devices/{id}` -> 200, `DeviceDto`
```json
{
  "id": "dev-bedroom-ac", "homeId": "home-maadi", "name": "Bedroom AC",
  "vendor": "THERMACORE", "vendorName": "ThermaCore", "kind": "CLIMATE", "roomId": "room-bedroom",
  "status": "FAULT", "statusMessage": "needs attention: compressor not responding",
  "powerWatts": 2.0,
  "readings": { "on": false, "powerW": 2.0, "setpoint": 24.0, "temperature": 26.0 }
}
```
- `kind` is one of `LIGHT | CLIMATE | POWER | SENSOR`.
- `status` is one of `ONLINE | OFF | FAULT | OFFLINE`. Draw a red border for FAULT and grey out OFFLINE.
- The `readings` keys depend on kind:
  - lights: `brightness` (0-100)
  - climate: `setpoint`, `temperature` (°C)
  - VoltHome sensor: `temperature`, `humidity`
  - ThermaCore sensor: `temperature`
  - LumaX sensor: `motion` (bool), `battery` (%)
  - every kind: `on`, `powerW`
  - An OFFLINE device has empty `readings`.

### `POST /homes/{homeId}/devices` -> 201 (OWNER or MEMBER)
```json
{ "vendor": "VOLTHOME", "kind": "POWER", "name": "Kettle Plug", "roomId": "room-kitchen", "params": { "loadWatts": "2000" } }
```
`params` is optional. Plugs take `loadWatts` and bulbs take `ratedWatts`. Returns `DeviceDto`. If the vendor doesn't make that kind, the response is `400 UNSUPPORTED_DEVICE`.

### `POST /devices/{id}/on` / `POST /devices/{id}/off` -> 200, `DeviceDto`
Goes through the `DeviceControlProxy`, like `PATCH /devices/{id}/settings`: guests get `403 ACCESS_DENIED` outside their permissions.
`409 DEVICE_UNAVAILABLE` when the device is FAULT (turning on) or OFFLINE (anything).

### `PATCH /devices/{id}/settings` -> 200, `DeviceDto`
`{ "brightness": 60 }` for lights (0-100; 0 switches off) or `{ "setpoint": 22.5 }` for climate (16-30).

### `GET /devices/{id}/history?limit=50` -> 200
Status changes, newest first. Setting changes are not included. `limit` is 1-200 (default 50). Any member can call it.
```json
[
  { "status": "FAULT", "message": "needs attention: compressor not responding", "changedAt": "2026-12-14T12:59:07.782Z" },
  { "status": "OFF", "message": "", "changedAt": "2026-12-14T12:59:07.640Z" }
]
```

### `POST /devices/{id}/readings` -> 200, `DeviceDto` (OWNER or MEMBER)
Forces a simulated reading, for demos: `{ "metric": "temperature", "value": 27 }`. It goes through the same path as a real one, so rules, alerts and charts react.
`metric` is `temperature`, `humidity`, `motion` (0 or 1) or `battery`, and the device must have it.

### `DELETE /devices/{id}` -> 204 (OWNER)

---

## Rooms, groups, scenes, commands (M3)

Floors, rooms and groups are any member's to read and an OWNER's or MEMBER's to change (`403 FORBIDDEN` for guests).
Names only need to be non-blank. Devices aren't part of the topology: list them with `GET /homes/{homeId}/devices`
(each `DeviceDto` has its `roomId`), or read the whole tree with power from `GET /homes/{homeId}/tree`.

### `GET /homes/{homeId}/floors` -> 200
The topology only: floors, their rooms, and each room's groups (a subgroup has its parent's id in `parentGroupId`). No devices and no watts.
```json
[ { "id": "floor-1", "name": "Floor 1", "rooms": [
    { "id": "room-living", "name": "Living Room", "groups": [
        { "id": "group-lamps", "name": "Lamps", "deviceIds": ["dev-living-ceiling", "dev-living-lamp"], "parentGroupId": null } ] } ] } ]
```

### `GET /homes/{homeId}/tree` -> 200
The Composite tree: `HOME` → `FLOOR` → `ROOM` → `GROUP` (if any, and a group can hold subgroups) → `DEVICE`. A grouped device sits under its group, the others
straight under their room (a device whose room is unknown, straight under the home). `powerWatts` is the sum of everything below the node (rounded to 0.1 W), `deviceCount` the number of
devices below it, and `status` is set on `DEVICE` nodes only.
```json
{ "id": "home-maadi", "type": "HOME", "name": "Home", "powerWatts": 1395.0, "deviceCount": 11, "status": null, "children": [
    { "id": "floor-1", "type": "FLOOR", "name": "Floor 1", "powerWatts": 1386.0, "deviceCount": 8, "status": null, "children": [
        { "id": "room-living", "type": "ROOM", "name": "Living Room", "powerWatts": 1226.0, "deviceCount": 5, "status": null, "children": [
            { "id": "dev-living-ac", "type": "DEVICE", "name": "Living Room AC", "powerWatts": 1100.0, "deviceCount": 1,
              "status": "ONLINE", "children": [] } ] } ] } ] }
```

### `POST /homes/{homeId}/floors` -> 200 / `PATCH /homes/{homeId}/floors/{floorId}` -> 200
Body `{ "name": "Floor 3" }`. Returns the floor (`{ id, name, rooms }`; a new floor has no rooms).

### `DELETE /homes/{homeId}/floors/{floorId}` -> 204
Only an empty floor: `409 FLOOR_NOT_EMPTY` while it has rooms.

### `POST /homes/{homeId}/floors/{floorId}/rooms` -> 200 / `PATCH /homes/{homeId}/rooms/{roomId}` -> 200
Body `{ "name": "Study" }`. Returns the room (`{ id, name, groups }`).

### `DELETE /homes/{homeId}/rooms/{roomId}` -> 204
Only a room with no devices (`409 ROOM_NOT_EMPTY`). Its groups are deleted with it.

### `POST /homes/{homeId}/rooms/{roomId}/groups` -> 200 / `PUT /homes/{homeId}/groups/{groupId}` -> 200
Body `{ "name": "Lamps", "deviceIds": ["dev-living-ceiling"], "parentGroupId": null }`, at least one device. `parentGroupId` is optional:
set it to put the group inside another group of the same room (a subgroup), or leave it out or `null` for a group directly in the room.
`PUT` replaces the name, the parent and every device (so `null` moves the group back to the room).
Returns the group (`{ id, name, deviceIds, parentGroupId }`). Every device must be in the group's room and in no other group of
that room, else `400 BAD_REQUEST` ("… is not a free device in this room"). A parent in another room, or one that would make a loop,
is also a `400 BAD_REQUEST`.

### `DELETE /homes/{homeId}/groups/{groupId}` -> 204
Only ungroups its devices; they stay in their room. Its subgroups move up to the room. Deleting a device takes it out of its group, and a group left with no
devices and no subgroups is deleted.

### `GET /homes/{homeId}/scenes` -> 200
Any member. `steps` is the number of steps.
```json
[ { "id": "scene-movie-night", "name": "Movie Night", "steps": 6 } ]
```

### `GET /homes/{homeId}/scenes/{sceneId}` -> 200
Any member. The scene with its steps in run order (here `steps` is the list).
```json
{ "id": "scene-movie-night", "name": "Movie Night", "steps": [
    { "deviceId": "dev-living-tv", "action": "ON", "settingKey": null, "settingValue": null },
    { "deviceId": "dev-living-ceiling", "action": "SET", "settingKey": "brightness", "settingValue": "20" } ] }
```

### `POST /homes/{homeId}/scenes` -> 201 (OWNER or MEMBER)
`{ "name": "Movie", "steps": [ { "deviceId": "...", "action": "ON|OFF|SET", "settingKey": "brightness", "settingValue": "20" } ] }`.
`name` not blank, at least one step; `SET` needs `settingKey` and `settingValue`, and every device must be in this home
(`400 BAD_REQUEST`). Returns `{ id, name, steps }` (the count). Scenes can't be edited: to change one, create the new
version and delete the old one.

### `DELETE /homes/{homeId}/scenes/{sceneId}` -> 204 (OWNER or MEMBER)

### `POST /homes/{homeId}/scenes/{sceneId}/run` -> 200
Runs the steps in order as one undoable command, named after the scene. Steps on OFFLINE devices, and on FAULT devices unless the
step is `OFF`, are skipped. If a step fails, the steps already done are reverted.

### `POST /homes/{homeId}/scenes/good-night` -> 200
Any member. Turns off every light and AC that isn't OFFLINE, as one command named `Good Night`.

### `POST /homes/{homeId}/areas/{areaId}/off` / `POST /homes/{homeId}/areas/{areaId}/on` -> 200
`areaId` is a group, room, floor or home id. Switches **every device** in the area, whatever its kind, as one command:
- `off`: every device that isn't OFFLINE.
- `on`: every device that is `OFF`. FAULT and OFFLINE devices are skipped, so one broken device doesn't fail the rest.

The command is named `Turn off <area name>` / `Turn on <area name>` in the history (the home's own name in the tree is `Home`). If there is nothing to switch, nothing is
recorded. Guests go through the Proxy: `403 ACCESS_DENIED` outside their rooms or hours. Unknown area: `404 NOT_FOUND`.

### `GET /homes/{homeId}/history` -> 200
Any member. The home's undo stack, newest first, at most 50 commands. Kept in memory, so it is empty after a restart.
`command` is the command's description (a scene's name, `Good Night`, `Turn off Living Room`, `turn on Bedroom Lamp`,
`apply settings {setpoint=22.0} to Living Room AC`, `<POLICY> policy`).
```json
[ { "command": "Movie Night", "userId": "user-omar", "at": "2026-12-15T19:40:12Z" } ]
```

### `POST /homes/{homeId}/undo` / `POST /homes/{homeId}/redo` -> 200
Any member (guests through the Proxy). `undo` reverts the newest command and moves it to the redo stack; `redo` runs the last
undone command again. Running a new command clears the redo stack. `undone` is false when there was nothing to undo or redo.
A command whose device was deleted is dropped and gives `404 NOT_FOUND`.
```json
{ "undone": true, "command": "Movie Night" }
```

## Rules, schedules, readings, subscriptions (M4)

`SensorReading`:
```json
{ "homeId": "home-maadi", "deviceId": "dev-living-temp", "roomId": "room-living", "metric": "temperature", "value": 24.2, "unit": "C", "timestamp": "2026-12-14T19:47:58Z" }
```
`metric` is `temperature` (C), `humidity` (%), `motion` (1 or 0), `battery` (%) or `powerW` (W).

### `GET /homes/{homeId}/rules` -> 200
Any member can call it. Returns a list of rules.

### `POST /homes/{homeId}/rules` -> 201 (OWNER or MEMBER)
```json
{
  "name": "Cool the living room",
  "trigger": { "type": "SENSOR", "deviceId": "dev-living-temp", "metric": "temperature", "operator": "GREATER_THAN", "threshold": 26 },
  "conditions": [ { "type": "TIME_RANGE", "fromTime": "08:00", "toTime": "23:00" } ],
  "actions": [
    { "type": "ON", "deviceId": "dev-living-ac" },
    { "type": "SETTING", "deviceId": "dev-living-ac", "settingKey": "setpoint", "settingValue": 22 }
  ],
  "cooldownSeconds": 60,
  "enabled": true
}
```
Returns the same shape plus `id` and `homeId`. `conditions`, `cooldownSeconds` and `enabled` are optional.

`trigger.type` decides which fields are needed:

| type | Fields | Fires |
|---|---|---|
| `SENSOR` (default) | `deviceId` (a sensor), `metric`, `operator`, `threshold` | when a reading matches, at most once per `cooldownSeconds` |
| `TIME` | `time` (`"17:10"`), `days` (`["MONDAY"]`, empty = every day) | at that time on those days, Cairo time |
| `DEVICE_EVENT` | `deviceId`, `status` (`ONLINE`, `OFF`, `FAULT`, `OFFLINE`) | when the device changes to that status |

- `operator`: `GREATER_THAN`, `LESS_THAN`, `EQUALS`
- `conditions[].type`: `STATE` (deviceId, metric, operator, value), `HEALTHY` (deviceId), `TIME_RANGE` (fromTime, toTime), `RECENT_MOTION` (deviceId, windowSeconds, expectRecent), `TOTAL_POWER` (operator, value)
- `actions[].type`: `ON`, `OFF`, `SETTING` (settingKey, settingValue)

### `PUT /rules/{id}` -> 200 / `DELETE /rules/{id}` -> 204 (OWNER or MEMBER)
`PUT` takes the same body as `POST`.

### `PATCH /rules/{id}/enabled?enabled=false` -> 200 (OWNER or MEMBER)

### `GET /homes/{homeId}/rule-history?limit=50` / `GET /rules/{id}/history?limit=50` -> 200
Newest first. `limit` is 1-200. `result` is `SUCCESS`, `PARTIAL` or `FAILED`.
```json
[ { "ruleId": "48461cd3", "ruleName": "Cool the living room", "cause": "temperature = 27.0", "result": "SUCCESS",
    "details": "turn on Living Room AC; set setpoint to 22.0 on Living Room AC", "firedAt": "2026-12-14T20:09:48Z" } ]
```

### `GET /subscriptions` -> 200
The caller's own subscriptions: `[ { "id": "0c02cea2", "homeId": "home-maadi", "deviceId": "dev-living-temp", "metric": "temperature" } ]`

### `POST /subscriptions` -> 201
`{ "deviceId": "dev-living-temp", "metric": "temperature" }`. Leave out `metric` to follow every metric of the device. `409 ALREADY_SUBSCRIBED` if it exists.

### `DELETE /subscriptions/{id}` -> 204

## Alerts, notifications, energy (M5)

### Device status
Everything here needs OWNER or MEMBER and returns `DeviceDto`. They exist so the status features can be shown without waiting for a real failure.

- `POST /devices/{id}/fault` with an optional `{ "reason": "compressor stuck" }`: status becomes `FAULT`, message `needs attention: compressor stuck`.
- `POST /devices/{id}/offline`: status becomes `OFFLINE`, message `unreachable`.
- `POST /devices/{id}/reconnect`: status goes back to `ONLINE` or `OFF`, depending on the device's switch.

Every status change is pushed to `/topic/homes/{homeId}/devices`, and going to FAULT or OFFLINE, or coming back, raises an alert (see below).

### `AlertDto`
```json
{
  "id": "5f0c...", "homeId": "home-maadi", "deviceId": "dev-bedroom-ac",
  "severity": "CRITICAL", "message": "Bedroom AC needs attention: compressor stuck",
  "createdAt": "2026-12-15T10:14:07.120Z",
  "escalated": false, "acknowledged": false, "acknowledgedBy": null,
  "resolved": false, "resolvedBy": null, "resolvedAt": null
}
```
`severity` is `INFO | WARNING | CRITICAL`. `deviceId` is null for alerts that do not come from a device.

| What happens | Severity | What the chain does |
|---|---|---|
| A device goes to FAULT | CRITICAL | Saved, pushed to the alerts topic, notification for every OWNER. If nobody acknowledges or resolves it within 30 seconds (`nexa.alerts.escalation-seconds`), `escalated` becomes true and every member gets a notification |
| A device goes OFFLINE | WARNING | Saved and pushed |
| A device is back from FAULT or OFFLINE | INFO | Saved. The earlier alerts of that device become `resolved` |
| A device reports `powerW` above 1500 (`nexa.alerts.max-power-watts`) | WARNING | Saved and pushed, once per crossing |
| A device reports `battery` below 15 (`nexa.alerts.min-battery-percent`) | WARNING | Saved and pushed, once per crossing |

Each notification also writes a `SMS sent to ...` line to the server log (no real SMS is sent).

### `GET /homes/{homeId}/alerts?onlyOpen=false` -> 200
List of `AlertDto`, newest first. Any member can call it. With `onlyOpen=true` only alerts that are neither acknowledged nor resolved are returned.

### `POST /homes/{homeId}/alerts/{alertId}/acknowledge` -> 200, `AlertDto` (OWNER or MEMBER)
Stops the escalation. `404 NOT_FOUND` for an unknown alert, `403 FORBIDDEN` for a guest.

### `POST /homes/{homeId}/alerts/{alertId}/resolve` -> 200, `AlertDto` (OWNER or MEMBER)
Closes the alert (it also counts as acknowledged).

### `GET /notifications?onlyUnread=false` -> 200
The calling user's notifications across all their households, newest first.
```json
[ { "id": "a41...", "homeId": "home-maadi", "alertId": "5f0c...", "message": "Bedroom AC needs attention: compressor stuck",
    "createdAt": "2026-12-15T10:14:07.200Z", "read": false } ]
```

### `POST /notifications/{id}/read` -> 200, notification
`404 NOT_FOUND` if the notification belongs to someone else.

The four `/energy` endpoints below are for OWNER and MEMBER only; a guest gets `403 FORBIDDEN`.

### `GET /homes/{homeId}/energy/policy` -> 200
```json
{ "active": "COMFORT", "available": ["COMFORT", "ECO", "AWAY"] }
```

### `PUT /homes/{homeId}/energy/policy` -> 200 (OWNER or MEMBER)
`{ "policy": "ECO" }`. The policy is applied to the devices as one command, so `POST /homes/{homeId}/undo` reverts both the devices and the active policy. An unknown name gives `400 BAD_REQUEST`.
- `COMFORT`: AC setpoint 22.
- `ECO`: AC setpoint 26. Lights brighter than 60% are dimmed to 60%; dimmer lights are not touched.
- `AWAY`: every light, AC and plug is switched off except the fridge plug.
FAULT and OFFLINE devices are skipped.

### `GET /homes/{homeId}/energy/compare` -> 200
All policies on the same home, highest consumption first. The savings are against COMFORT. The cost uses `nexa.energy.tariff-egp-per-kwh` (1.68 EGP).
```json
[
  { "policy": "COMFORT", "dailyKwh": 4.1, "dailyCostEgp": 6.89, "savedKwh": 0.0, "savedEgp": 0.0 },
  { "policy": "ECO", "dailyKwh": 2.9, "dailyCostEgp": 4.87, "savedKwh": 1.2, "savedEgp": 2.02 },
  { "policy": "AWAY", "dailyKwh": 0.4, "dailyCostEgp": 0.6, "savedKwh": 3.7, "savedEgp": 6.29 }
]
```
The numbers above are an example. The estimate uses the rated watts of the working devices, so it does not change with what is switched on at that moment.

### `GET /homes/{homeId}/energy/top-consumers` -> 200
```json
{ "totalWatts": 1480.5, "consumers": [ { "deviceId": "dev-living-ac", "name": "Living Room AC", "watts": 1100.0 } ] }
```
At most 5 devices, highest first, from their live power draw.

### `GET /homes/{homeId}/energy/daily?days=7` -> 200
The last `days` days (1 to 90, default 7), oldest first and ending today. Days without data show 0.
```json
[ { "date": "2026-12-14", "kwh": 3.42, "costEgp": 5.75 }, { "date": "2026-12-15", "kwh": 1.1, "costEgp": 1.85 } ]
```
The totals are added up once a minute from the home's live power draw (`nexa.energy.sample-ms`), so a fresh database starts at 0.

Guests can read the alert list. Everything else in this section returns `403 FORBIDDEN` to a guest.
