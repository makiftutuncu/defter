# 0024. Use versioned canonical API paths

**Status** Accepted

## Context

The first endpoints shared a path to the default notebook. Entry paths
depended on that special case and could not address another notebook.
Clients also need a stable path when a later API version changes the contract.

## Decision

Start every path with `/api/v1`. Give each Tapik API object a `base` URI for
its resource collection, and build all its endpoint paths from it. Use one
canonical path for each resource. Use plural nouns for collections and add
the resource ID for a single item.

Entry paths include their notebook:
`/api/v1/notebooks/{notebookId}/entries/{entryId}`. The notebook ID is the
[UUIDv7 identifier](0022-use-uuidv7-for-resource-identifiers.md) of the notebook.

Treat `default` as the ID of a singleton resource. `/api/v1/notebooks/default`
returns the account's default notebook, including the ID used in entry paths.

## Consequences

Clients read the default notebook before they use its entries. The backend
must return `403` when the notebook belongs to another account and `404` when
the notebook or entry does not exist. A created entry returns its canonical
path in the `Location` header. Adding more notebooks does not change the entry paths.
