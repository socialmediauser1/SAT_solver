## Why

After the algorithm finds a valid timetable, users may want to adjust individual course placements for practical reasons. Manual changes must be constrained by the same scheduling rules so the user cannot accidentally break a valid solution.

## What Changes

- Add drag-and-drop editing for solved timetable course cards.
- Enable drag-and-drop only after a satisfiable algorithm result exists.
- Validate every proposed move before committing it.
- Reject moves that violate instructor, student group, teaching assistant, lecture duration, multi-meeting, room capacity, or available-slot constraints.
- Recalculate displayed schedule data after each accepted move, including CSV export data and preference score when preference scoring exists.
- Provide immediate feedback when a move is rejected.

## Capabilities

### New Capabilities
- `post-solve-drag-drop`: Defines validated manual timetable adjustments after the solver produces a satisfiable schedule.

### Modified Capabilities

## Impact

- Affects timetable UI interactions, decoded schedule representation, validation logic, result state management, CSV export, and tests.
- Should reuse or extract scheduling validation rules from the SAT model to avoid maintaining separate inconsistent rule sets.
- Interacts with pending room-aware scheduling: room assignments must remain valid when rooms are implemented.
