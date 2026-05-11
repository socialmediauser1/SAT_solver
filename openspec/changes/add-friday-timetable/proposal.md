## Why

The scheduler currently builds and displays a Monday through Thursday timetable. Courses that can be scheduled on Friday need first-class Friday slots so the solver and UI can use the full academic week.

## What Changes

- Add Friday to the standard timetable day set.
- Generate Friday slots using the same period labels as the existing weekday slots.
- Display Friday as a normal timetable column in solved, empty, and unsatisfiable views.
- Include Friday when adding available slots and regenerating the full slot set.

## Capabilities

### New Capabilities
- `timetable-weekdays`: Defines the supported timetable days and how standard slots are generated and displayed.

### Modified Capabilities

## Impact

- Affects `TimeSlot` day constants and generated slot IDs.
- Affects timetable rendering, slot add/generate behavior, CSV ordering, and tests that assume four weekdays.
