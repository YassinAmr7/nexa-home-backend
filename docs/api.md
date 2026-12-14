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
| 409 | `EMAIL_TAKEN`, `ALREADY_MEMBER`, `LAST_OWNER`, `DEVICE_UNAVAILABLE` | Conflicts |

## WebSocket (STOMP)

Connect with `@stomp/stompjs` to `ws://localhost:8080/ws` (plain WebSocket, no SockJS). Subscribe to:

| Topic | Payload | Owner |
|---|---|---|
| `/topic/homes/{homeId}/devices` | `DeviceDto` (same shape as `GET /devices/{id}`), pushed on any device change | M2 + M5 |
| `/topic/homes/{homeId}/readings` | _TODO M4_ | M4 |
| `/topic/homes/{homeId}/alerts` | _TODO M5_ | M5 |

## Seed data

Household `home-maadi` ("Maadi Apartment"). Password for all users is `password123`.

| User | Email | Role |
|---|---|---|
| Omar (`user-omar`) | omar@nexa.home | OWNER |
| Mona (`user-mona`) | mona@nexa.home | MEMBER |
| Cleaner (`user-cleaner`) | cleaner@nexa.home | GUEST: Kitchen + Living lights only, Saturdays 10:00 to 14:00 |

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
        "days": ["SATURDAY"], "from": "10:00", "to": "14:00" } }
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
- `from`/`to` set to `null` means all day.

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

### `DELETE /devices/{id}` -> 204 (OWNER)

---

## Rooms, groups, scenes, commands (M3)
_TODO Nejar_

## Rules, schedules, readings, subscriptions (M4)
_TODO Basma_

## Alerts, notifications, energy (M5)
_TODO Sorour_
