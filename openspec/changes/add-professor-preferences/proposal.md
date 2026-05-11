## Why

The scheduler currently treats every valid timetable as equally good once hard conflicts are satisfied. Professors may prefer specific teaching days or rooms, so the scheduler needs a way to capture those preferences and favor better schedules without making preferences mandatory.

## What Changes

- Add an optional professor preference parameter to course/catalog/instance data.
- Support preferred days with weights so a professor can rank days they like more.
- Reserve support for preferred rooms with weights; implementation may require a room model before room preferences can affect solving.
- Keep preferences soft: violating a preference SHALL NOT make an otherwise valid schedule unsatisfiable.
- Expose preference information in course details and include preference scoring in solved timetable output.

## Capabilities

### New Capabilities
- `professor-preferences`: Defines optional professor day and room preferences and how the scheduler uses them as soft preferences.

### Modified Capabilities

## Impact

- Affects `Course` JSON data, course catalog entries, scheduling result selection, UI course details, README, and tests.
- Day preferences can be scored against existing `TimeSlot.day()` data.
- Room preferences require either adding rooms to time slots/schedule assignments or deferring room scoring until room-aware scheduling exists.
