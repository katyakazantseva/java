import java.util.Arrays;
import java.util.NoSuchElementException;

public class list {
    public static void main(String[] args) {
        MyAbstractList<String> arrayList = new MyArrayList<>();
        System.out.println("--- Тестирование MyArrayList ---");
        testList(arrayList);
        
        System.out.println("\n=====================================\n");
        
        MyAbstractList<String> linkedList = new MyLinkedList<>();
        System.out.println("--- Тестирование MyLinkedList ---");
        testList(linkedList);
        
        System.out.println("\n=====================================\n");
        
        System.out.println("--- Тестирование MyArrayList и его итератора ---");
        MyAbstractList<String> arrayListForIterator = new MyArrayList<>();
        testIteratorFunctionality(arrayListForIterator);
        
        System.out.println("\n==================================================\n");
        
        System.out.println("--- Тестирование MyLinkedList и его итератора ---");
        MyAbstractList<String> linkedListForIterator = new MyLinkedList<>();
        testIteratorFunctionality(linkedListForIterator);
    }
    
    public static void testList(MyAbstractList<String> list) {
        System.out.println("Тип класса: " + list.getClass().getSimpleName());
        System.out.println("Список пуст? " + list.isEmpty());
        
        list.add("Apple");
        list.add("Banana");
        list.add("Cherry");
        System.out.println("После добавления 3 элементов: " + list);
        System.out.println("Размер: " + list.size());
        
        list.add(1, "Orange");
        System.out.println("После вставки 'Orange' по индексу 1: " + list);
        
        System.out.println("Элемент по индексу 2: " + list.get(2));
        
        list.set(0, "Apricot");
        System.out.println("После замены элемента 0: " + list);
        
        list.remove(3);
        System.out.println("После удаления элемента по индексу 3: " + list);
        
        System.out.println("Содержит 'Banana'? " + list.contains("Banana"));
        System.out.println("Содержит 'Grape'? " + list.contains("Grape"));
        
        list.clear();
        System.out.println("После очистки: " + list);
        System.out.println("Список пуст? " + list.isEmpty());
    }
    
    public static void testIteratorFunctionality(MyAbstractList<String> list) {
        System.out.println("Тип тестируемого класса: " + list.getClass().getSimpleName());
        
        System.out.println("\n1. Проверка на списке с элементами:");
        list.add("Элемент A");
        list.add("Элемент B");
        list.add("Элемент C");
        System.out.println("   Список для проверки: " + list);
        
        System.out.println("   Начинаем обход с помощью нашего MyIterator...");
        MyIterator<String> iterator = list.iterator();
        
        while (iterator.hasNext()) {
            String element = iterator.next();
            System.out.println("     - Получен элемент: " + element);
        }
        System.out.println("   Обход завершен.");
        
        System.out.println("\n2. Проверка на пустом списке:");
        list.clear();
        System.out.println("   Список был очищен. Размер: " + list.size());
        
        MyIterator<String> emptyIterator = list.iterator();
        System.out.println("   Вызов emptyIterator.hasNext() перед циклом: " + emptyIterator.hasNext());
        
        System.out.println("   Пытаемся начать обход пустого списка...");
        while (emptyIterator.hasNext()) {
            System.out.println("     - (Это сообщение никогда не должно появиться в консоли)");
            emptyIterator.next();
        }
        System.out.println("   Обход пустого списка корректно завершен (цикл не выполнялся).");
    }
}

// Интерфейс MyIterator
interface MyIterator<E> {
    boolean hasNext();
    E next();
}

// Абстрактный класс MyAbstractList
abstract class MyAbstractList<E> {
    public abstract E get(int index);
    public abstract E set(int index, E element);
    public abstract void add(int index, E element);
    public abstract E remove(int index);
    public abstract int size();
    public abstract void clear();
    public abstract MyIterator<E> iterator();
    
    public void add(E element) {
        add(size(), element);
    }
    
    public boolean isEmpty() {
        return size() == 0;
    }
    
    public int indexOf(Object o) {
        MyIterator<E> it = iterator();
        int index = 0;
        while (it.hasNext()) {
            E element = it.next();
            if (o == null ? element == null : o.equals(element)) {
                return index;
            }
            index++;
        }
        return -1;
    }
    
    public boolean contains(Object o) {
        return indexOf(o) >= 0;
    }
    
    public boolean remove(Object o) {
        int index = indexOf(o);
        if (index >= 0) {
            remove(index);
            return true;
        }
        return false;
    }
    
    @Override
    public String toString() {
        if (isEmpty()) {
            return "[]";
        }
        
        MyIterator<E> it = iterator();
        StringBuilder sb = new StringBuilder();
        sb.append('[');
        while (true) {
            E e = it.next();
            sb.append(e == this ? "(this Collection)" : e);
            if (!it.hasNext()) {
                return sb.append(']').toString();
            }
            sb.append(',').append(' ');
        }
    }
}

// Класс MyArrayList
class MyArrayList<E> extends MyAbstractList<E> {
    private static final int DEFAULT_CAPACITY = 10;
    private Object[] elementData;
    private int size;
    
    public MyArrayList() {
        this.elementData = new Object[DEFAULT_CAPACITY];
    }
    
    public MyArrayList(int initialCapacity) {
        if (initialCapacity < 0) throw new IllegalArgumentException("Недопустимая емкость: " + initialCapacity);
        this.elementData = new Object[initialCapacity];
    }
    
    @Override
    public int size() {
        return this.size;
    }
    
    @Override
    @SuppressWarnings("unchecked")
    public E get(int index) {
        checkIndex(index);
        return (E) elementData[index];
    }
    
