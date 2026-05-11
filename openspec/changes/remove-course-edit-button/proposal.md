## Why

Courses are selected from the catalog and their details are read-only. Keeping an Edit button after adding a course suggests users can change catalog-managed data, which makes the course workflow unclear.

## What Changes

- Remove the course Edit button from the main course sidebar.
- Keep Add and Remove as the only course actions available after courses are added.
- Preserve catalog-based course selection and duplicate prevention behavior.
- Leave any internal editor code in place only if still needed for the Add dialog or future reuse.

## Capabilities

### New Capabilities
- `course-list-actions`: Defines the supported actions for the selected course list in the main UI.

### Modified Capabilities

## Impact

- Affects `main.fxml` course action controls.
- May affect `MainController` handlers and unused course-editor wiring.
- Requires UI-oriented validation that no Edit control remains available in the course sidebar.
