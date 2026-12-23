#!/usr/bin/env bash

./gradlew lwjgl3:run --args="--loadKeyboardPrefs --diagnostics --pathfinding async --worldContainer simple --logLevels debug,log,error --debugText --debugWindow --width 1920 --height 1080 --fixedStepScalar 1 $*"
