## 1. Schedule State

- [x] 1.1 Add a mutable decoded schedule state for the current solved timetable.
- [x] 1.2 Track each draggable item as a scheduled meeting/start assignment rather than a raw course card copy.
- [x] 1.3 Disable drag state when inputs change, solving is rerun, or the result is UNSAT.

## 2. Validation

- [x] 2.1 Add a scheduling-layer validation service for complete schedules and proposed moves.
- [x] 2.2 Validate lecture duration and same-day adjacency for target slots.
- [x] 2.3 Validate instructor, student group, and teaching assistant overlap conflicts.
- [x] 2.4 Validate multi-meeting same-day separation for courses with multiple weekly meetings.
- [x] 2.5 Validate room-capacity conflicts when room-aware assignments are available.
- [x] 2.6 Return user-facing rejection reasons for invalid moves.

## 3. Timetable Drag-and-Drop UI

- [x] 3.1 Make solved meeting cards draggable after SAT results.
- [x] 3.2 Make timetable cells valid drop targets with visual feedback.
- [x] 3.3 Reject invalid drops and restore the card to its original assignment.
- [x] 3.4 Move all occupied slots together for two-slot lectures.
- [x] 3.5 Support room-aware drop targets after room scheduling is implemented.

## 4. Output Updates

- [x] 4.1 Re-render the timetable from adjusted schedule state after accepted moves.
- [x] 4.2 Update CSV export to use adjusted schedule state.
- [x] 4.3 Recalculate preference score after accepted moves when professor preferences are implemented.
- [x] 4.4 Mark manually adjusted schedules clearly in status text.

## 5. Tests

- [x] 5.1 Add validation tests for accepted valid moves.
- [x] 5.2 Add validation tests for instructor, student group, TA, lecture duration, and multi-meeting rejection.
- [x] 5.3 Add room-conflict rejection tests when room scheduling exists.
- [x] 5.4 Add UI/controller tests or focused integration tests proving export reflects accepted manual moves.
