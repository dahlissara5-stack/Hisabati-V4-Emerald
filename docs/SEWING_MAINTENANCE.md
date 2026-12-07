# Automatic sewing machine operating hours

Each machine stores its running state and start timestamp in the existing sewing_machines_json settings payload. Starting a machine records the timestamp; stopping it adds the elapsed duration to its saved hour meter. A running session survives app restarts because the timestamp is persisted.

The maintenance dashboard uses the live hour-meter value while a machine is running, so hour-based maintenance warnings continue to update. Manual hour corrections remain available only while a machine is stopped.

This feature does not change the Room database schema, database version, package/application ID, or signing configuration. Existing machine profiles and maintenance records remain in the same settings payload.
