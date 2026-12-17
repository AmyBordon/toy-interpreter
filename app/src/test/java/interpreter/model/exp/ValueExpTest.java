package interpreter.model.exp;

import static org.junit.jupiter.api.Assertions.*;
import interpreter.exceptions.MyException;
import interpreter.model.adt.IDictionary;
import interpreter.model.adt.IHeap;
import interpreter.model.adt.MyDictionary;
import interpreter.model.adt.MyHeap;
import interpreter.model.type.BoolType;
import interpreter.model.type.IType;
import interpreter.model.type.IntType;
import interpreter.model.type.StringType;
import interpreter.model.value.BoolValue;
import interpreter.model.value.IValue;
import interpreter.model.value.IntValue;
import interpreter.model.value.StringValue;
import org.junit.jupiter.api.Test;

class ValueExpTest {
    private final IDictionary<String, IValue> symTable = new MyDictionary<>();
    private final IHeap heap = new MyHeap();
    @Test
    void returnsItsIntValue() throws MyException {
        IExp e = new ValueExp(new IntValue(7));
        assertEquals(new IntValue(7), e.eval(symTable, heap));
    }

    @Test
    void returnsItsBoolValue() throws MyException {
        IExp e = new ValueExp(new BoolValue(true));
        assertEquals(new BoolValue(true), e.eval(symTable, heap));
    }

    @Test
    void toStringPrintsTheValue() {
        assertEquals("7", new ValueExp(new IntValue(7)).toString());
    }

    @Test
    void typeCheckGivesTheTypeOfTheValue() throws MyException {
        IDictionary<String, IType> env = new MyDictionary<>();

        assertEquals(new IntType(), new ValueExp(new IntValue(1)).typecheck(env));
        assertEquals(new BoolType(), new ValueExp(new BoolValue(true)).typecheck(env));
        assertEquals(new StringType(), new ValueExp(new StringValue("a")).typecheck(env));
    }
}