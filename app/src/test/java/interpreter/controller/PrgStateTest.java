package interpreter.controller;

import static org.junit.jupiter.api.Assertions.*;

import interpreter.exceptions.MyException;
import interpreter.exceptions.StatementException;
import interpreter.model.PrgState;
import interpreter.model.exp.ValueExp;
import interpreter.model.stmt.CompStmt;
import interpreter.model.stmt.ForkStmt;
import interpreter.model.stmt.IStmt;
import interpreter.model.stmt.NopStmt;
import interpreter.model.stmt.PrintStmt;
import interpreter.model.value.IntValue;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import org.junit.jupiter.api.Test;

class PrgStateTest {


    @Test
    void twoStatesHaveDifferentIds() {
        PrgState first = PrgState.of(new NopStmt());
        PrgState second = PrgState.of(new NopStmt());

        assertNotEquals(first.getId(), second.getId());
    }

    @Test
    void theIdOfAStateNeverChanges() {
        PrgState state = PrgState.of(new NopStmt());
        int before = state.getId();

        PrgState.of(new NopStmt());

        assertEquals(before, state.getId());
    }

    @Test
    void statesCreatedAtTheSameTimeGetDistinctIds() throws Exception {
        int count = 1_000;
        Set<Integer> ids = new HashSet<>();

        try (var executor = Executors.newFixedThreadPool(8)) {
            List<Future<Integer>> futures = new ArrayList<>();
            for (int i = 0; i < count; i++)
                futures.add(executor.submit(() -> PrgState.of(new NopStmt()).getId()));
            for (Future<Integer> future : futures)
                ids.add(future.get());
        }

        assertEquals(count, ids.size());
    }


    @Test
    void aNewStateIsNotCompleted() {
        assertTrue(PrgState.of(new NopStmt()).isNotCompleted());
    }

    @Test
    void aStateWithAnEmptyStackIsCompleted() throws Exception {
        PrgState state = PrgState.of(new NopStmt());

        state.getExeStack().pop();

        assertFalse(state.isNotCompleted());
    }

    @Test
    void aStateBecomesCompletedAfterItsLastStep() throws Exception {
        PrgState state = PrgState.of(new NopStmt());

        state.oneStep();

        assertFalse(state.isNotCompleted());
    }

    @Test
    void aStateWithSeveralStatementsIsNotCompletedAfterTheFirstStep() throws Exception {
        PrgState state = PrgState.of(new CompStmt(new NopStmt(), new NopStmt()));

        state.oneStep();

        assertTrue(state.isNotCompleted());
    }


    @Test
    void oneStepOnAnEmptyStackThrows() throws Exception {
        PrgState state = PrgState.of(new NopStmt());
        state.getExeStack().pop();

        assertThrows(StatementException.class, () -> state.oneStep());
    }

    @Test
    void oneStepExecutesExactlyOneRule() throws Exception {
        IStmt first = new PrintStmt(new ValueExp(new IntValue(1)));
        IStmt second = new PrintStmt(new ValueExp(new IntValue(2)));
        PrgState state = PrgState.of(new CompStmt(first, second));

        state.oneStep();   // only the CompStmt is unpacked

        assertEquals(List.of(first, second), state.getExeStack().toList());
        assertEquals(0, state.getOut().size());
    }

    @Test
    void oneStepRemovesTheStatementThatItExecutes() throws Exception {
        PrgState state = PrgState.of(new PrintStmt(new ValueExp(new IntValue(7))));

        state.oneStep();

        assertTrue(state.getExeStack().isEmpty());
        assertEquals(new IntValue(7), state.getOut().get(0));
    }

    @Test
    void oneStepOfAnOrdinaryStatementCreatesNoThread() throws Exception {
        PrgState state = PrgState.of(new NopStmt());

        Optional<PrgState> result = state.oneStep();

        assertTrue(result.isEmpty());
    }

    @Test
    void oneStepOfAForkReturnsTheNewThread() throws Exception {
        PrgState state = PrgState.of(new ForkStmt(new NopStmt()));

        Optional<PrgState> result = state.oneStep();

        assertTrue(result.isPresent());
        assertNotEquals(state.getId(), result.get().getId());
    }


    @Test
    void toStringStartsWithTheId() {
        PrgState state = PrgState.of(new NopStmt());

        assertTrue(state.toString().startsWith("Id: " + state.getId()));
    }

    @Test
    void theLogStringStartsWithTheId() {
        PrgState state = PrgState.of(new NopStmt());

        assertTrue(state.toLogString().startsWith("Id: " + state.getId() + "\n"));
    }

    @Test
    void theIdIsPrintedBeforeTheExeStackInTheLogString() {
        PrgState state = PrgState.of(new NopStmt());

        String log = state.toLogString();

        assertTrue(log.indexOf("Id:") < log.indexOf("ExeStack:"));
    }

    @Test
    void theLogStringSortsTheHeapAddressesNumerically() throws MyException {
        PrgState state = PrgState.of(new NopStmt());
        // 17 and 2 would come out in this order from a plain HashMap
        state.getHeap().setContent(Map.of(17, new IntValue(30), 2, new IntValue(20)));

        String log = state.toLogString();

        assertTrue(log.endsWith("Heap:\n2 --> 20\n17 --> 30\n"));
    }
}