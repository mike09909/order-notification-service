#!/bin/sh
# Maven Wrapper script

set -e

# Default Maven version
MAVEN_VERSION="3.9.6"
MAVEN_DIR="$HOME/.m2/wrapper/dists"
MAVEN_HOME="$MAVEN_DIR/apache-maven-$MAVEN_VERSION"

# Check if Maven is already downloaded
if [ ! -f "$MAVEN_HOME/bin/mvn" ]; then
    echo "Downloading Maven $MAVEN_VERSION..."
    mkdir -p "$MAVEN_DIR"
    curl -sSL "https://repo.maven.apache.org/maven2/org/apache/maven/apache-maven/$MAVEN_VERSION/apache-maven-$MAVEN_VERSION-bin.tar.gz" | tar xz -C "$MAVEN_DIR/"
fi

# Run Maven
exec "$MAVEN_HOME/bin/mvn" "$@"
