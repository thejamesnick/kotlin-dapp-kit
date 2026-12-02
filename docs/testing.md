# Testing

## Quick tests (no phone)
```bash
./gradlew :app:testDebugUnitTest
```

## Your own network
```bash
tools/localnet.sh
```
In the app, pick **Localnet** and get test SOL. Your wallet must support localnet. The [virtual Seeker](https://github.com/thejamesnick/virtual-seeker)'s test wallet does; many real wallets don't, so use **devnet** with those.

`LocalnetTest` checks real transactions. Set `KIT_OWNER` to an address on localnet that holds SOL, one Token token and one Token-2022 token.

## What's tested
See the table at the bottom, and add your own results.

<!-- results -->
| What | Result (2 Dec 2026) |
|---|---|
| 11 quick tests | Pass |
| Localnet dry runs: send SOL, Token and Token-2022 | Pass |
| Renaming a copy and building it | Pass |
| Store build (unsigned) | Builds; stops if the RPC or website is missing |
| Virtual Seeker: open, ask to connect, decline | Works |
| Virtual Seeker, localnet: connect, sign a message, get test SOL, send SOL | Works |
| Sending a token with approval, switching accounts, devnet | **Not tested yet** |
| Phantom, Solflare, Backpack, a real Seeker | **Not tested yet** |
| Key script, mainnet | **Not tested yet** |
