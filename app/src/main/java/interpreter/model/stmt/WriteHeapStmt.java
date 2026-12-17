package interpreter.model.stmt;

import interpreter.exceptions.MyException;
import interpreter.exceptions.StatementException;
import interpreter.exceptions.TypeCheckException;
import interpreter.model.PrgState;
import interpreter.model.adt.IDictionary;
import interpreter.model.exp.IExp;
import interpreter.model.type.IType;
import interpreter.model.type.RefType;
import interpreter.model.value.IValue;
import interpreter.model.value.RefValue;

import java.util.Optional;

public record WriteHeapStmt(String varName, IExp exp) implements IStmt{
    @Override
    public Optional<PrgState> execute(PrgState state) throws MyException {
        var symTable = state.getSymTable();

        if (!symTable.isDefined(varName))
            throw new StatementException("wH: " + varName + " is not declared");

        IValue value = exp.eval(symTable, state.getHeap());
        if (!(symTable.lookup(varName) instanceof RefValue ref))
            throw new StatementException("wH: " + varName + " is not a reference");
        if(!(value.getType().equals(ref.locationType())))
            throw new StatementException("wH: " + exp + " has a different type");
        if (!state.getHeap().isDefined(ref.address()))
            throw new StatementException("wH: address " + ref.address() + " is not in the heap");
        state.getHeap().update(ref.address(), value);
        return Optional.empty();
    }

    public IDictionary<String, IType> typecheck(IDictionary<String, IType> typeEnv)
            throws MyException {
        if (!typeEnv.isDefined(varName))
            throw new TypeCheckException("writeHeap: variable " + varName + " is not declared");
        IType typeVar = typeEnv.lookup(varName);
        IType typeExp = exp.typecheck(typeEnv);
        if (!typeVar.equals(new RefType(typeExp)))
            throw new TypeCheckException("writeHeap: the variable has type " + typeVar
                    + ", the expression has type " + typeExp);
        return typeEnv;
    }

    @Override
    public String toString() {
        return "wH(" + varName + ", "+ exp + ")";
    }
}
