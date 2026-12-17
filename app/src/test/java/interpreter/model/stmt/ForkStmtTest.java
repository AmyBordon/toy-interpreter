package interpreter.model.stmt;

import static org.junit.jupiter.api.Assertions.*;

import interpreter.exceptions.MyException;
import interpreter.exceptions.TypeCheckException;
import interpreter.model.PrgState;
import interpreter.model.adt.IDictionary;
import interpreter.model.adt.MyDictionary;
import interpreter.model.exp.ValueExp;
import interpreter.model.exp.VarExp;
import interpreter.model.type.IType;
import interpreter.model.type.IntType;
import interpreter.model.value.BoolValue;
import interpreter.model.value.IntValue;
import interpreter.model.value.RefValue;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class ForkStmtTest {
    private PrgState parent;

    @BeforeEach
    void setUp() throws MyException {
        parent = PrgState.of(new NopStmt());
        new VarDeclStmt("v", new IntType()).execute(parent);   // v -> 0
    }

    private static IStmt assignV(int n) {
        return new AssignStmt("v", new ValueExp(new IntValue(n)));
    }

    private PrgState fork(IStmt body) throws MyException {
        return new ForkStmt(body).execute(parent).orElseThrow();
    }

    @Test
    void forkCreatesAProgramState() throws MyException {
        Optional<PrgState> result = new ForkStmt(new NopStmt()).execute(parent);

        assertTrue(result.isPresent());
    }

    @Test
    void theChildHasANewId() throws MyException {
        PrgState child = fork(new NopStmt());

        assertNotEquals(parent.getId(), child.getId());
    }

    @Test
    void twoForksGiveTwoDifferentIds() throws MyException {
        PrgState first = fork(new NopStmt());
        PrgState second = fork(new NopStmt());

        assertNotEquals(first.getId(), second.getId());
    }

    @Test
    void theChildStartsWithTheForkedStatementOnItsStack() throws MyException {
        IStmt body = assignV(32);

        PrgState child = fork(body);

        assertEquals(List.of(body), child.getExeStack().toList());
    }

    @Test
    void theChildHasItsOwnStack() throws MyException {
        PrgState child = fork(new NopStmt());

        assertNotSame(parent.getExeStack(), child.getExeStack());
    }

    @Test
    void forkDoesNotExecuteTheBody() throws MyException {
        PrgState child = fork(assignV(32));

        assertEquals(new IntValue(0), child.getSymTable().lookup("v"));
    }

    @Test
    void forkDoesNotChangeTheStackOfTheParent() throws MyException {
        List<IStmt> before = parent.getExeStack().toList();

        fork(new NopStmt());

        assertEquals(before, parent.getExeStack().toList());
    }

    @Test
    void theHeapIsShared() throws MyException {
        PrgState child = fork(new NopStmt());

        assertSame(parent.getHeap(), child.getHeap());
    }

    @Test
    void theOutIsShared() throws MyException {
        PrgState child = fork(new NopStmt());

        assertSame(parent.getOut(), child.getOut());
    }

    @Test
    void theFileTableIsShared() throws MyException {
        PrgState child = fork(new NopStmt());

        assertSame(parent.getFileTable(), child.getFileTable());
    }

    @Test
    void theSymTableIsACopy() throws MyException {
        PrgState child = fork(new NopStmt());

        assertNotSame(parent.getSymTable(), child.getSymTable());
    }

    @Test
    void theCopyHasTheVariablesOfTheParent() throws MyException {
        parent.getSymTable().put("w", new IntValue(7));

        PrgState child = fork(new NopStmt());

        assertEquals(new IntValue(0), child.getSymTable().lookup("v"));
        assertEquals(new IntValue(7), child.getSymTable().lookup("w"));
    }

    @Test
    void aChangeOfAVariableInTheChildIsNotSeenByTheParent() throws MyException {
        PrgState child = fork(assignV(32));

        child.oneStep();   // v = 32 in the child

        assertEquals(new IntValue(32), child.getSymTable().lookup("v"));
        assertEquals(new IntValue(0), parent.getSymTable().lookup("v"));
    }

    @Test
    void aChangeOfAVariableInTheParentIsNotSeenByTheChild() throws MyException {
        PrgState child = fork(new NopStmt());

        assignV(10).execute(parent);

        assertEquals(new IntValue(10), parent.getSymTable().lookup("v"));
        assertEquals(new IntValue(0), child.getSymTable().lookup("v"));
    }

    @Test
    void aVariableDeclaredInTheChildDoesNotExistInTheParent() throws MyException {
        PrgState child = fork(new VarDeclStmt("w", new IntType()));

        child.oneStep();

        assertTrue(child.getSymTable().isDefined("w"));
        assertFalse(parent.getSymTable().isDefined("w"));
    }

    @Test
    void aWriteToTheHeapInTheChildIsSeenByTheParent() throws MyException {
        int address = parent.getHeap().allocate(new IntValue(22));
        parent.getSymTable().put("a", new RefValue(address, new IntType()));
        PrgState child = fork(new WriteHeapStmt("a", new ValueExp(new IntValue(30))));

        child.oneStep();

        assertEquals(new IntValue(30), parent.getHeap().get(address));
    }

    @Test
    void aPrintInTheChildAppearsInTheOutOfTheParent() throws MyException {
        PrgState child = fork(new PrintStmt(new VarExp("v")));

        child.oneStep();

        assertEquals(1, parent.getOut().size());
        assertEquals(new IntValue(0), parent.getOut().get(0));
    }


    @Test
    void aForkInsideAForkCreatesAGrandchildWhenTheChildExecutesIt() throws MyException {
        PrgState child = fork(new ForkStmt(new NopStmt()));

        Optional<PrgState> grandchild = child.oneStep();

        assertTrue(grandchild.isPresent());
        assertNotEquals(child.getId(), grandchild.get().getId());
        assertNotEquals(parent.getId(), grandchild.get().getId());
    }

    @Test
    void toStringShowsTheStatementInForkForm() {
        assertEquals("fork(nop)", new ForkStmt(new NopStmt()).toString());
    }


    //typechecker
    @Test
    void typeCheckAcceptsAWellTypedBodyThatUsesTheOuterVariables() throws MyException {
        IDictionary<String, IType> env = new MyDictionary<>();
        env.put("v", new IntType());

        assertDoesNotThrow(() -> new ForkStmt(new AssignStmt("v", new ValueExp(new IntValue(1)))).typecheck(env));
    }

    @Test
    void typeCheckRejectsAnIllTypedBody() throws MyException {
        IDictionary<String, IType> env = new MyDictionary<>();
        env.put("v", new IntType());

        assertThrows(TypeCheckException.class,
                () -> new ForkStmt(new AssignStmt("v", new ValueExp(new BoolValue(true)))).typecheck(env));
    }

    @Test
    void aVariableDeclaredInTheForkIsUnknownAfterIt() {
        IDictionary<String, IType> env = new MyDictionary<>();
        IStmt program = new CompStmt(
                new ForkStmt(new VarDeclStmt("w", new IntType())),
                new PrintStmt(new VarExp("w")));

        assertThrows(TypeCheckException.class, () -> program.typecheck(env));
    }
}