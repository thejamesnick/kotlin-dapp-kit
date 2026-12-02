#!/bin/sh
# Starts your own Solana network with fake SOL. Stop it with Ctrl-C.
adb reverse tcp:8899 tcp:8899 2>/dev/null || echo "No phone found. Run 'adb reverse tcp:8899 tcp:8899' after you start one."
DIR="$(mktemp -d)"
exec solana-test-validator --ledger "$DIR/ledger" --quiet
