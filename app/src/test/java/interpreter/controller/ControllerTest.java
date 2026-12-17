package interpreter.controller;

import interpreter.exceptions.MyException;
import interpreter.exceptions.StatementException;
import interpreter.model.PrgState;
import interpreter.model.exp.ReadHeapExp;
import interpreter.model.exp.RelOp;
import interpreter.model.exp.RelationalExp;
import interpreter.model.exp.ValueExp;
import interpreter.model.exp.VarExp;
import interpreter.model.stmt.AssignStmt;
import interpreter.model.stmt.CompStmt;
import interpreter.model.stmt.ForkStmt;
import interpreter.model.stmt.IStmt;
import interpreter.model.stmt.IfStmt;
import interpreter.model.stmt.NewStmt;
import interpreter.model.stmt.NopStmt;
import interpreter.model.stmt.PrintStmt;
import interpreter.model.stmt.VarDeclStmt;
import interpreter.model.type.IntType;
import interpreter.model.type.RefType;
import interpreter.model.value.IntValue;
import interpreter.model.value.RefValue;
import interpreter.repository.IRepository;
import interpreter.repository.Repository;
import interpreter.view.Examples;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

import static org.junit.jupiter.api.Assertions.*;

public class ControllerTest {
    @TempDir
    Path dir;

    private IRepository repo;   // the repository of the last run

    // ---------- helpers ----------

    private PrgState run(IStmt program) throws MyException, InterruptedException {
        PrgState state = PrgState.of(program);
        repo = new Repository(state, dir.resolve("log.txt").toString());
        new Controller(repo, false).allStep(); // display off
        return state;
    }

    private Controller controller() {
        PrgState state = PrgState.of(new NopStmt());
        return new Controller(new Repository(state, dir.resolve("unused.txt").toString()), false);
    }

    /** a1; a2; a3 ... as nested CompStmts */
    private static IStmt seq(IStmt... statements) {
        IStmt result = statements[statements.length - 1];
        for (int i = statements.length - 2; i >= 0; i--)
            result = new CompStmt(statements[i], result);
        return result;
    }

    /** count NopStmts in a row: a delay of the thread that executes them */
    private static IStmt nops(int count) {
        IStmt[] list = new IStmt[count];
        Arrays.fill(list, new NopStmt());
        return seq(list);
    }

    private static ValueExp num(int n) {
        return new ValueExp(new IntValue(n));
    }

    /** The printed ints in increasing order: for tests where the order of Out may vary. */
    private static List<Integer> sortedOut(PrgState state) {
        return state.getOut().toList().stream()
                .map(v -> ((IntValue) v).val())
                .sorted()
                .toList();
    }

    private static PrgState completedState() throws MyException {
        PrgState state = PrgState.of(new NopStmt());
        state.getExeStack().pop();
        return state;
    }

    // ---------- examples 1-3 ----------

    @Test
    void example1PrintsTwo() throws Exception {
        PrgState state = run(Examples.EX1);
        assertTrue(state.getExeStack().isEmpty());
        assertEquals(1, state.getOut().size());
        assertEquals(new IntValue(2), state.getOut().get(0));
    }

    @Test
    void example2PrintsEighteen() throws Exception {
        PrgState state = run(Examples.EX2);
        assertTrue(state.getExeStack().isEmpty());
        assertEquals(1, state.getOut().size());
        assertEquals(new IntValue(18), state.getOut().get(0));
    }

    @Test
    void example3PrintsTwo() throws Exception {
        PrgState state = run(Examples.EX3);
        assertTrue(state.getExeStack().isEmpty());
        assertEquals(1, state.getOut().size());
        assertEquals(new IntValue(2), state.getOut().get(0));
    }

    // ---------- example 4 (files): input files live in the temp folder ----------

    @Test
    void example4PrintsFifteenAndFifty() throws Exception {
        Path in = dir.resolve("test.in");
        Files.writeString(in, "15\n50\n");

        PrgState state = run(Examples.fileExample(in.toString()));

        assertTrue(state.getExeStack().isEmpty());
        assertEquals(2, state.getOut().size());
        assertEquals(new IntValue(15), state.getOut().get(0));
        assertEquals(new IntValue(50), state.getOut().get(1));
    }

    @Test
    void example4ClosesTheFile() throws Exception {
        Path in = dir.resolve("test.in");
        Files.writeString(in, "15\n50\n");

        PrgState state = run(Examples.fileExample(in.toString()));

        assertTrue(state.getFileTable().toMap().isEmpty());
    }

    @Test
    void example4WithAnEmptyFilePrintsZeroAndZero() throws Exception {
        Path in = dir.resolve("test.in");
        Files.writeString(in, "");

        PrgState state = run(Examples.fileExample(in.toString()));

        assertEquals(2, state.getOut().size());
        assertEquals(new IntValue(0), state.getOut().get(0));
        assertEquals(new IntValue(0), state.getOut().get(1));
    }

    // ---------- example 5 (relational) ----------

