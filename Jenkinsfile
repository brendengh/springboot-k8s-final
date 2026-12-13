// Task 5: check out the code, build the JAR and publish it to the Nexus server
// running in Minikube. "nexus" is the Kubernetes Service name from k8s/service.yaml.
pipeline {
    agent any

    options {
        timestamps()
        disableConcurrentBuilds()
    }

    environment {
        NEXUS_URL = 'http://nexus:8081'
        // Keep Maven and the test JVM small; the Minikube node only has ~4 GB.
        MAVEN_OPTS = '-Xmx256m'
    }

    stages {
        stage('Checkout') {
            steps {
                checkout scm
                sh 'git log -1 --oneline'
            }
        }

        stage('Test') {
            steps {
                sh 'chmod +x mvnw && ./mvnw -B test -DargLine=-Xmx256m'
            }
        }

        stage('Build JAR') {
            steps {
                sh './mvnw -B package -DskipTests'
                sh 'ls -lh target/*.jar'
            }
        }

        stage('Archive JAR') {
            steps {
                archiveArtifacts artifacts: 'target/*.jar', fingerprint: true
            }
        }

        stage('Publish to Nexus') {
            steps {
                // nexus-credentials is created by Jenkins Configuration as Code
                // (k8s/jenkins-deployment.yaml). Maven reads the login from env vars,
                // so the password is never written into the settings file.
                withCredentials([usernamePassword(credentialsId: 'nexus-credentials',
                                                  usernameVariable: 'NEXUS_USER',
                                                  passwordVariable: 'NEXUS_PASSWORD')]) {
                    writeFile file: 'nexus-settings.xml', text: '''<settings>
  <servers>
    <server><id>nexus-releases</id><username>${env.NEXUS_USER}</username><password>${env.NEXUS_PASSWORD}</password></server>
    <server><id>nexus-snapshots</id><username>${env.NEXUS_USER}</username><password>${env.NEXUS_PASSWORD}</password></server>
  </servers>
</settings>'''
                    sh './mvnw -B deploy -DskipTests -s nexus-settings.xml'
                }
            }
        }

        stage('Verify in Nexus') {
            steps {
                withCredentials([usernamePassword(credentialsId: 'nexus-credentials',
                                                  usernameVariable: 'NEXUS_USER',
                                                  passwordVariable: 'NEXUS_PASSWORD')]) {
                    // Nexus indexes new uploads after a few seconds, so retry the search.
                    sh '''
                        for i in $(seq 1 15); do
                          curl -fsS -u "$NEXUS_USER:$NEXUS_PASSWORD" \
                            "$NEXUS_URL/service/rest/v1/search/assets?repository=maven-snapshots&maven.artifactId=helloworld&maven.extension=jar" \
                            | grep -E '"(downloadUrl|fileSize|lastModified)"' && exit 0
                          sleep 2
                        done
                        echo "JAR not found in Nexus"; exit 1
                    '''
                }
            }
        }
    }

    post {
        always {
            sh 'rm -f nexus-settings.xml'
        }
        success {
            echo 'JAR built and published to Nexus.'
        }
    }
}
