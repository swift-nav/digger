#!groovy

/*
 * Builds the multi-arch digger-backend image and pushes it to ECR as
 * digger-backend:<tag> (plus per-arch amd64-<tag> / arm64-<tag>).
 *
 * <tag> is `git describe --tags --always` (context.gitDescribe()).
 *
 * Release tag convention: v<upstream version>-sn.<N>
 *   - <upstream version>: the diggerhq/digger release this fork is based on
 *     (latest upstream tag reachable from the commit, e.g. v0.6.155).
 *   - sn.<N>: N-th Swift Navigation release on top of that upstream version;
 *     reset N to 1 when rebasing onto a newer upstream release.
 *
 * To release:
 *   git tag -a v0.6.155-sn.2 -m "v0.6.155 + swift-nav fixes"
 *   git push origin v0.6.155-sn.2
 *   then build the tag in the Jenkins multibranch job (Tags tab).
 *
 * Untagged commits get e.g. v0.6.155-sn.1-3-gabc1234 (3 commits after sn.1),
 * or just the short SHA if no tag is reachable. The job must fetch tags
 * (Advanced clone behaviours -> Fetch tags), otherwise this falls back to the SHA.
 *
 * Note: semver treats "-sn.N" as a pre-release, so v0.6.155-sn.1 sorts before
 * v0.6.155. Docker tags don't allow "+", so build metadata isn't an option.
 */

@Library("ci-jenkins") import com.swiftnav.ci.*

context = new Context(context: this)
context.setRepo("digger")

// Read by jenkins/createDocker*Stage.groovy via the `jenkins` argument.
dockerImageTag = ''

pipeline {
    agent {
        node {
            label ('docker.fast')
        }
    }

    options {
        timeout(time: 1, unit: 'HOURS')
        timestamps()
    }

    stages {
        stage('Build') {
            steps {
                script {
                    // `git describe --tags --always`: falls back to the short SHA when there are no tags.
                    dockerImageTag = context.gitDescribe()
                    currentBuild.displayName = "#${env.BUILD_NUMBER} ${dockerImageTag}"

                    Map stages = [:]
                    stages << load('jenkins/createDockerArm64Stage.groovy')(this)
                    stages << load('jenkins/createDockerX64Stage.groovy')(this)
                    parallel(stages)
                }
            }
        }
        stage('Publish Images') {
            steps {
                script {
                    final String REPOSITORY = 'digger-backend'

                    context.ecrLogin()

                    // Resolve the registry at runtime instead of hardcoding the AWS account in this public repo.
                    // Region matches the registry that context.ecrLogin()/ecrPush() use.
                    final String REPOSITORY_URI = sh(
                        script: "aws ecr describe-repositories --region us-west-2 --repository-names '${REPOSITORY}' --query 'repositories[0].repositoryUri' --output text",
                        returnStdout: true,
                    ).trim()

                    sh("""
                        docker buildx imagetools create -t '${REPOSITORY_URI}:${dockerImageTag}' \\
                          '${REPOSITORY_URI}:amd64-${dockerImageTag}' \\
                          '${REPOSITORY_URI}:arm64-${dockerImageTag}'
                        docker buildx imagetools inspect '${REPOSITORY_URI}:${dockerImageTag}'
                    """)
                }
            }
        }
    }

    post {
        always {
            script {
                context.slackNotify()
                context.postCommon()
            }
        }
    }
}
