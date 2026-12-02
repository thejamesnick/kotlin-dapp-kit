# Recipes

## Call your own program
1. Add a function to `Instructions` in `solana/Transaction.kt`:
```kotlin
fun vote(program: String, voter: String, poll: String, option: Int) = Instruction(
    program, listOf(Account(voter, signer = true), Account(poll, writable = true)), byteArrayOf(1, option.toByte()))
```
2. Call it in `AppState.kt`:
```kotlin
fun vote(poll: String) = transact { me -> listOf(Instructions.vote(MY_PROGRAM, me, poll, 1)) }
```
3. Show `TxStatus(app.tx)` on your screen. Dry run, approval and confirming are done for you.

## Add a screen
1. Make it in `ui/screens/` with `Page("Title", onBack) { … }`.
2. Add it to `Screen` and the `when` in `MainActivity.kt`.

## Add a note to a payment
Add `Instructions.memo("Thanks!", me)` to the list.

## Read more from the blockchain
Add a function to `data/Rpc.kt` that uses `call("methodName", …)`.

## Use signing as a login
`signMessage` only signs. Your server must make a one-time message, check the signature, and refuse reuse.

## Not included yet
Sign In With Solana, swaps, NFTs, priority fees, address lookup tables, push notifications, and Token-2022 extras such as transfer fees and hooks.
