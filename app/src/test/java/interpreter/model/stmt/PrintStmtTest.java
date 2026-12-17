package interpreter.model.stmt;
import interpreter.exceptions.MyException;
import interpreter.exceptions.TypeCheckException;
import interpreter.model.PrgState;
import interpreter.model.adt.IDictionary;
import interpreter.model.adt.MyDictionary;
import interpreter.model.adt.MyList;
import interpreter.model.adt.MyStack;
import interpreter.model.exp.*;
import interpreter.model.type.IType;
import interpreter.model.type.IntType;
import interpreter.model.type.RefType;
import interpreter.model.value.BoolValue;
import interpreter.model.value.IntValue;
import interpreter.model.value.StringValue;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

class PrintStmtTest {
    private PrgState state;

    @BeforeEach
    void setUp() {
        state = PrgState.of(new NopStmt());
    }

    @Test
    void printAppendsValueToOut() throws MyException {
        new PrintStmt(new ValueExp(new IntValue(7))).execute(state);
        assertEquals(new IntValue(7), state.getOut().get(0));
    }

    @Test
    void printEvaluatesVariables() throws MyException {
        state.getSymTable().put("v", new IntValue(2));
        new PrintStmt(new VarExp("v")).execute(state);
        assertEquals(new IntValue(2), state.getOut().get(0));
    }

    @Test
    void printsAreAppendedInOrder() throws MyException {
        new PrintStmt(new ValueExp(new IntValue(1))).execute(state);
        new PrintStmt(new ValueExp(new IntValue(2))).execute(state);
        assertEquals(new IntValue(1), state.getOut().get(0));
        assertEquals(new IntValue(2), state.getOut().get(1));
    }

    @Test
    void printOfUndefinedVariableThrows() {
        assertThrows(MyException.class,
                () -> new PrintStmt(new VarExp("x")).execute(state));
    }

    @Test
    void createsNoNewThread() throws MyException {
        assertTrue(new PrintStmt(new ValueExp(new IntValue(1))).execute(state).isEmpty());
    }

    //typechecker
    @Test
    void typeCheckAcceptsAnIntExpression() throws MyException {
        IDictionary<String, IType> env = new MyDictionary<>();
        assertDoesNotThrow(() -> new PrintStmt(new ValueExp(new IntValue(5))).typecheck(env));
    }

    @Test
    void typeCheckAcceptsABoolExpression() {
        IDictionary<String, IType> env = new MyDictionary<>();
        assertDoesNotThrow(() -> new PrintStmt(new ValueExp(new BoolValue(true))).typecheck(env));
    }

    @Test
    void typeCheckAcceptsAStringExpression() {
        IDictionary<String, IType> env = new MyDictionary<>();
        assertDoesNotThrow(() -> new PrintStmt(new ValueExp(new StringValue("abc"))).typecheck(env));
    }

    @Test
    void typeCheckAcceptsAReference() throws MyException {
        IDictionary<String, IType> env = new MyDictionary<>();
        env.put("v", new RefType(new IntType()));
        assertDoesNotThrow(() -> new PrintStmt(new VarExp("v")).typecheck(env));
    }

    @Test
    void typeCheckRejectsAnUndeclaredVariable() {
        IDictionary<String, IType> env = new MyDictionary<>();
        assertThrows(TypeCheckException.class,
                () -> new PrintStmt(new VarExp("x")).typecheck(env));
    }

    @Test
    void typeCheckRejectsAnIllTypedExpressionInsidePrint() {
        IDictionary<String, IType> env = new MyDictionary<>();
        IExp illTyped = new ArithExp(ArithOp.ADD,
                new ValueExp(new BoolValue(true)), new ValueExp(new IntValue(1)));
        assertThrows(TypeCheckException.class,
                () -> new PrintStmt(illTyped).typecheck(env));
    }

    @Test
    void typeCheckDoesNotChangeTheEnvironment() throws MyException {
        IDictionary<String, IType> env = new MyDictionary<>();
        env.put("v", new IntType());

        new PrintStmt(new VarExp("v")).typecheck(env);

        assertEquals(Map.of("v", new IntType()), env.toMap());
    }
}
