def call(jenkins) {
  String name = 'Docker (ARM64)'
  Map options = [
    node: 'docker.arm',
  ]

  Closure action = {
    gitPrep(true, false)

    script {
      final String ARCHITECTURE = 'arm64'
      final String REPOSITORY = 'kubernetes-event-exporter'
      final String LOCAL_TAG = "${REPOSITORY}-${ARCHITECTURE}-${env.EXECUTOR_NUMBER}"
      final String REMOTE_TAG = "${ARCHITECTURE}-${jenkins.dockerImageTag}"

      jenkins.context.ecrLogin()

      // VERSION is embedded into the binary via -ldflags (see Dockerfile / pkg/version).
      sh("""docker buildx build --load \\
        --platform 'linux/${ARCHITECTURE}' \\
        -f Dockerfile \\
        --build-arg 'VERSION=${jenkins.dockerImageTag}' \\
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
