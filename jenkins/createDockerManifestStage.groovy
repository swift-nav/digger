// Combines the per-arch images pushed by createDockerX64Stage and
// createDockerArm64Stage into one multi-arch tag: digger-backend:<dockerImageTag>.
// Must run after both of those stages have finished.
def call(jenkins) {
  String name = 'Docker (manifest)'
  Map options = [
    node: 'docker.fast',
  ]

  Closure action = {
    script {
      final String REPOSITORY = 'digger-backend'
      final String TAG = jenkins.dockerImageTag

      jenkins.context.ecrLogin()

      final String REPOSITORY_URI = sh(
        script: "aws ecr describe-repositories --repository-names '${REPOSITORY}' --query 'repositories[0].repositoryUri' --output text",
        returnStdout: true,
      ).trim()

      sh("""docker buildx imagetools create \\
        -t '${REPOSITORY_URI}:${TAG}' \\
        '${REPOSITORY_URI}:amd64-${TAG}' \\
        '${REPOSITORY_URI}:arm64-${TAG}'""")

      sh("docker buildx imagetools inspect '${REPOSITORY_URI}:${TAG}'")
    }
  }

  return createStage(name, options, action);
}

return this
