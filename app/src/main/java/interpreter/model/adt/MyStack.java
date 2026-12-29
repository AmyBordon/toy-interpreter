package interpreter.model.adt;
import interpreter.exceptions.ADTException;

import java.util.*;


public class MyStack<T> implements IStack<T> {
    private Deque<T> stack = new ArrayDeque<>(); // java.util
    @Override public void push(T v) { stack.push(v); }
    @Override public T pop() throws ADTException {
        if (stack.isEmpty()) throw new ADTException("pop from an empty stack");
        return stack.pop();
    }
    @Override public boolean isEmpty() { return stack.isEmpty(); }
    @Override public String toString() { return stack.toString(); }

    public synchronized List<T> toList() {
        List<T> list = new ArrayList<>(stack);
        Collections.reverse(list);
        return list;
    }

}
