package cafe.ds;

import cafe.model.Order;

import java.util.ArrayList;
import java.util.List;

// Stack (LIFO) for completed orders, built on a plain array.
public class OrderHistoryStack {
    private Order[] items = new Order[10];
    private int top = 0; // next free slot; the newest order is at top - 1

    public void push(Order order) {
        if (top == items.length) {
            grow();
        }
        items[top] = order;
        top++;
    }

    public Order pop() {
        if (isEmpty()) {
            return null;
        }
        top--;
        Order order = items[top];
        items[top] = null; // clear the slot so the old order can be garbage-collected
        return order;
    }

    public Order peek() {
        return isEmpty() ? null : items[top - 1];
    }

    public boolean isEmpty() {
        return top == 0;
    }

    public int size() {
        return top;
    }

    public void clear() {
        for (int i = 0; i < top; i++) {
            items[i] = null;
        }
        top = 0;
    }

    // newest first, same order as before
    public List<Order> toList() {
        List<Order> list = new ArrayList<>();
        for (int i = top - 1; i >= 0; i--) {
            list.add(items[i]);
        }
        return list;
    }

    private void grow() {
        Order[] bigger = new Order[items.length * 2];
        for (int i = 0; i < items.length; i++) {
            bigger[i] = items[i];
        }
        items = bigger;
    }
}