    @Test
    void example5Prints5() throws Exception {
        PrgState state = run(Examples.EX5);
        assertTrue(state.getExeStack().isEmpty());
        assertEquals(1, state.getOut().size());
        assertEquals(new IntValue(5), state.getOut().get(0));
    }

    @Test
    void relationalIfTakesTheElseBranchWhenTheConditionIsFalse() throws Exception {
        // same program as Ex5 but with a = 9, so (a < b) is false and print(b) runs
        IStmt program = seq(
                new VarDeclStmt("a", new IntType()),
                new VarDeclStmt("b", new IntType()),
                new AssignStmt("a", num(9)),
                new AssignStmt("b", num(7)),
                new IfStmt(new RelationalExp(RelOp.LT, new VarExp("a"), new VarExp("b")),
                        new PrintStmt(new VarExp("a")),
                        new PrintStmt(new VarExp("b"))));

        PrgState state = run(program);

        assertEquals(1, state.getOut().size());
        assertEquals(new IntValue(7), state.getOut().get(0));
    }

    // ---------- examples 6-10 (heap and while) ----------

    @Test
    void example6PrintsTheTwoReferences() throws Exception {
        PrgState state = run(Examples.EX6);

        assertEquals(List.of(new RefValue(1, new IntType()),
                        new RefValue(2, new RefType(new IntType()))),
                state.getOut().toList());
    }

    @Test
    void example6LeavesTheHeapAndTheSymTableOfThePaper() throws Exception {
        PrgState state = run(Examples.EX6);

        assertEquals(Map.of(1, new IntValue(20), 2, new RefValue(1, new IntType())),
                state.getHeap().getContent());
        assertEquals(new RefValue(1, new IntType()), state.getSymTable().lookup("v"));
        assertEquals(new RefValue(2, new RefType(new IntType())), state.getSymTable().lookup("a"));
    }

    @Test
    void example7PrintsTwentyAndTwentyFive() throws Exception {
        PrgState state = run(Examples.EX7);

        assertEquals(List.of(new IntValue(20), new IntValue(25)), state.getOut().toList());
    }

    @Test
    void example8PrintsTwentyAndThirtyFive() throws Exception {
        PrgState state = run(Examples.EX8);

        assertEquals(List.of(new IntValue(20), new IntValue(35)), state.getOut().toList());
    }

    @Test
    void example8LeavesOnlyTheWrittenValueInTheHeap() throws Exception {
        PrgState state = run(Examples.EX8);

        assertEquals(Map.of(1, new IntValue(30)), state.getHeap().getContent());
    }

    @Test
    void example9PrintsTwentyBecauseTheCollectorIsSafe() throws Exception {
        PrgState state = run(Examples.EX9);

        assertEquals(List.of(new IntValue(20)), state.getOut().toList());
    }

    @Test
    void example10CountsDown() throws Exception {
        PrgState state = run(Examples.EX10);

        assertEquals(List.of(new IntValue(4), new IntValue(3), new IntValue(2),
                new IntValue(1), new IntValue(0)), state.getOut().toList());
    }

    // ---------- example 11 (fork) ----------

    @Test
    void example11PrintsTheFourValuesOfThePaper() throws Exception {
        PrgState state = run(Examples.EX11);

        // the order of Out may vary, so only the values are compared
        assertEquals(List.of(10, 30, 30, 32), sortedOut(state));
    }

    @Test
    void example11KeepsTheVariablesOfTheMainThread() throws Exception {
        PrgState state = run(Examples.EX11);

        assertEquals(new IntValue(10), state.getSymTable().lookup("v"));
        assertEquals(new RefValue(1, new IntType()), state.getSymTable().lookup("a"));
    }

    @Test
    void example11LeavesTheWrittenValueInTheSharedHeap() throws Exception {
        PrgState state = run(Examples.EX11);

        assertEquals(Map.of(1, new IntValue(30)), state.getHeap().getContent());
    }

    @Test
    void example11GivesTheChildThreadItsOwnVariable() throws Exception {
        PrgState main = run(Examples.EX11);

        // the repository keeps the states of the last round: here, the child
        PrgState child = repo.getPrgList().stream()
                .filter(p -> p.getId() != main.getId())
                .findFirst().orElseThrow();

        assertEquals(new IntValue(32), child.getSymTable().lookup("v"));
        assertEquals(new IntValue(10), main.getSymTable().lookup("v"));
    }

    // ---------- the scheduler: threads ----------

    @Test
    void theProgramEndsOnlyWhenAllTheThreadsHaveCompleted() throws Exception {
        // the main thread finishes long before the child prints
        IStmt program = seq(
                new ForkStmt(seq(nops(6), new PrintStmt(num(1)))),
                new NopStmt());

        PrgState state = run(program);

        assertEquals(List.of(1), sortedOut(state));
    }

    @Test
    void aForkInsideAForkRunsTheGrandchild() throws Exception {
        IStmt program = new ForkStmt(new ForkStmt(new PrintStmt(num(5))));

        PrgState state = run(program);

        assertEquals(List.of(5), sortedOut(state));
    }

