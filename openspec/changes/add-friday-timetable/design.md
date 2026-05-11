## Context

`TimeSlot.DAYS` currently contains Monday through Thursday, and generated slot IDs are derived from the day index and period index. The timetable grid, slot generation, add-slot dialog, CSV ordering, and solver adjacency rules all depend on this structured day/period model.

## Goals / Non-Goals

**Goals:**
- Treat Friday as a standard timetable day everywhere generated structured slots are used.
- Preserve the existing seven 1.5-hour period labels for every day.
- Keep existing conflict and adjacency behavior unchanged for all days.

**Non-Goals:**
- Changing period start/end times.
- Adding weekend support or configurable day sets.
- Migrating legacy JSON slots with no day value.

## Decisions

- Extend `TimeSlot.DAYS` with `Fri` instead of adding one-off Friday handling in UI code. This keeps slot generation, display, and ordering driven by the same source of truth.
- Preserve the existing `id = dayIndex * periodCount + period + 1` formula. This makes Friday slot IDs continue naturally after Thursday while keeping generated IDs deterministic.
- Let timetable rendering consume the expanded day array. The timetable view already builds columns from `TimeSlot.DAYS`, so the implementation should avoid duplicating day names.

## Risks / Trade-offs

- Existing tests may assert a 28-slot week. Mitigation: update expectations to 35 generated slots.
- Existing saved instances using generated slot IDs remain readable, but regenerated full slot sets will include additional Friday IDs. Mitigation: keep JSON deserialization unchanged and only change generated defaults.
