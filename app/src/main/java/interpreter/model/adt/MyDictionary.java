package interpreter.model.adt;
import interpreter.exceptions.ADTException;

import java.util.Dictionary;
import java.util.HashMap;
import java.util.Map;

public class MyDictionary<K,V> implements IDictionary<K,V> {
    private final Map<K, V> map = new HashMap<>();

    @Override public synchronized boolean isDefined(K key){
        return map.containsKey(key);
    }
    @Override public synchronized V lookup (K key) throws ADTException {
        if(isDefined(key))
            return map.get(key);
        throw new ADTException("key " + key + " is not defined");

    }
    @Override public synchronized void put(K key, V value){
        map.put(key, value);
    }@Override
    public void update(K key, V value) throws ADTException {
        if (!isDefined(key))
            throw new ADTException("key " + key + " is not defined, cannot update");
        map.put(key, value);
    }
    @Override
    public synchronized String toString() {
        return map.toString();
    }

    @Override
    public synchronized void remove(K key) throws ADTException {
        if (!isDefined(key))
            throw new ADTException("key " + key + " is not defined, cannot delete");
        map.remove(key);
    }

    @Override
    public synchronized Map<K, V> toMap() {
        return Map.copyOf(map);
    }

    @Override
    public  synchronized IDictionary<K, V> copy(){
       MyDictionary<K, V> new_dict = new MyDictionary<K, V>();
        map.forEach((key, value) -> new_dict.put(key, value));
       return new_dict;
    }
}
