package interpreter.model.stmt;

import interpreter.exceptions.MyException;
import interpreter.model.PrgState;
import interpreter.model.adt.IDictionary;
import interpreter.model.type.IType;

import java.util.Optional;

public record CompStmt(IStmt first, IStmt second) implements IStmt { // S1
    @Override
    public Optional<PrgState> execute(PrgState state) {
        state.getExeStack().push(second);
        state.getExeStack().push(first);
        return Optional.empty();
    }

    // CompStmt – the environment after the first statement is used for the second
    public IDictionary<String, IType> typecheck(IDictionary<String, IType> typeEnv)
            throws MyException {
        return second.typecheck(first.typecheck(typeEnv));
    }

    @Override public String toString() { return "(" + first + "; " + second + ")"; }
}

