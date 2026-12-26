pipeline {
  agent any
  options { disableConcurrentBuilds() }
  environment {
    COMPOSE_FILE = 'compose.yaml'
  }
  stages {
    stage('Build Java artifacts') {
      steps {
        sh 'sh ./services/registry/mvnw -f services/registry/pom.xml -DskipTests package'
        sh 'sh ./services/customers/mvnw -f services/customers/pom.xml -DskipTests package'
        sh 'sh ./services/accounts/mvnw -f services/accounts/pom.xml -DskipTests package'
        sh 'sh ./services/gateway/mvnw -f services/gateway/pom.xml -DskipTests package'
        sh 'sh ./services/loans/mvnw -f services/loans/pom.xml -DskipTests package'
        sh 'sh ./services/notifications/mvnw -f services/notifications/pom.xml -DskipTests package'
        sh 'sh ./services/assistant/mvnw -f services/assistant/pom.xml -DskipTests package'
      }
    }
    stage('Build and start stack') {
      steps {
        withCredentials([
          string(credentialsId: 'groq-api-key', variable: 'GROQ_API_KEY'),
          string(credentialsId: 'telegram-token', variable: 'TELEGRAM_TOKEN'),
          string(credentialsId: 'discord-token', variable: 'DISCORD_TOKEN')
        ]) {
          sh 'docker compose build'
          sh 'docker compose up -d --wait'
        }
      }
    }
  }
  post {
    always { sh 'docker compose ps' }
  }
}
