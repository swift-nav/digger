def call(jenkins) {
  String name = 'Docker (ARM64)'
  Map options = [
    node: 'docker.arm',
  ]

  Closure action = {
    gitPrep(true, false)

    script {
      final String ARCHITECTURE = 'arm64'
      final String REPOSITORY = 'digger-backend'
      final String LOCAL_TAG = "${REPOSITORY}-${ARCHITECTURE}-${env.EXECUTOR_NUMBER}"
      final String REMOTE_TAG = "${ARCHITECTURE}-${jenkins.dockerImageTag}"
      final String COMMIT_SHA = sh(script: 'git rev-parse HEAD', returnStdout: true).trim()

      jenkins.context.ecrLogin()

      sh("""docker buildx build --load \\
        --platform 'linux/${ARCHITECTURE}' \\
        -f Dockerfile_backend \\
        --target runner \\
        --build-arg 'COMMIT_SHA=${COMMIT_SHA}' \\
        --network host \\
        -t '${LOCAL_TAG}' \\
        .""")

      jenkins.context.ecrPush(
        localTag: LOCAL_TAG,
        repo: REPOSITORY,
        tag: REMOTE_TAG,
      )
    }
  }

  return createStage(name, options, action);
}

return this
