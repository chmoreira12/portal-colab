pipeline {
    agent any
    options {
        disableConcurrentBuilds()
        timeout(time: 45, unit: 'MINUTES')
        timestamps()
    }
    stages {
        stage('Backend') {
            steps {
                sh 'mvn -B -ntp verify'
            }
        }
        stage('Frontend') {
            steps {
                dir('frontend/portal-colab-web') {
                    sh 'npm install --no-audit --no-fund'
                    sh 'npm test'
                    sh 'npm run build'
                }
            }
        }
        stage('Full stack') {
            steps {
                sh '''
                    set +x
                    set -eu
                    # Disposable credentials used only by this isolated test stack.
                    export POSTGRES_PASSWORD="$(openssl rand -hex 20)"
                    export PORTAL_JWT_SECRET="$(openssl rand -base64 32)"
                    export PORTAL_ADMIN_EMAIL=admin-e2e@example.test
                    export PORTAL_ADMIN_PASSWORD="$(openssl rand -hex 20)"
                    export COMPOSE_PROJECT_NAME="portal-jenkins-${BUILD_NUMBER}"
                    compose() {
                        docker compose -f compose.yaml -f compose.apps.yaml "$@"
                    }
                    cleanup() {
                        code=$?
                        if [ "$code" -ne 0 ]; then compose logs --tail=100 || true; fi
                        compose down -v || true
                    }
                    trap cleanup EXIT
                    compose build
                    compose up -d --wait --wait-timeout 360
                    python3 scripts/e2e.py
                '''
            }
        }
    }
    post {
        always {
            junit testResults: 'backend/**/target/surefire-reports/TEST-*.xml', allowEmptyResults: true
        }
    }
}
