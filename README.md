# Kotlin dApp Kit

A starter for building Solana Mobile apps in Kotlin. Copy it, rename it, and start on your own idea.

> **Early version.** Read [what's tested](docs/testing.md) before using it with real money. This is a community project, not made by Solana Mobile.

## What you get
- **Wallet:** connect any Mobile Wallet Adapter wallet, switch accounts, sign messages
- **Money:** balances, send SOL, send tokens (Token and Token-2022)
- **Safe sending:** dry run first, then approve, send and confirm, with honest results
- **Screens:** connect, home, send, sign, settings
- **Tests** for the parts where mistakes cost money
- **Store build** plus a script for your signing key

## Start
You need JDK 17+, the Android SDK, and a phone or emulator with a Solana wallet.
```bash
cp local.properties.example local.properties
tools/rename.sh com.yourname.app "Your App"
./gradlew :app:testDebugUnitTest
./gradlew :app:assembleRelease
adb install -r app/build/outputs/apk/release/app-release.apk
```
Set `sdk.dir` in `local.properties` first. The app starts on **devnet** (free test SOL).

## Folders
| Folder | What goes there |
|---|---|
| `solana/` | Addresses, amounts, instructions, transactions |
| `wallet/` | Talking to wallet apps |
| `data/` | Networks and blockchain reads |
| `tx/` | The one safe path for every transaction |
| `ui/` | Theme, shared parts, `screens/` |
| `AppState.kt` | What the screens share |

## Guides
- [Add your own features](docs/recipes.md)
- [Testing](docs/testing.md)
- [Release to the dApp Store](docs/release.md)
- [Rules for AI coding tools](AGENTS.md)

Solana Mobile also has an [official Kotlin scaffold](https://github.com/solana-mobile/solana-kotlin-compose-scaffold). Compare both and use the one that fits.

License: Apache-2.0
