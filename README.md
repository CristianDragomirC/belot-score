# Belot – Score

An Android app to keep score for Moldovan Belot, with 3 players (each for themselves) or 4 players (two teams). Romanian and English.

## Rules the app uses

- After each hand, type each player's or team's total for the hand and pick who took the contract.
- The taker makes it if they have more points than every opponent.
- If the taker falls inside, their points go to the opponent with the highest points (in a 4-player game, the other team). If two opponents are level at the top, they split it.
- On a tie (litigiu), the taker's points are held and go to the winner of the next hand (this can be turned off when starting a game).
- The game ends when someone reaches the target (101 by default) and has the highest score.
- Any hand can be typed manually, edited or deleted.

## Install

Download `Belot.apk` from the latest release and open it on the phone. Android will ask to allow installing apps from that source the first time.

## Build

`./gradlew assembleRelease`. GitHub Actions builds and publishes the APK on every push to `main`.
