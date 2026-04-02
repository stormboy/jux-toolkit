/*
 * Copyright (c) 2026 XTREME SOFTWARE SOLUTIONS
 *
 * This file is part of Jux Toolkit.
 *
 * Jux Toolkit is dual-licensed:
 *   - AGPL-3.0 for open-source use (see LICENSE)
 *   - Commercial license for proprietary use (see LICENSE-COMMERCIAL.md)
 *
 * Unless you have a commercial license, you must comply with the AGPL-3.0.
 */

package xss.it.jux.ui.ipc;

import java.util.List;

/**
 * Shared test POJOs used across IPC and databind tests.
 *
 * @author XDSSWAR
 * Created on 03/28/2026
 * Project: jux-toolkit
 */
final class TestPojos {

    private TestPojos() {}

    /** Simple POJO with getters and setters. */
    public static class User {
        private String name;
        private int age;

        public User() {}

        public User(String name, int age) {
            this.name = name;
            this.age = age;
        }

        public String getName() { return name; }
        public void setName(String name) { this.name = name; }
        public int getAge() { return age; }
        public void setAge(int age) { this.age = age; }
    }

    /** Java record. */
    public record Point(double x, double y) {}

    /** Generic wrapper. */
    public static class Res<T> {
        private T data;
        private String status;

        public Res() {}

        public T getData() { return data; }
        public void setData(T data) { this.data = data; }
        public String getStatus() { return status; }
        public void setStatus(String status) { this.status = status; }
    }

    /** Enum for testing. */
    public enum Color { RED, GREEN, BLUE }

    /** Nested POJO. */
    public static class Order {
        private int id;
        private User customer;
        private List<String> items;

        public Order() {}

        public int getId() { return id; }
        public void setId(int id) { this.id = id; }
        public User getCustomer() { return customer; }
        public void setCustomer(User customer) { this.customer = customer; }
        public List<String> getItems() { return items; }
        public void setItems(List<String> items) { this.items = items; }
    }
}
