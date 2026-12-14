# Pattern matrix

One row per pattern. Everyone fills in their own.

| Pattern | Design problem | Participating classes | Usage scenario | Benefit | Trade-off |
|---|---|---|---|---|---|
| **Abstract Factory** (creational) | Adding a device means creating the right SDK object and the right adapter for its vendor, and refusing kinds the vendor does not make. Callers should not need to know any of those classes. | AbstractFactory: `VendorDeviceFactory`. ConcreteFactory: `LumaXFactory`, `VoltHomeFactory`, `ThermaCoreFactory`. AbstractProduct: `ManagedDevice`. ConcreteProduct: the 7 adapters. Client: `DeviceRegistry`. | The owner adds a VoltHome plug from the catalog. Asking LumaX for an AC is refused. | SDK and adapter always match. A new vendor is one new factory, its adapters and one enum value. | A new device kind means changing the interface and every factory. |
| **Adapter** (structural) | The three vendor SDKs have different methods and units (JSON text commands, milliwatts, tenths of a degree), but scenes, policies and the API need to treat every device the same way. | Target: `SmartDevice`. Adaptee: `LumaXBulbApi`, `LumaXMotionApi`, `VoltHomeClient`, `ThermaCoreUnit`, `ThermaCoreProbe`. Adapter: 7 classes that extend `AbstractDeviceAdapter`. | Setting the VoltHome floor lamp to 60% sends `dim 0.6` to its SDK, and its milliwatt reading is shown in watts. | Vendor code and unit conversion stay in one place, and the SDKs are not modified. | One adapter class per vendor and kind, and an extra layer on every call. |
| **Proxy** (structural) | _TODO Adam_ | | | | |
| **Composite** (structural) | _TODO Nejar_ | | | | |
| **Command** (behavioral) | _TODO Nejar_ | | | | |
| **Observer** (behavioral) | _TODO Basma_ | | | | |
| **Builder** (creational, bonus) | _TODO Basma_ | | | | |
| **Strategy** (behavioral) | _TODO Sorour_ | | | | |
| **State** (behavioral, bonus) | _TODO Sorour_ | | | | |
| **Chain of Responsibility** (behavioral, bonus) | _TODO Sorour_ | | | | |
