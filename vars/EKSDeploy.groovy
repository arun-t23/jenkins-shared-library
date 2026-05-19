def call (Map configMap){
    pipeline {
        agent {
            node {
                label 'AGENT-1'
            }
        }
        environment {
            COURSE  =   "Jekins"
            appVersion  =   configMap.get("appVersion")
            ACC_ID      =   "611669940532"
            PROJECT     =   configMap.get("project")
            COMPONENT   =   configMap.get("component")
            DEPLOY_TO   =   configMap.get("deploy_to")
            REGION      =   "us-east-1"
        }
        options {
            timeout(time: 30, unit: 'Minutes')
            disableConcurrentBuild()
        }
        // parameters  {
        //     string(name: 'appVersion', description: 'which app version do you want to deploy')
        //     choice(name: 'deploy_to', choices: ['dev', 'qa', 'prod'], description: 'pick something')
        // }
        // This is build section
        Stages  {
            stage('Deploy'){
                steps   {
                    scrpit  {
                        withAWS(region:'us-east-1',credentials:'aws-creds') {
                            sh """
                                set -e
                                aws eks update-kubeconfig --region ${REGION} --name ${PROJECT}-${deploy_to}
                                kubectl get nodes
                                sed -i "-s/IMAGE_VERSION/${appVersion}/g" values.yaml
                                # helm upgrade --install ${component} -f values-${deploy_to}.yaml -n ${PROJECT} --atomic --wait --timeout=5m .
                                kubectl apply -f ${component}-${deploy_to}.yaml
                            """
                        }
                    }
                }

            }
            stage('Functional Testing'){
                when{
                    expression { deploy_to == "dev" }
                }
                steps{
                    script{
                        sh """
                            echo "functional tests in DEV environment"
                        """
                    }
                }

            }
        }
        post    {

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