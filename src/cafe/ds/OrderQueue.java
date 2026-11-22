package cafe.ds;

import cafe.model.Order;

import java.util.ArrayList;
import java.util.LinkedList;
import java.util.List;
import java.util.Queue;

// This class is a queue for the waiting orders.
// Queue means first in, first out (the oldest order goes first).
public class OrderQueue {
    // this is where we keep the waiting orders
    private final Queue<Order> queue = new LinkedList<>();

    // add a new order at the back of the queue
    public void enqueue(Order order) {
        queue.add(order);
    }

    // take out the first order and return it
    // if the queue is empty it returns null
    public Order dequeue() {
        return queue.poll();
    }

    // look at the first order but do not remove it
    public Order peek() {
        return queue.peek();
    }

    // remove one specific order from the queue
    // we use this when a waiting order is cancelled
    public boolean remove(Order order) {
        return queue.remove(order);
    }

    // check if there are no orders in the queue
    public boolean isEmpty() {
        return queue.isEmpty();
    }

    // get how many orders are in the queue
    public int size() {
        return queue.size();
    }

    // remove all the orders
    public void clear() {
        queue.clear();
    }

    // make a copy of the orders as a list (first order first)
    // we make a new list so the real queue does not change
    public List<Order> toList() {
        return new ArrayList<>(queue);
    }
}