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

package xss.it.demo.pages;

import java.util.List;

/**
 * POJOs and records used by the Databind demo page and its IPC commands.
 *
 * <p>These are plain Java types — no Jackson annotations needed. The framework
 * serializes/deserializes them automatically using getter/setter convention
 * for POJOs and component names for records.</p>
 *
 * @author XDSSWAR
 * Created on 03/28/2026
 * Project: jux-toolkit
 */
public final class DatabindModels {

    private DatabindModels() {}

    /** Simple POJO with getters and setters. */
    public static class User {
        private String name;
        private int age;
        private String greeting;

        public User() {}

        public User(String name, int age) {
            this.name = name;
            this.age = age;
        }

        public String getName() { return name; }
        public void setName(String name) { this.name = name; }
        public int getAge() { return age; }
        public void setAge(int age) { this.age = age; }
        public String getGreeting() { return greeting; }
        public void setGreeting(String greeting) { this.greeting = greeting; }

        @Override
        public String toString() {
            return "User{name='" + name + "', age=" + age + '}';
        }
    }

    /** Java record — first-class Jackson support. */
    public record Point(double x, double y) {}

    /** Response wrapper for Point with computed distance. */
    public static class PointResult {
        private double x;
        private double y;
        private double distance;

        public PointResult() {}

        public PointResult(double x, double y, double distance) {
            this.x = x;
            this.y = y;
            this.distance = distance;
        }

        public double getX() { return x; }
        public void setX(double x) { this.x = x; }
        public double getY() { return y; }
        public void setY(double y) { this.y = y; }
        public double getDistance() { return distance; }
        public void setDistance(double distance) { this.distance = distance; }
    }

    /** Nested POJO — Order with a User customer and a list of items. */
    public static class Order {
        private int id;
        private User customer;
        private List<String> items;
        private String status;

        public Order() {}

        public int getId() { return id; }
        public void setId(int id) { this.id = id; }
        public User getCustomer() { return customer; }
        public void setCustomer(User customer) { this.customer = customer; }
        public List<String> getItems() { return items; }
        public void setItems(List<String> items) { this.items = items; }
        public String getStatus() { return status; }
        public void setStatus(String status) { this.status = status; }
    }
}
