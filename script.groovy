def imageName() {
    return "ghcr.io/yousefmohsen2001-cyber/java-maven-app:jenkins-${env.BUILD_NUMBER}"
}

def buildJar() {
    echo "Building the application..."

    withEnv(['JAVA_HOME=/opt/java8', 'PATH+JDK=/opt/java8/bin']) {
        sh 'mvn -B -ntp clean package'
    }
}

def buildImage() {
    echo "Building the Docker image..."

    sh "docker build -t ${imageName()} ."

    withCredentials([usernamePassword(
        credentialsId: 'ghcr-credentials',
        passwordVariable: 'PASS',
        usernameVariable: 'USER'
    )]) {
        withEnv(["APP_IMAGE=${imageName()}"]) {
            sh '''
                set +x
                export DOCKER_CONFIG="$(mktemp -d)"
                trap 'rm -rf "$DOCKER_CONFIG"' EXIT

                printf '%s' "$PASS" | docker login ghcr.io -u "$USER" --password-stdin
                docker push "$APP_IMAGE"
            '''
        }
    }
}

def deployApp() {
    echo "Deploying the application..."

    sh '''
        if docker container inspect java-maven-container >/dev/null 2>&1; then
            docker rm -f java-maven-container
        fi
    '''

    sh """
        docker run -d \
        --name java-maven-container \
        --restart unless-stopped \
        -p 127.0.0.1:8081:8080 \
        ${imageName()}
    """
}

return this


