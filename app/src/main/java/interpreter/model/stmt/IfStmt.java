package interpreter.model.stmt;

import interpreter.exceptions.MyException;
import interpreter.exceptions.StatementException;
import interpreter.model.PrgState;
import interpreter.model.exp.IExp;
import interpreter.model.value.BoolValue;

import java.util.Optional;

public record IfStmt(IExp cond, IStmt thenS, IStmt elseS) implements IStmt{
    @Override
    public Optional<PrgState> execute(PrgState state) throws MyException {
        var value = cond.eval(state.getSymTable(), state.getHeap());

        if (!(value instanceof BoolValue))
            throw new StatementException("condition is not a boolean");

        if (value.equals(new BoolValue(true))) {
            state.getExeStack().push(thenS);
        } else {
            state.getExeStack().push(elseS);
        }

        return Optional.empty();
    }

    @Override
    public String toString() {
        return "(if " + cond + " then " + thenS + " else " + elseS + ")";
    }
}