    @Override
    @SuppressWarnings("unchecked")
    public E set(int index, E element) {
        checkIndex(index);
        E oldValue = (E) elementData[index];
        elementData[index] = element;
        return oldValue;
    }
    
    @Override
    public void add(int index, E element) {
        checkIndexForAdd(index);
        ensureCapacity();
        System.arraycopy(elementData, index, elementData, index + 1, size - index);
        elementData[index] = element;
        size++;
    }
    
    @Override
    @SuppressWarnings("unchecked")
    public E remove(int index) {
        checkIndex(index);
        E removedValue = (E) elementData[index];
        int numToMove = size - index - 1;
        if (numToMove > 0) {
            System.arraycopy(elementData, index + 1, elementData, index, numToMove);
        }
        elementData[--size] = null;
        return removedValue;
    }
    
    @Override
    public void clear() {
        for (int i = 0; i < size; i++) {
            elementData[i] = null;
        }
        size = 0;
    }
    
    @Override
    public MyIterator<E> iterator() {
        return new ArrayListIterator();
    }
    
    private class ArrayListIterator implements MyIterator<E> {
        private int currentIndex = 0;
        
        @Override
        public boolean hasNext() {
            return currentIndex < size;
        }
        
        @Override
        @SuppressWarnings("unchecked")
        public E next() {
            if (!hasNext()) {
                throw new NoSuchElementException("Больше нет элементов для итерации");
            }
            return (E) elementData[currentIndex++];
        }
    }
    
    private void ensureCapacity() {
        if (size == elementData.length) {
            int oldCapacity = elementData.length;
            int newCapacity = oldCapacity + (oldCapacity >> 1);
            if (newCapacity < oldCapacity) newCapacity = Integer.MAX_VALUE;
            elementData = Arrays.copyOf(elementData, newCapacity);
        }
    }
    
    private void checkIndex(int index) {
        if (index < 0 || index >= size) {
            throw new IndexOutOfBoundsException("Индекс: " + index + ", Размер: " + size);
        }
    }
    
    private void checkIndexForAdd(int index) {
        if (index < 0 || index > size) {
            throw new IndexOutOfBoundsException("Индекс для вставки: " + index + ", Размер: " + size);
        }
    }
}

// Класс MyLinkedList
class MyLinkedList<E> extends MyAbstractList<E> {
    private int size = 0;
    private Node<E> head;
    private Node<E> tail;
    
    private static class Node<E> {
        E data;
        Node<E> next;
        Node<E> prev;
        
        Node(Node<E> prev, E data, Node<E> next) {
            this.data = data;
            this.next = next;
            this.prev = prev;
        }
    }
    
    @Override
    public int size() {
        return this.size;
    }
    
    @Override
    public E get(int index) {
        checkIndex(index);
        return getNode(index).data;
    }
    
    @Override
    public E set(int index, E element) {
        checkIndex(index);
        Node<E> node = getNode(index);
        E oldVal = node.data;
        node.data = element;
        return oldVal;
    }
    
    @Override
    public void add(int index, E element) {
        checkIndexForAdd(index);
        if (index == size) {
            final Node<E> l = tail;
            final Node<E> newNode = new Node<>(l, element, null);
            tail = newNode;
            if (l == null) head = newNode;
            else l.next = newNode;
        } else {
            Node<E> successor = getNode(index);
            Node<E> predecessor = successor.prev;
            final Node<E> newNode = new Node<>(predecessor, element, successor);
            successor.prev = newNode;
            if (predecessor == null) head = newNode;
            else predecessor.next = newNode;
        }
        size++;
    }
    
    @Override
    public E remove(int index) {
        checkIndex(index);
        Node<E> nodeToRemove = getNode(index);
        final E element = nodeToRemove.data;
        final Node<E> next = nodeToRemove.next;
        final Node<E> prev = nodeToRemove.prev;
        
        if (prev == null) {
            head = next;
        } else {
            prev.next = next;
            nodeToRemove.prev = null;
        }
        
        if (next == null) {
            tail = prev;
        } else {
            next.prev = prev;
            nodeToRemove.next = null;
        }
        
        nodeToRemove.data = null;
        size--;
        return element;
    }
    
    @Override
    public void clear() {
        Node<E> x = head;
        while (x != null) {
            Node<E> next = x.next;
            x.data = null;
            x.next = null;
            x.prev = null;
            x = next;
        }
        head = null;
        tail = null;
        size = 0;
    }
    
    @Override
    public MyIterator<E> iterator() {
        return new LinkedListIterator();
    }
    
    private class LinkedListIterator implements MyIterator<E> {
        private Node<E> currentNode = head;
        
        @Override
        public boolean hasNext() {
            return currentNode != null;
        }
        
        @Override
        public E next() {
            if (!hasNext()) {
                throw new NoSuchElementException("Больше нет элементов для итерации");
            }
            E data = currentNode.data;
            currentNode = currentNode.next;
            return data;
        }
    }
    
    private Node<E> getNode(int index) {
        Node<E> x;
        if (index < (size >> 1)) {
            x = head;
            for (int i = 0; i < index; i++)
                x = x.next;
        } else {
            x = tail;
            for (int i = size - 1; i > index; i--)
                x = x.prev;
        }
        return x;
    }
    
    private void checkIndex(int index) {
        if (index < 0 || index >= size) {
            throw new IndexOutOfBoundsException("Индекс: " + index + ", Размер: " + size);
        }
    }
    
    private void checkIndexForAdd(int index) {
        if (index < 0 || index > size) {
            throw new IndexOutOfBoundsException("Индекс для вставки: " + index + ", Размер: " + size);
        }
    }
}