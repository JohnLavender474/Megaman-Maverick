#!/usr/bin/env bash

./gradlew lwjgl3:run --args="--loadKeyboardPrefs --worldContainer simple --logLevels debug,log,error --writeLogsToFile --fixedStepScalar 1 --pixelPerfect $*"
