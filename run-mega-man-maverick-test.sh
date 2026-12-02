#!/usr/bin/env bash

./gradlew maverick-desktop:run --args="--loadKeyboardPrefs --runType test --debugShapes --diagnostics --pathfinding async --worldContainer simple --logLevels debug,log,error --writeLogsToFile --width 1920 --height 1080 --soundVolume 0.5 --musicVolume 0.5 --fixedStepScalar 1 $*"
