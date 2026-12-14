# Demo scenarios

One runnable scenario per pattern: steps to follow, what you should see, and the matching test.
The steps use Swagger (`/swagger-ui.html`). Log in as `omar@nexa.home` / `password123` and click **Authorize** first.

## Abstract Factory (Yassin)

1. `GET /vendors`: VoltHome offers POWER, LumaX does not offer CLIMATE.
2. `POST /homes/home-maadi/devices` with
   `{ "vendor": "VOLTHOME", "kind": "POWER", "name": "Kettle Plug", "roomId": "room-kitchen", "params": { "loadWatts": "2000" } }`.
   Returns 201 and the plug is OFF.
3. `POST /devices/{id}/on` with the new id: status is ONLINE and `powerWatts` is 2000.
4. Repeat step 2 with `"vendor": "LUMAX", "kind": "CLIMATE"`: 400 `UNSUPPORTED_DEVICE`.

Tests: `VendorDeviceFactoryTest`, `DeviceApiTest.vendorThatDoesNotMakeAKindIsRejected`

## Adapter (Yassin)

The same two calls work on lamps from different vendors, even though their SDKs are different.

1. `POST /devices/dev-living-lamp/on` (VoltHome), then `PATCH /devices/dev-living-lamp/settings` with `{ "brightness": 60 }`.
   `powerWatts` is 4.8 (60% of 8 W). The SDK received `dim 0.6` and reported 4800 mW.
2. `PATCH /devices/dev-living-ceiling/settings` (LumaX) with `{ "brightness": 50 }`: `powerWatts` is 6 (50% of 12 W).
3. `PATCH /devices/dev-living-ac/settings` (ThermaCore) with `{ "setpoint": 22.5 }`: the SDK stores 225, the API shows 22.5.

Tests: `AdapterTest`, mainly `voltHomeLightTranslatesPercentToDimFraction` and `thermaCoreConvertsTenthsOfADegree`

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

## Strategy
_TODO Sorour_

## State
_TODO Sorour_

## Chain of Responsibility
_TODO Sorour_
