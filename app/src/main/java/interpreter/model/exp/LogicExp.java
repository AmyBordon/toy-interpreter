package interpreter.model.exp;

import interpreter.exceptions.ExpressionException;
import interpreter.exceptions.MyException;
import interpreter.exceptions.TypeCheckException;
import interpreter.model.adt.IDictionary;
import interpreter.model.adt.IHeap;
import interpreter.model.type.BoolType;
import interpreter.model.type.IType;
import interpreter.model.type.IntType;
import interpreter.model.value.BoolValue;
import interpreter.model.value.IValue;

public record LogicExp(LogicOp op, IExp left, IExp right) implements IExp {
    @Override
    public IValue eval(IDictionary<String, IValue> symTable, IHeap heap) throws MyException {
        if (!(left.eval(symTable, heap) instanceof BoolValue l))
            throw new ExpressionException("first operand is not a boolean");
        if (!(right.eval(symTable, heap) instanceof BoolValue r))
            throw new ExpressionException("second operand is not a boolean");
        return switch (op) {
            case AND -> new BoolValue(l.val() && r.val());
            case OR -> new BoolValue(l.val() || r.val());
        };
    }

    @Override
    public IType typecheck(IDictionary<String, IType> typeEnv) throws MyException {
        IType t1 = left.typecheck(typeEnv);
        IType t2 = right.typecheck(typeEnv);
        if (!t1.equals(new BoolType()))
            throw new TypeCheckException("first operand of " + this + " is not a boolean");
        if (!t2.equals(new BoolType()))
            throw new TypeCheckException("second operand of " + this + " is not a boolean");
        return new BoolType();
    }

    @Override
    public String toString() { return "(" + left + " " + op + " " + right + ")"; }
}