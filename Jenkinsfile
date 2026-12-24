// Runs in a Multibranch Pipeline job: Jenkins finds the branches and tags on GitHub, checks out the
// code, and says which one it is building. GitHub Actions has already built the site: this only puts the
// export from .kobweb-export/ in a small Docker image and runs it.
pipeline {
    agent any

    options {
        // Two builds at once would fight over the same container, and are heavy for the server
        disableConcurrentBuilds()
        buildDiscarder(logRotator(numToKeepStr: '10'))
        timeout(time: 20, unit: 'MINUTES')
        timestamps()
    }

    environment {
        PROJECT_NAME = "portfolio-frontend"
        DOCKER_NETWORK = "infrastructure_app-network"
    }

    stages {
        stage('Determine Environment') {
            steps {
                script {
                    def environment
                    def version

                    if (env.TAG_NAME) {
                        if (env.TAG_NAME ==~ /^staging-v\d+\.\d+\.\d+$/) {
                            environment = 'staging'
                            version = env.TAG_NAME.replaceFirst(/^staging-v/, '')
                        } else if (env.TAG_NAME ==~ /^v\d+\.\d+\.\d+$/) {
                            environment = 'production'
                            version = env.TAG_NAME.replaceFirst(/^v/, '')
                        } else {
                            error("Unknown tag format: ${env.TAG_NAME}. Use a tag such as staging-v1.0.0 or v1.0.0")
                        }
                    } else if (env.BRANCH_NAME == 'main') {
                        environment = 'develop'
                        version = 'latest'
                    } else {
                        // The stages below only run when ENVIRONMENT is set
                        echo "Nothing to deploy for ${env.BRANCH_NAME}"
                        return
                    }

                    env.CONTAINER_NAME = "${PROJECT_NAME}-${environment}"

                    // A fingerprint of everything the container is made from. Comparing it with the running
                    // container, and not with the previous commit, also works when several commits arrive at once
                    env.SOURCE_ID = sh(
                        script: "git rev-parse HEAD:.kobweb-export/${environment} HEAD:Dockerfile HEAD:ci/deploy.sh | git hash-object --stdin",
                        returnStdout: true
                    ).trim()
                    def running = sh(
                        script: '''docker inspect -f '{{if .State.Running}}{{index .Config.Labels "source-id"}}{{end}}' "$CONTAINER_NAME" 2>/dev/null || true''',
                        returnStdout: true
                    ).trim()

                    // A tag is always deployed: somebody asked for it
                    if (!env.TAG_NAME && running == env.SOURCE_ID) {
                        currentBuild.description = 'Skipped: develop already runs this export'
                        echo "Nothing to deploy: ${CONTAINER_NAME} already runs this export"
                        return
                    }

                    env.ENVIRONMENT = environment
                    env.VERSION = version

                    // Port mapping (adjust per project)
                    def ports = [develop: '2020', staging: '2021', production: '2022']
                    env.EXPOSED_PORT = ports[environment]

                    echo "Environment: ${ENVIRONMENT}"
                    echo "Version: ${VERSION}"
                    echo "Container: ${CONTAINER_NAME}"
                    echo "Port: ${EXPOSED_PORT}"
                    sh 'cat ".kobweb-export/$ENVIRONMENT/BUILD_INFO.txt" || true'
                }
            }
        }

        stage('Build Docker Image') {
            when { expression { env.ENVIRONMENT } }
            steps {
                script {
                    // Stops here when the export is missing or incomplete: the Dockerfile checks it
                    sh "docker build --build-arg ENVIRONMENT=${ENVIRONMENT} -t ${PROJECT_NAME}-${ENVIRONMENT}:${VERSION} ."

                    // Tag as latest for the environment
                    sh "docker tag ${PROJECT_NAME}-${ENVIRONMENT}:${VERSION} ${PROJECT_NAME}-${ENVIRONMENT}:latest"
                }
            }
        }

        stage('Deploy Container') {
            when { expression { env.ENVIRONMENT } }
            steps {
                // Starts the new version, waits until it answers, and puts the previous version back when it doesn't
                withEnv(["IMAGE=${PROJECT_NAME}-${ENVIRONMENT}:${VERSION}"]) {
                    sh './ci/deploy.sh'
                }
            }
        }

        stage('Cleanup Old Images') {
            when { expression { env.ENVIRONMENT } }
            steps {
                script {
                    // Keep only the last 3 versions per environment
                    sh """
                        docker images ${PROJECT_NAME}-${ENVIRONMENT} --format '{{.CreatedAt}}|{{.Repository}}:{{.Tag}}' | \\
                        grep -v -e ':latest\$' -e '<none>' | \\
                        sort -r | \\
                        tail -n +4 | \\
                        cut -d'|' -f2 | \\
                        xargs -r docker rmi || true
                    """
                    // Rebuilds and build steps leave images without a name. Remove the unused ones
                    // after a week: until then Docker reuses them to build faster
                    sh "docker image prune -f --filter until=168h || true"
                }
            }
        }
    }

    post {
        success {
            script {
                if (env.ENVIRONMENT) {
                    echo "✓ Deployment successful: ${PROJECT_NAME}-${ENVIRONMENT}:${VERSION}"
                }
            }
        }
        failure {
            echo "✗ Failed: ${env.TAG_NAME ?: env.BRANCH_NAME}"
        }
        always {
            // Clean the workspace, but keep .git: with the exports in it, a new clone takes long
            cleanWs(deleteDirs: true, patterns: [[pattern: '.git/**', type: 'EXCLUDE']])
        }
    }
}
