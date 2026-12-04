# Steez Client v0.3 (Fabric, Minecraft 1.21.11)

104 modul, modern ClickGUI, 5 karakter + egyedi skinek, Spotify HUD, saját nametag.

- **Menü:** Jobb Shift (újra megnyomva bezárja) – ESC is zár
- **Characters fül:** 5 beépített karakter (Neon, Ghost, Ember, Frost, Toxic) 3D előnézettel.
  Saját skin: 64x64-es PNG-t tegyél a `.minecraft/config/steezclient/skins` mappába, majd Reload.
  (A skin csak nálad látszik, kliensoldali.)
- **HUD Editor:** a menü bal alsó gombja – az elemeket egérrel húzd a helyükre
- **Zoom:** C (tartsd lenyomva)
- **Spotify HUD:** kapcsold be a HUD fülön. Windows: a Spotify ablak címét olvassa (az appnak futnia kell, nem lehet a tálcára zárva);
  macOS: osascript; Linux: playerctl. Nem kér belépést/API-kulcsot.
- **My Nametag:** HUD kártya + harmadik személyű nézetben a fejed fölött is (Visual fül, beállítások a jobb panelen).

## Logó a neved mellett
Mindenki a SAJÁT logóját magától látja. Hogy MÁSOK is lássák nálad (és te náluk), írd be a Minecraft nevedet a `users.txt`
fájlba a repo gyökerében (soronként egy név, 10 percen belül frissül) – szerver nem kell.

## Build
`gradle build` → `build/libs/steez-client-*.jar`
