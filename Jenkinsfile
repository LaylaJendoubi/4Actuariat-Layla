pipeline {
    agent any

    tools {
        jdk 'JDK-21'
        maven 'Maven-3.6.3'
    }

    options {
        disableConcurrentBuilds()
        timeout(time: 90, unit: 'MINUTES')
        buildDiscarder(logRotator(numToKeepStr: '10'))
    }

    environment {
        MAVEN_OPTS = '-Xmx512m'
        SONAR_URL  = 'http://192.168.33.10:9000'
    }

    stages {
        stage('1 - GIT') {
            steps { checkout scm }
        }

        stage('2 - Build') {
            steps { dir('backend') { sh 'mvn -B clean compile' } }
        }

        stage('3 - Tests unitaires') {
            steps { dir('backend') { sh 'mvn -B test' } }
            post { always { junit 'backend/target/surefire-reports/*.xml' } }
        }

        // SonarQube a la demande : allume seulement pendant l'analyse
        stage('4 - Demarrer SonarQube') {
            steps {
                sh '''
                    docker start sonarqube
                    for i in $(seq 1 90); do
                        curl -s $SONAR_URL/api/system/status | grep -q '"status":"UP"' && exit 0
                        sleep 10
                    done
                    echo "SonarQube ne demarre pas"
                    exit 1
                '''
            }
        }

        stage('5 - Analyse SonarQube') {
            steps {
                dir('backend') {
                    withSonarQubeEnv('sonarqube') {
                        sh '''mvn -B org.sonarsource.scanner.maven:sonar-maven-plugin:5.1.0.4751:sonar \
                              -Dsonar.projectKey=gestion-projets \
                              -Dsonar.projectName=AppGestionDesProjets \
                              "-Dsonar.coverage.exclusions=**/entity/**,**/BackendApplication.java"'''
                    }
                }
            }
        }

        stage('6 - Quality Gate') {
            steps {
                timeout(time: 15, unit: 'MINUTES') { waitForQualityGate abortPipeline: true }
            }
        }

        stage('7 - Package') {
            steps {
                sh 'docker stop sonarqube'
                dir('backend') { sh 'mvn -B package -DskipTests' }
                archiveArtifacts artifacts: 'backend/target/*.jar', fingerprint: true
            }
        }
    }

    post {
        always { sh 'docker stop sonarqube || true' }
    }
}
