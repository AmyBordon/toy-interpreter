package interpreter.model.adt;
import interpreter.exceptions.ADTException;

import java.util.ArrayList;
import java.util.List;

public class MyList<T> implements IList<T> {
    private List<T> list = new ArrayList<>();

    @Override
    public synchronized void add(T v) {
        list.add(v);
    }

    @Override
    public synchronized T get(int pos) throws ADTException {
        if (pos < 0 || pos >= list.size())
            throw new ADTException("invalid list position " + pos);
        return list.get(pos);
    }

    @Override
    public synchronized int size() {
        return list.size();
    }

    @Override
    public synchronized String toString() {
        return list.toString();
    }

    @Override
    public synchronized List<T> toList() {
        return new ArrayList<>(list);
    }
}

