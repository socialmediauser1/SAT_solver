## Context

`Course` currently has a global `LECTURE_SLOT_COUNT = 2`, and the encoder, decoder, simulation preview, UI labels, README, and tests assume every meeting occupies two consecutive 1.5-hour slots. The catalog and instances already carry course-level scheduling metadata such as `meetingsPerWeek`, so lecture duration belongs on `Course`.

## Goals / Non-Goals

**Goals:**
- Add per-course lecture duration as occupied slot count.
- Support one-slot and two-slot lectures in the SAT constraints and decoded timetable.
- Preserve backward compatibility by defaulting omitted duration to two slots.
- Make catalog, UI, exports, and tests reflect mixed lecture lengths.

**Non-Goals:**
- Supporting arbitrary durations beyond one or two slots.
- Changing the base 1.5-hour period length.
- Adding manual duration editing outside catalog/JSON data.

## Decisions

- Represent duration as `lectureSlotCount` with allowed values 1 and 2. This maps directly to solver occupancy and avoids floating-point hour calculations in scheduling logic.
- Default missing or invalid values to 2 to preserve current behavior for legacy examples and catalog entries.
- Replace uses of `Course.LECTURE_SLOT_COUNT` in encoder, decoder, and simulation preview with `course.lectureSlotCount()`.
- For two-slot lectures, keep the existing same-day adjacency requirement. For one-slot lectures, allow any available slot and occupy only that slot.

## Risks / Trade-offs

- Mixed durations increase the number of valid starts and can change existing schedule outputs. Mitigation: update tests to assert constraints rather than exact incidental placement where possible.
- Invalid catalog values could silently become two slots if defaulted too broadly. Mitigation: document allowed values and add tests for missing and explicit values.
- Export code must calculate each meeting end slot from the specific course duration. Mitigation: add coverage for both one-slot and two-slot export rows.
