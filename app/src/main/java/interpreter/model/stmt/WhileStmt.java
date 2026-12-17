package interpreter.model.stmt;

import interpreter.exceptions.MyException;
import interpreter.exceptions.StatementException;
import interpreter.exceptions.TypeCheckException;
import interpreter.model.PrgState;
import interpreter.model.adt.IDictionary;
import interpreter.model.exp.IExp;
import interpreter.model.type.BoolType;
import interpreter.model.type.IType;
import interpreter.model.value.BoolValue;

import java.util.Optional;

public record WhileStmt(IExp cond, IStmt body) implements IStmt {
    @Override
    public Optional<PrgState> execute(PrgState state) throws MyException {
        var symTable = state.getSymTable();
        var heap = state.getHeap();
        if(!(cond.eval(symTable, heap) instanceof BoolValue b))
            throw new StatementException(cond + " is not of type bool");
        if(b.val()) {
            state.getExeStack().push(this);
            state.getExeStack().push(body);
        }
        return Optional.empty();
    }


    public IDictionary<String, IType> typecheck(IDictionary<String, IType> typeEnv)
            throws MyException {
        if (!cond.typecheck(typeEnv).equals(new BoolType()))
            throw new TypeCheckException("the condition of " + this + " is not a boolean");
        body.typecheck(typeEnv.copy());
        return typeEnv;
    }

    @Override public String toString() { return "(while (" + cond + ") " + body + ")"; }
}