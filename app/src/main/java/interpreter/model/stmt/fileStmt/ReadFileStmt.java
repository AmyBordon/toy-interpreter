package interpreter.model.stmt.fileStmt;

import interpreter.exceptions.MyException;
import interpreter.exceptions.StatementException;
import interpreter.exceptions.TypeCheckException;
import interpreter.model.PrgState;
import interpreter.model.adt.IDictionary;
import interpreter.model.exp.IExp;
import interpreter.model.stmt.IStmt;
import interpreter.model.type.BoolType;
import interpreter.model.type.IType;
import interpreter.model.type.IntType;
import interpreter.model.type.StringType;
import interpreter.model.value.IntValue;
import interpreter.model.value.StringValue;

import java.io.BufferedReader;
import java.io.IOException;
import java.util.Optional;

public record ReadFileStmt(IExp exp, String varName) implements IStmt {
    @Override
    public Optional<PrgState> execute(PrgState state) throws MyException {
        if (!(exp.eval(state.getSymTable(), state.getHeap()) instanceof StringValue fileName))
            throw new StatementException("ReadFile: " + exp + " is not a string");
        var fileTable = state.getFileTable();
        if (!fileTable.isDefined(fileName))
            throw new StatementException("ReadFile: " + fileName + " is not open");

        if (!(state.getSymTable().isDefined(varName)))
            throw new StatementException("ReadFile: " + varName + " is not declared");
        if (!(state.getSymTable().lookup(varName).getType().equals(new IntType())))
            throw new StatementException("ReadFile: " + varName + " is not an int");
        try {
            BufferedReader reader = fileTable.lookup(fileName);
            String line = reader.readLine();
            int n = 0;
            if (line!=null)
                n = Integer.parseInt(line.strip());
            state.getSymTable().update(varName, new IntValue(n));
        } catch (NumberFormatException | IOException e) {
            throw new StatementException("ReadFile: cannot read from " + fileName
                    + ": " + e.getMessage());
        }
        return Optional.empty();
    }

    public IDictionary<String, IType> typecheck(IDictionary<String, IType> typeEnv)
            throws MyException {
        if (!exp.typecheck(typeEnv).equals(new StringType()))
            throw new TypeCheckException("readFile: " + exp + " is not a string");
        if (!typeEnv.isDefined(varName))
            throw new TypeCheckException("variable " + varName + " is not declared");

        if (!typeEnv.lookup(varName).equals(new IntType()))
            throw new TypeCheckException(varName + " is not an integer");
        return typeEnv;
    }


    @Override
    public String toString() {
        return "readFile(" + exp + ", " + varName + ")";
    }
}
