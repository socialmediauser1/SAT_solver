## Why

All lectures are currently normalized to three hours, occupying two consecutive 1.5-hour slots. Some lectures only require one 1.5-hour slot, so duration needs to be represented per course and respected by the SAT encoding.

## What Changes

- Add a course-level lecture duration parameter expressed as occupied slot count.
- Support one-slot lectures for 1.5-hour meetings and two-slot lectures for 3-hour meetings.
- Default legacy and missing duration data to the current two-slot behavior.
- Update catalog loading, instance JSON, scheduling constraints, timetable display, simulation preview, export, and tests to use each course's duration.

## Capabilities

### New Capabilities
- `lecture-slot-duration`: Defines how course lecture duration maps to occupied timetable slots.

### Modified Capabilities

## Impact

- Affects `Course`, JSON serialization/deserialization, catalog JSON, scheduling encoder/decoder, simulation preview, CSV export, README, and tests.
- Existing data remains compatible when the new duration parameter is omitted.
