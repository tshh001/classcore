# Course materials

Material files are stored on the backend host's filesystem at `./data/materials`, relative to the application working directory. The path and automatic cleanup interval are fixed in the backend configuration.

For Docker deployments, mount a persistent volume at the configured directory so uploads survive container replacement. The database stores metadata and an internal file key, not the file contents.

The admin storage policy's `maxFileBytes` and `allowedExtensions` are enforced during upload and replacement. An empty extension list allows any extension. When a retention period is configured, cleanup checks for expired files hourly.
