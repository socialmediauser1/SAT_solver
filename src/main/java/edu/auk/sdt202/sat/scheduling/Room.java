package edu.auk.sdt202.sat.scheduling;

import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonValue;

import java.util.List;
import java.util.Objects;


public final class Room {

    public static final List<Room> DEFAULT_ROOMS = List.of(
            new Room("305"),
            new Room("301"),
            new Room("310"),
            new Room("311"),
            new Room("410"),
            new Room("405"));

    private final String id;

    @JsonCreator(mode = JsonCreator.Mode.DELEGATING)
    public Room(String id) {
        if (id == null || id.isBlank()) {
            throw new IllegalArgumentException("Room id must not be blank");
        }
        this.id = id;
    }

    @JsonValue
    public String id() {
        return id;
    }

    @Override
    public String toString() {
        return id;
    }

    @Override
    public boolean equals(Object other) {
        return other instanceof Room room && id.equals(room.id);
    }

    @Override
    public int hashCode() {
        return Objects.hash(id);
    }
}
