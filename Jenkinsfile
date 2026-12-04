#!groovy

/*
 * Builds the multi-arch kubernetes-event-exporter image and pushes it to ECR as
 * kubernetes-event-exporter:<tag> (plus per-arch amd64-<tag> / arm64-<tag>).
 *
 * <tag> is `git describe --tags --always` (context.gitDescribe()).
 *
 * Release tag convention: v<upstream version>-sn.<N>
 *   - <upstream version>: the upstream kubernetes-event-exporter release this fork
 *     is based on (latest upstream tag reachable from the commit, e.g. v1.7).
 *   - sn.<N>: N-th Swift Navigation release on top of that upstream version;
 *     reset N to 1 when rebasing onto a newer upstream release.
 *
 * To release:
 *   git tag -a v1.7-sn.1 -m "v1.7 + swift-nav fixes"
 *   git push origin v1.7-sn.1
 *   then build the tag in the Jenkins multibranch job (Tags tab).
 *
 * Untagged commits get e.g. v1.7-sn.1-3-gabc1234 (3 commits after sn.1),
 * or just the short SHA if no tag is reachable. The job must fetch tags
 * (Advanced clone behaviours -> Fetch tags), otherwise this falls back to the SHA.
 *
 * Note: semver treats "-sn.N" as a pre-release, so v1.7-sn.1 sorts before
 * v1.7. Docker tags don't allow "+", so build metadata isn't an option.
 */

@Library("ci-jenkins") import com.swiftnav.ci.*

context = new Context(context: this)
context.setRepo("kubernetes-event-exporter")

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
                    final String REPOSITORY = 'kubernetes-event-exporter'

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
