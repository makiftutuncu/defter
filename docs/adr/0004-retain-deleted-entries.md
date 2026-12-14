# 0004. Retain deleted entries

**Status** Accepted

## Context

Users expect deleted entries to disappear. A future trash feature will need
the original data for recovery.

## Decision

After the user confirms deletion, mark the entry as deleted in persistent
storage and retain its contents. Exclude deleted entries from normal reads
and updates, including access by ID.

## Consequences

The backend must enforce this rule on every entry access path. Tests must
check both user-visible removal and data retention. The first release has no
trash or restore UI. A retention period and permanent cleanup are still open.