    @Test
    void severalChildrenAllRun() throws Exception {
        IStmt program = seq(
                new ForkStmt(new PrintStmt(num(1))),
                new ForkStmt(new PrintStmt(num(2))),
                new ForkStmt(new PrintStmt(num(3))));

        PrgState state = run(program);

        assertEquals(List.of(1, 2, 3), sortedOut(state));
    }

    @Test
    void aChangeInTheChildIsNotSeenByTheMainThread() throws Exception {
        IStmt program = seq(
                new VarDeclStmt("v", new IntType()),
                new AssignStmt("v", num(1)),
                new ForkStmt(new AssignStmt("v", num(2))),
                nops(5),
                new PrintStmt(new VarExp("v")));

        PrgState state = run(program);

        assertEquals(List.of(1), sortedOut(state));
        assertEquals(new IntValue(1), state.getSymTable().lookup("v"));
    }

    // ---------- the scheduler: errors ----------

    @Test
    void anErrorInTheMainThreadIsReportedAsTheOriginalException() {
        IStmt program = new AssignStmt("x", num(1));   // x is not declared

        var ex = assertThrows(StatementException.class, () -> run(program));

        assertEquals("variable x was not declared", ex.getMessage());
    }

    @Test
    void anErrorInAChildThreadIsReportedAsTheOriginalException() {
        IStmt program = seq(new ForkStmt(new AssignStmt("x", num(1))), nops(5));

        var ex = assertThrows(StatementException.class, () -> run(program));

        assertEquals("variable x was not declared", ex.getMessage());
    }

    // ---------- the scheduler: removeCompletedPrg ----------

    @Test
    void removeCompletedPrgKeepsOnlyTheRunningStates() throws Exception {
        PrgState running = PrgState.of(new NopStmt());
        PrgState completed = completedState();

        List<PrgState> result = controller().removeCompletedPrg(List.of(running, completed));

        assertEquals(1, result.size());
        assertSame(running, result.get(0));
    }

    @Test
    void removeCompletedPrgKeepsAllTheRunningStates() {
        PrgState first = PrgState.of(new NopStmt());
        PrgState second = PrgState.of(new NopStmt());

        List<PrgState> result = controller().removeCompletedPrg(List.of(first, second));

        assertEquals(List.of(first, second), result);
    }

    @Test
    void removeCompletedPrgRemovesEverythingWhenAllHaveCompleted() throws Exception {
        List<PrgState> result = controller().removeCompletedPrg(
                List.of(completedState(), completedState()));

        assertTrue(result.isEmpty());
    }

    @Test
    void removeCompletedPrgOfAnEmptyListIsEmpty() {
        assertTrue(controller().removeCompletedPrg(List.of()).isEmpty());
    }

    @Test
    void removeCompletedPrgReturnsAListThatCanBeExtended() {
        PrgState running = PrgState.of(new NopStmt());

        List<PrgState> result = controller().removeCompletedPrg(List.of(running));

        assertDoesNotThrow(() -> result.add(PrgState.of(new NopStmt())));
    }

    // ---------- the garbage collector with several threads ----------

    @Test
    void aLocationReachableOnlyFromTheSymTableOfAChildIsKept() throws Exception {
        // v -> 1 is copied into the child; then the main thread moves v to location 2,
        // so location 1 is referred to only by the child, which reads it much later
        IStmt program = seq(
                new VarDeclStmt("v", new RefType(new IntType())),
                new NewStmt("v", num(20)),
                new ForkStmt(seq(nops(6), new PrintStmt(new ReadHeapExp(new VarExp("v"))))),
                new NewStmt("v", num(30)),
                nops(4));

        PrgState state = run(program);

        assertEquals(List.of(20), sortedOut(state));
    }

    // ---------- the log file ----------

    @Test
    void logFileContainsTheFiveSectionsInOrder() throws Exception {
        run(Examples.EX1);
        String log = Files.readString(dir.resolve("log.txt"));
        int a = log.indexOf("ExeStack:"), b = log.indexOf("SymTable:"),
                c = log.indexOf("Out:"), d = log.indexOf("FileTable:"),
                e = log.indexOf("Heap:");
        assertTrue(0 <= a && a < b && b < c && c < d && d < e);
    }

    @Test
    void logFileStartsWithTheIdOfTheThread() throws Exception {
        run(Examples.EX1);
        String log = Files.readString(dir.resolve("log.txt"));

        assertTrue(log.startsWith("Id: "));
    }

    @Test
    void logOfAProgramWithoutForkHasOneThreadId() throws Exception {
        run(Examples.EX1);

        assertEquals(1, threadIdsInTheLog().size());
    }

    @Test
    void logOfAProgramWithForkShowsTwoThreads() throws Exception {
        run(Examples.EX11);

        assertEquals(2, threadIdsInTheLog().size());
    }

    private Set<String> threadIdsInTheLog() throws Exception {
        return Files.readString(dir.resolve("log.txt")).lines()
                .filter(line -> line.startsWith("Id: "))
                .collect(Collectors.toSet());
    }
}
