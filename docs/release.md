# Release to the Solana dApp Store
1. Rename the app (`tools/rename.sh`). The package name can't change later.
2. Make your key: `tools/make-keystore.sh`. Back up the file and the password.
3. In `local.properties`, set `mainnet.rpcUrl` and `dapp.website`. Anything inside an app can be dug out, so don't use a key you can't replace.
4. Replace the icon, the name and the colours.
5. `./gradlew :app:testDebugUnitTest :app:assembleStore`
6. Check it: `apksigner verify --print-certs app/build/outputs/apk/store/app-store.apk`
7. Try it on a real phone with a small amount of money.
8. Submit at https://publish.solanamobile.com and follow the [official checklist](https://docs.solanamobile.com/dapp-store/checklist).

You also need your own website, privacy policy and terms. Every update needs a higher `versionCode` and the **same key**.
