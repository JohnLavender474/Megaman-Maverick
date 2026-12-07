#!/usr/bin/env bash

./gradlew lwjgl3:run --args="--loadKeyboardPrefs --worldContainer simple --logLevels error --soundVolume 0.5 --musicVolume 0.5 --fixedStepScalar 1 --pixelPerfect --width 1536 --height 1344 --performance MEDIUM --autoPerf false $*"
