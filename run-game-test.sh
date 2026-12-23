#!/usr/bin/env bash

./gradlew lwjgl3:run --args="--loadKeyboardPrefs --runType test --debugShapes --diagnostics --pathfinding async --worldContainer simple --logLevels debug,log,error --writeLogsToFile --width 1920 --height 1080 --fixedStepScalar 1 $*"
