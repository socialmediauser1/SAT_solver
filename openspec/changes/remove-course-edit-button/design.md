## Context

The main course sidebar currently exposes Add, Edit, and Remove. Course details come from the JSON catalog, and the course editor fields are read-only, so editing after adding a course does not match the catalog-managed workflow.

## Goals / Non-Goals

**Goals:**
- Remove the visible Edit action from the course list after courses are added.
- Keep Add and Remove behavior unchanged.
- Avoid introducing a new custom course editing workflow.

**Non-Goals:**
- Changing catalog file format.
- Removing the catalog picker if it is still used for Add.
- Adding inline course editing.

## Decisions

- Remove the Edit button from `main.fxml`, because the requirement is about the user-facing course action surface.
- Remove or leave unused controller code based on compile-time references. If the FXML no longer references `onEditCourse`, the handler can be deleted when no tests or code paths depend on it.
- Keep the course editor dialog only if it is still used by Add or other existing flows. The user-facing requirement is removal of the post-add edit action, not necessarily deletion of every editor class.

## Risks / Trade-offs

- Removing only the button can leave dead handler code. Mitigation: compile and clean up unused handler paths when safe.
- Users who relied on Edit to replace a course must now remove and add another course. Mitigation: keep Add and Remove visible and unchanged.
