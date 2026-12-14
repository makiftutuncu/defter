# Development workflow

## Plan in the issue

Link each repository issue to the [Defter project board](https://github.com/users/makiftutuncu/projects/6).
Keep the product and design spec in the issue body. Include the goal, scope,
and testable acceptance criteria. Update the issue when decisions change.
Link to it from other places instead of copying the spec.

Start with one parent issue per feature area. Record decisions and open
questions there. When work is ready to plan, split it into small sub-issues
with their own acceptance criteria.

Use GitHub milestones for release scope. Assign an issue to a version only
when its scope is agreed. Leave unscheduled work without a milestone.
Label user-facing work `product` and technical work `engineering`. Reuse
existing labels where they fit.

## Record architecture decisions

Before implementation, check the [ADRs](../docs/adr/). For each agreed
architecture decision, add a numbered Markdown file such as
`0001-short-title.md`. Include its status, context, decision, and consequences.
Keep feature requirements in the issue. Link related issues and ADRs as needed.

If a decision changes, add a new ADR and link it to the old one. Mark the old
record as superseded and link to its replacement. Preserve the original reasons.

## Keep the board current

The manager updates the issue's Status field on the board as work changes.

| When | Status |
| --- | --- |
| Work has not started and the issue is not yet ready | Backlog |
| The spec is clear and work can start | Ready |
| Work starts or resumes after feedback | In progress |
| The change is under review | In review |
| Checks, review, user testing, and user docs are complete for the change | Done |

If a board update fails, report it and state which change is still pending.

## Build and verify a feature

1. Start with the issue. The designer adds the UI and UX details. The technical
   writer supplies the user-facing text. Resolve open questions before testing.
2. Write automated tests for the acceptance criteria. Check that they fail for
   the expected reason before writing the feature.
3. Make the smallest change that passes the tests.
4. Run the relevant tests and checks. A separate reviewer checks the change.
   QA tests the user flows. The designer checks the UI and UX. The technical
   writer reviews the text in context. Fix problems and repeat the affected checks.
5. After verification, the technical writer writes or updates separate user docs
   for each feature. Keep plans and open questions in the issue.
6. Check that the ADRs reflect any architecture changes. Report the results
   to the user. Passing checks or review does not authorize a commit or push.
