package edu.auk.sdt202.sat.scheduling;


public final class VariableMap {

    private final int numCourses;
    private final int numSlots;
    private final int numRooms;

    public VariableMap(int numCourses, int numSlots) {
        this(numCourses, numSlots, 1);
    }

    public VariableMap(int numCourses, int numSlots, int numRooms) {
        this.numCourses = numCourses;
        this.numSlots   = numSlots;
        this.numRooms   = numRooms;
    }

    
    public int variable(int courseIndex, int slotIndex) {
        return variable(courseIndex, slotIndex, 0);
    }

    
    public int variable(int courseIndex, int slotIndex, int roomIndex) {
        return ((courseIndex * numSlots) + slotIndex) * numRooms + roomIndex + 1;
    }

    
    public int courseIndex(int variable) {
        return zeroBased(variable) / (numSlots * numRooms);
    }

    
    public int slotIndex(int variable) {
        return (zeroBased(variable) / numRooms) % numSlots;
    }

    
    public int roomIndex(int variable) {
        return zeroBased(variable) % numRooms;
    }

    
    public int totalVariables() {
        return numCourses * numSlots * numRooms;
    }

    private int zeroBased(int variable) {
        return variable - 1;
    }

    public int numSlots()   { return numSlots; }
    public int numCourses() { return numCourses; }
    public int numRooms()   { return numRooms; }
}
