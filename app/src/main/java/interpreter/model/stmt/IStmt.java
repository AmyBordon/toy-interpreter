package interpreter.model.stmt;
import interpreter.exceptions.MyException;
import interpreter.model.PrgState;

import java.util.Optional;

public interface IStmt {
    Optional<Object> execute(PrgState state) throws MyException;
}

