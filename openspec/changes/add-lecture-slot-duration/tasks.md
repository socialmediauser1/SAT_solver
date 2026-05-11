## 1. Course Data Model

- [x] 1.1 Add `lectureSlotCount` to `Course` with JSON serialization/deserialization support.
- [x] 1.2 Default omitted or legacy duration data to two slots.
- [x] 1.3 Update constructors and copy helpers to preserve the duration value.

## 2. Scheduling Logic

- [x] 2.1 Replace global lecture slot count checks with per-course `lectureSlotCount()`.
- [x] 2.2 Update valid start calculation so one-slot lectures can start in any available slot.
- [x] 2.3 Update occupancy and conflict checks to use each course's duration.
- [x] 2.4 Update schedule decoding and simulation preview to mark the correct occupied slots.

## 3. UI, Catalog, and Export

- [x] 3.1 Add duration values to catalog entries where one-slot lectures are needed.
- [x] 3.2 Show the selected course duration in the course details dialog.
- [x] 3.3 Update CSV export end-slot calculation for one-slot and two-slot lectures.
- [x] 3.4 Update README text that currently states all lectures are three hours.

## 4. Tests

- [x] 4.1 Update existing tests that assert all courses occupy two slots.
- [x] 4.2 Add encoder tests for one-slot valid starts and conflicts.
- [x] 4.3 Add decoder/export or integration coverage for mixed one-slot and two-slot schedules.
- [x] 4.4 Add catalog/JSON tests for explicit and omitted `lectureSlotCount`.
