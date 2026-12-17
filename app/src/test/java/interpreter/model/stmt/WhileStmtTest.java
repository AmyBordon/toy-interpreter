package interpreter.model.stmt;

import interpreter.exceptions.ADTException;
import interpreter.exceptions.MyException;
import interpreter.exceptions.StatementException;
import interpreter.exceptions.TypeCheckException;
import interpreter.model.PrgState;
import interpreter.model.adt.IDictionary;
import interpreter.model.adt.MyDictionary;
import interpreter.model.exp.*;
import interpreter.model.type.IType;
import interpreter.model.type.IntType;
import interpreter.model.value.BoolValue;
import interpreter.model.value.IntValue;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

public class WhileStmtTest {
    private PrgState state;

    @BeforeEach
    void setUp() throws ADTException {
        state = PrgState.of(new NopStmt());
        state.getExeStack().pop();   // remove the initial program so the stack starts empty
    }

    private static IStmt printNum(int n) {
        return new PrintStmt(new ValueExp(new IntValue(n)));
    }
    private static IExp bool(boolean b) {
        return new ValueExp(new BoolValue(b));
    }

    @Test
    void zeroIterations() throws MyException {
        IStmt innerStmt = printNum(1);
        new WhileStmt(bool(false), innerStmt).execute(state);
        assertTrue(state.getExeStack().isEmpty());
    }

    @Test
    void moreIterations() throws MyException {
        state.getSymTable().put("a", new BoolValue(true));
        IStmt innerStmt = printNum(1);
        WhileStmt w = new WhileStmt(new VarExp("a"), innerStmt);
        w.execute(state);
        assertEquals(innerStmt, state.getExeStack().pop());
        assertEquals(w, state.getExeStack().pop());
        assertTrue(state.getExeStack().isEmpty());
    }

    @Test
    void nonBooleanCond() throws MyException {
        state.getSymTable().put("a", new IntValue(10));
        IStmt innerStmt = printNum(1);
        assertThrows(StatementException.class, () -> new
                WhileStmt(new VarExp("a"), innerStmt).execute(state));
    }


    @Test
    void innerErrorPropagates() throws MyException {
        state.getSymTable().put("a", new BoolValue(true));
        state.getSymTable().put("x", new IntValue(0));
        IStmt innerStmt = new AssignStmt("x", bool(true)); // tip incompatibil
        new WhileStmt(new VarExp("a"), innerStmt).execute(state);
        assertThrows(StatementException.class, () ->
                state.getExeStack().pop().execute(state));
    }

    @Test
    void createsNoNewThreadWhenTheConditionIsTrue() throws MyException {
        assertTrue(new WhileStmt(bool(true), printNum(1)).execute(state).isEmpty());
    }

    @Test
    void createsNoNewThreadWhenTheConditionIsFalse() throws MyException {
        assertTrue(new WhileStmt(bool(false), printNum(1)).execute(state).isEmpty());
    }

    //typechecker

    @Test
    void typeCheckAcceptsAWellTypedLoop() throws MyException {
        IDictionary<String, IType> env = new MyDictionary<>();
        env.put("v", new IntType());
        var loop = new WhileStmt(
                new RelationalExp(RelOp.GT, new VarExp("v"), new ValueExp(new IntValue(0))),
                new PrintStmt(new VarExp("v")));

        assertDoesNotThrow(() -> loop.typecheck(env));
    }

    @Test
    void typeCheckRejectsAConditionThatIsNotABoolean() throws MyException {
        IDictionary<String, IType> env = new MyDictionary<>();
        env.put("v", new IntType());
        var loop = new WhileStmt(new VarExp("v"), new PrintStmt(new VarExp("v")));

        assertThrows(TypeCheckException.class, () -> loop.typecheck(env));
    }

    @Test
    void typeCheckRejectsAnUndeclaredVariableInTheCondition() {
        IDictionary<String, IType> env = new MyDictionary<>();
        var loop = new WhileStmt(new VarExp("missing"), new NopStmt());

        assertThrows(TypeCheckException.class, () -> loop.typecheck(env));
    }

    @Test
    void typeCheckRejectsAnIllTypedBody() throws MyException {
        IDictionary<String, IType> env = new MyDictionary<>();
        env.put("v", new IntType());
        var loop = new WhileStmt(new ValueExp(new BoolValue(true)),
                new AssignStmt("v", new ValueExp(new BoolValue(true))));

        assertThrows(TypeCheckException.class, () -> loop.typecheck(env));
    }

    @Test
    void aVariableDeclaredInTheBodyIsUnknownAfterTheLoop() {
        IDictionary<String, IType> env = new MyDictionary<>();
        IStmt program = new CompStmt(
                new WhileStmt(new ValueExp(new BoolValue(true)),
                        new VarDeclStmt("x", new IntType())),
                new PrintStmt(new VarExp("x")));

        assertThrows(TypeCheckException.class, () -> program.typecheck(env));
    }

    @Test
    void theEnvironmentAfterTheLoopHasTheSameVariablesAsBefore() throws MyException {
        IDictionary<String, IType> env = new MyDictionary<>();
        env.put("v", new IntType());
        var loop = new WhileStmt(new ValueExp(new BoolValue(true)),
                new VarDeclStmt("x", new IntType()));

        loop.typecheck(env);

        assertEquals(Map.of("v", new IntType()), env.toMap());
    }
}
