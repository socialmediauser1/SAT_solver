package edu.auk.sdt202.sat.solver;


public interface SolverStepListener {

    enum EventType {
        DECISION,       
        PROPAGATION,    
        PURE_LITERAL,   
        CONFLICT,       
        BACKTRACK,      
        LEARN_CLAUSE    
    }

    

    void onStep(EventType type, int variable, Boolean value);

    
    default boolean isCancelled() { return false; }
}
