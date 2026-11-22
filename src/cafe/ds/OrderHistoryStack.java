package cafe.ds;

import cafe.model.Order;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.List;

// This class is a stack for the order history.
// Stack means last in, first out (the newest order is on top).
public class OrderHistoryStack {
    // this is where we keep the orders
    private final Deque<Order> stack = new ArrayDeque<>();

    // put a new order on top of the stack
    public void push(Order order) {
        stack.push(order);
    }

    // take out the top order and return it
    // if the stack is empty it returns null
    public Order pop() {
        return stack.isEmpty() ? null : stack.pop();
    }

    // look at the top order but do not remove it
    public Order peek() {
        return stack.peek();
    }

    // check if there are no orders in the stack
    public boolean isEmpty() {
        return stack.isEmpty();
    }

    // get how many orders are in the stack
    public int size() {
        return stack.size();
    }

    // remove all the orders
    public void clear() {
        stack.clear();
    }

    // make a copy of the orders as a list (newest first)
    // we make a new list so the real stack does not change
    public List<Order> toList() {
        return new ArrayList<>(stack);
    }
}