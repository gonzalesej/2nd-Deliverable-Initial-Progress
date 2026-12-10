package cafe.ds;

import cafe.model.Order;

import java.util.ArrayList;
import java.util.List;

// Queue (FIFO) for waiting orders, built on linked nodes.
public class OrderQueue {
    private static class Node {
        Order order;
        Node next;

        Node(Order order) {
            this.order = order;
        }
    }

    private Node front; // dequeue from here
    private Node rear;  // enqueue here
    private int size = 0;

    public void enqueue(Order order) {
        Node node = new Node(order);
        if (rear == null) {
            front = node;
        } else {
            rear.next = node;
        }
        rear = node;
        size++;
    }

    public Order dequeue() {
        if (front == null) {
            return null;
        }
        Order order = front.order;
        front = front.next;
        if (front == null) {
            rear = null;
        }
        size--;
        return order;
    }

    public Order peek() {
        return front == null ? null : front.order;
    }

    // used when a waiting order is cancelled
    public boolean remove(Order order) {
        Node prev = null;
        Node current = front;
        while (current != null) {
            if (current.order.equals(order)) {
                if (prev == null) {
                    front = current.next;
                } else {
                    prev.next = current.next;
                }
                if (current == rear) {
                    rear = prev;
                }
                size--;
                return true;
            }
            prev = current;
            current = current.next;
        }
        return false;
    }

    public boolean isEmpty() {
        return size == 0;
    }

    public int size() {
        return size;
    }

    public void clear() {
        front = null;
        rear = null;
        size = 0;
    }

    // first order first, same order as before
    public List<Order> toList() {
        List<Order> list = new ArrayList<>();
        Node current = front;
        while (current != null) {
            list.add(current.order);
            current = current.next;
        }
        return list;
    }
}