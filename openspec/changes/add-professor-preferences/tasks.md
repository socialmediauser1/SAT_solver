## 1. Data Model

- [x] 1.1 Add professor preference fields to `Course` for weighted preferred days and preferred rooms.
- [x] 1.2 Support JSON serialization/deserialization for omitted, empty, and populated preference maps.
- [x] 1.3 Update course copy helpers so preferences are preserved when adding courses from the catalog.

## 2. Preference Scoring

- [x] 2.1 Add a schedule preference scoring utility for decoded schedules.
- [x] 2.2 Score preferred days using `TimeSlot.day()` and default missing day weights to zero.
- [x] 2.3 Load and expose preferred room weights, but leave room scoring inactive until room assignments exist.

## 3. Solver Selection

- [x] 3.1 Update solve flow to compare satisfiable candidate schedules by preference score.
- [x] 3.2 Add a practical candidate limit or stopping rule so preference optimization cannot run indefinitely.
- [x] 3.3 Keep hard SAT constraints authoritative when preferences cannot be satisfied.

## 4. UI, Catalog, and Docs

- [x] 4.1 Add sample preferred day and room weights to catalog entries.
- [x] 4.2 Show professor preferences in the course detail UI.
- [x] 4.3 Display the solved timetable preference score in the status/output area.
- [x] 4.4 Update README with the preference JSON format and soft-constraint behavior.

## 5. Tests

- [x] 5.1 Add JSON/catalog tests for explicit and omitted preference maps.
- [x] 5.2 Add scoring tests for preferred and unlisted days.
- [x] 5.3 Add solver-flow tests showing that higher-scoring valid schedules are preferred.
- [x] 5.4 Add a test proving an unmet preference does not make the instance unsatisfiable.
