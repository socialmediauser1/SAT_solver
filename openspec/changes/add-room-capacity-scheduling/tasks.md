## 1. Room Model

- [x] 1.1 Add a scheduling-layer room model or constant list for rooms `305`, `301`, `310`, `311`, `410`, and `405`.
- [x] 1.2 Add rooms to `SchedulingInstance` with backward-compatible default rooms when JSON omits them.
- [x] 1.3 Add JSON serialization/deserialization coverage for room lists and legacy instances.

## 2. SAT Variable Mapping

- [x] 2.1 Update `VariableMap` to map `(courseIndex, slotIndex, roomIndex)` to SAT variables.
- [x] 2.2 Update all callers that create or decode variables to use the room dimension.
- [x] 2.3 Keep variable numbering deterministic for stable tests and debugging.

## 3. Encoder Constraints

- [x] 3.1 Update per-course meeting count constraints to choose start-slot-room assignments.
- [x] 3.2 Preserve valid-start rules for one-slot and two-slot lectures.
- [x] 3.3 Preserve instructor, student group, teaching assistant, overlap, and same-day multi-meeting constraints across rooms.
- [x] 3.4 Add room-time conflict clauses that forbid overlapping courses in the same room.
- [x] 3.5 Add coverage for six simultaneous courses being SAT and seven simultaneous courses being UNSAT with one time block.

## 4. Decoding and Output

- [x] 4.1 Add a room-aware decoded schedule entry type.
- [x] 4.2 Update timetable display to show assigned rooms on course cards.
- [x] 4.3 Update simulation preview to account for room-aware variables.
- [x] 4.4 Update CSV export to include a Room column.
- [x] 4.5 Update README and examples to document the six-room model.

## 5. Integration With Preferences

- [x] 5.1 Ensure room assignments can be consumed by professor room preference scoring.
- [x] 5.2 Keep room preferences soft and separate from hard room-capacity constraints.
