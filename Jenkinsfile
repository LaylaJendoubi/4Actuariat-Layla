pipeline {
    agent any

    tools {
        jdk 'JDK-21'
        maven 'Maven-3.6.3'
    }

    options {
        disableConcurrentBuilds()
        timeout(time: 120, unit: 'MINUTES')
        buildDiscarder(logRotator(numToKeepStr: '10'))
    }

    // Un "git push" sur GitHub lance ce pipeline (webhook)
    triggers { githubPush() }

    environment {
        MAVEN_OPTS = '-Xmx512m'
        SONAR_URL  = 'http://192.168.33.10:9000'
        BACKEND    = 'jendoubilayla/jendoubilayla-4actuariat-gestionprojets-backend'
        FRONTEND   = 'jendoubilayla/jendoubilayla-4actuariat-gestionprojets-frontend'
        TAG        = "1.0.${BUILD_NUMBER}"
    }

    stages {
        // ---------------- INTEGRATION CONTINUE ----------------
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

        // PC de 8 Go : le cluster est mis en pause pendant que SonarQube tourne
        stage('4 - Demarrer SonarQube') {
            steps {
                sh '''
                    docker stop -t 60 minikube || true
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

        // ---------------- LIVRAISON CONTINUE ----------------
        stage('8 - Images Docker') {
            steps {
                retry(3) { sh 'docker build --network host -t $BACKEND:$TAG backend' }
                retry(3) { sh 'docker build --network host -t $FRONTEND:$TAG frontend' }
            }
        }

        // DevSecOps : cherche les failles et garde les rapports, sans bloquer la livraison
        stage('9 - Securite Trivy') {
            steps {
                catchError(buildResult: 'SUCCESS', stageResult: 'UNSTABLE') {
                    sh 'bash scripts/securite.sh $TAG'
                }
                archiveArtifacts artifacts: 'rapports/trivy-*.txt', allowEmptyArchive: true
            }
        }

        stage('10 - Push DockerHub') {
            steps {
                withCredentials([usernamePassword(credentialsId: 'dockerhub-creds',
                        usernameVariable: 'HUB_USER', passwordVariable: 'HUB_PASS')]) {
                    retry(3) {
                        sh '''
                            echo "$HUB_PASS" | docker login -u "$HUB_USER" --password-stdin
                            docker push $BACKEND:$TAG
                            docker push $FRONTEND:$TAG
                        '''
                    }
                }
            }
            post { always { sh 'docker logout || true' } }
        }

        // ---------------- DEPLOIEMENT CONTINU ----------------
        stage('11 - Demarrer Kubernetes') {
            steps {
                sh '''
                    sudo -n -u vagrant -H /usr/local/bin/minikube start
                    kubectl wait --for=condition=Ready node/minikube --timeout=300s
                    # Copie directe des images dans le cluster : pas de second telechargement
                    docker save $BACKEND:$TAG  | docker exec -i minikube ctr -n k8s.io images import -
                    docker save $FRONTEND:$TAG | docker exec -i minikube ctr -n k8s.io images import -
                '''
            }
        }

        stage('12 - Deploiement') {
            steps {
                sh '''
                    kubectl apply -f k8s/mysql-deployment.yaml
                    kubectl rollout status deployment/mysql -n devops --timeout=300s
                    sed "s|-backend:1.0$|-backend:$TAG|"   k8s/spring-deployment.yaml   | kubectl apply -f -
                    sed "s|-frontend:1.0$|-frontend:$TAG|" k8s/frontend-deployment.yaml | kubectl apply -f -
                    if ! kubectl rollout status deployment/spring -n devops --timeout=600s; then
                        echo "La nouvelle version ne demarre pas : retour a la version stable"
                        bash scripts/remedier.sh deploiement-echoue
                        exit 1
                    fi
                    kubectl rollout status deployment/frontend -n devops --timeout=300s
                    kubectl get pods -n devops -o wide
                '''
            }
        }

        stage('13 - Monitoring') {
            steps { sh 'bash scripts/deployer-monitoring.sh' }
        }

        stage('14 - Test final') {
            steps {
                retry(5) {
                    sleep 10
                    sh '''
                        curl -fsS http://192.168.33.10:30081/entreprise/all
                        curl -fsS http://192.168.33.10:30080/api/entreprise/all
                        curl -fsS http://192.168.33.10:30081/actuator/prometheus | grep appgestion_base_disponible
                        curl -fsS http://192.168.33.10:30090/-/ready
                    '''
                }
                // Tout repond : cette version devient la reference de l'auto-reparation
                sh 'bash scripts/marquer-stable.sh'
            }
            post {
                failure { sh 'bash scripts/remedier.sh test-final-echoue || true' }
            }
        }
    }

    post {
        always  { sh 'docker stop sonarqube || true' }
        success { echo "Version ${TAG} en ligne : http://192.168.33.10:30080" }
    }
}
