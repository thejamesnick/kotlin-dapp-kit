# Rules for anyone (or any AI) changing this code
1. Never log, print or commit keys, passwords or seed phrases. Secrets go in `local.properties`.
2. Every transaction goes through `tx/Sender`. Don't skip the dry run.
3. Money is a whole number (`Long` base units). Never `Double`.
4. Never resend after an `Unsure` result. The user must check first.
5. Only switch wallet method on METHOD_NOT_FOUND. Anything else could send twice.
6. Only the account a transaction was built for may approve it.
7. Mainnet exists only in the `store` build.
8. Changed `solana/`, `wallet/` or `tx/`? Add a test. Run `./gradlew :app:testDebugUnitTest`.
