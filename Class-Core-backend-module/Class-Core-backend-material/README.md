# Course materials

Material files are stored on the backend host's filesystem. The default directory is `./data/materials`, relative to the application working directory; configure another path with `CLASSCORE_MATERIAL_STORAGE_DIR` when deploying the backend.

For Docker deployments, mount a persistent volume at the configured directory so uploads survive container replacement. The database stores metadata and an internal file key, not the file contents.

The admin storage policy's `maxFileBytes` and `allowedExtensions` are enforced during upload and replacement. An empty extension list allows any extension. Automatic retention cleanup is not configured, so `retentionDays` must remain unset.
