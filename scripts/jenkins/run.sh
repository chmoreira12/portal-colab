#!/usr/bin/env bash
# Only for a disposable Linux runner with Java 21, Maven, Node and Docker.
set -euo pipefail
export JENKINS_HOME
JENKINS_HOME=$(mktemp -d)
trap 'if [[ -n "${pid:-}" ]]; then kill "$pid" 2>/dev/null || true; wait "$pid" || true; fi; rm -rf "$JENKINS_HOME"' EXIT
mkdir -p "$JENKINS_HOME"/{plugins,init.groovy.d,workspace/portal}
git archive HEAD | tar -x -C "$JENKINS_HOME/workspace/portal"
cp scripts/jenkins/start.groovy "$JENKINS_HOME/init.groovy.d/"
docker run --rm --user "$(id -u):$(id -g)" -e HOME=/tmp -e JENKINS_HOME=/tmp \
  -v "$JENKINS_HOME:/export" --entrypoint bash jenkins/jenkins:lts-jdk21 -ec '
  cp /usr/share/jenkins/jenkins.war /export/
  jenkins-plugin-cli --plugin-download-directory /export/plugins --plugins workflow-aggregator junit timestamper'
java -Djenkins.install.runSetupWizard=false -Djava.awt.headless=true \
  -jar "$JENKINS_HOME/jenkins.war" --httpListenAddress=127.0.0.1 --httpPort=0 > "$JENKINS_HOME/startup.log" 2>&1 &
pid=$!
for attempt in {1..480}; do
  if [[ -f "$JENKINS_HOME/result" ]]; then
    cat "$JENKINS_HOME/console.log"
    grep -qx SUCCESS "$JENKINS_HOME/result"
    exit
  fi
  kill -0 "$pid" 2>/dev/null || break
  sleep 5
done
tail -100 "$JENKINS_HOME/startup.log"
exit 1
