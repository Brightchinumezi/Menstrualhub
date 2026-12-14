#!/bin/sh
APP_HOME=$(CDPATH='' cd -- "$(dirname -- "$0")" && pwd)
exec "$JAVA_HOME/bin/java" $JAVA_OPTS $GRADLE_OPTS -classpath "$APP_HOME/gradle/wrapper/*" org.gradle.wrapper.GradleWrapperMain "$@"
