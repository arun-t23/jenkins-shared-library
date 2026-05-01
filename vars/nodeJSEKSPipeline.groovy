def call (Map configMap){
    pipeline{

    agent {
        node {
            label 'AGENT-1'
        }
    }
    environment {
        COURSE = "Jenkins"
        appVersion = ""
        ACC_ID = "611669940532"
        PROJECT = configMap.get("project")
        COMPONENT = configMap.get("component")
    }
    options {
        timeout(time: 60, unit: 'MINUTES')
        disableConcurrentBuilds()
    }

    // BUILD SECTION
    stages{
        stage('Read Version'){
            steps{
                script{
                    def packageJSON = readJSON file: 'package.json'
                    env.appVersion = packageJSON.version
                    echo "app version is: ${env.appVersion}"
                }
            }
        }


        stage('Install Dependencies'){
            steps{
                script{
                    sh """
                        npm install
                    """
                }
            }
        }
        stage('Build Image'){
            steps{
                script{
                    withAWS(region:'us-east-1',credentials:'aws-creds') {
                        sh """
                            aws ecr get-login-password --region us-east-1 | docker login --username AWS --password-stdin ${env.ACC_ID}.dkr.ecr.us-east-1.amazonaws.com

                            docker build -t ${env.PROJECT}/${env.COMPONENT}:${env.appVersion} .
                            docker tag ${env.PROJECT}/${env.COMPONENT}:${env.appVersion} ${env.ACC_ID}.dkr.ecr.us-east-1.amazonaws.com/${env.PROJECT}/${env.COMPONENT}:${env.appVersion}

                            docker images

                            docker push ${env.ACC_ID}.dkr.ecr.us-east-1.amazonaws.com/${env.PROJECT}/${env.COMPONENT}:${env.appVersion}
                        """
                    }
                
                }
            }
        }
        stage('Trigger DEV Deploy') {
            steps {
                script {
                    build job: '../catalogue-deploy',
                        wait: false,
                        propagete: false,
                        parameters: [
                            string(name: 'appVersion', value: "${appVersion}"),
                            string(name: 'deploy_to', value: "dev")
                        
                        ]
                }
            }
        }
    }
        post{
            always{
                echo 'I will always say Hello again!'
                cleanWs()
            }
            success{
                echo 'I will run if success'
            }
            failure{
                echo 'I will run if failing'
            }
            aborted{
                echo 'Pipeline is aborted'
            }
        }
    }

}