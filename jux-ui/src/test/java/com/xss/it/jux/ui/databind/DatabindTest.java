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

package com.xss.it.jux.ui.databind;

import org.junit.jupiter.api.Test;
import xss.it.jux.base.json.Json;
import xss.it.jux.base.json.JsonValue;
import xss.it.jux.core.exception.JuxRuntimeException;

import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Tests for {@link Databind} — the internal Jackson Databind facade.
 *
 * @author XDSSWAR
 * Created on 03/28/2026
 * Project: jux-toolkit
 */
class DatabindTest {

    // ── Test POJOs (local to this test) ─────────────────────────────

    public static class User {
        private String name;
        private int age;
        public User() {}
        public User(String name, int age) { this.name = name; this.age = age; }
        public String getName() { return name; }
        public void setName(String name) { this.name = name; }
        public int getAge() { return age; }
        public void setAge(int age) { this.age = age; }
    }

    public record Point(double x, double y) {}

    public static class Res<T> {
        private T data;
        private String status;
        public Res() {}
        public T getData() { return data; }
        public void setData(T data) { this.data = data; }
        public String getStatus() { return status; }
        public void setStatus(String status) { this.status = status; }
    }

    public enum Color { RED, GREEN, BLUE }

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

    // ── Serialization Tests ─────────────────────────────────────────

    @Test
    void toJson_null_returnsNullString() {
        assertEquals("null", Databind.toJson(null));
    }

    @Test
    void toJson_pojo_serializesFields() {
        User user = new User("Alice", 30);
        String json = Databind.toJson(user);
        assertTrue(json.contains("\"name\""));
        assertTrue(json.contains("\"Alice\""));
        assertTrue(json.contains("\"age\""));
        assertTrue(json.contains("30"));
    }

    @Test
    void toJson_record_serializesComponents() {
        Point p = new Point(1.5, 2.5);
        String json = Databind.toJson(p);
        assertTrue(json.contains("\"x\""));
        assertTrue(json.contains("1.5"));
        assertTrue(json.contains("\"y\""));
        assertTrue(json.contains("2.5"));
    }

    @Test
    void toJson_enum_serializesAsName() {
        assertEquals("\"GREEN\"", Databind.toJson(Color.GREEN));
    }

    @Test
    void toJson_list_serializesAsArray() {
        assertEquals("[\"a\",\"b\",\"c\"]", Databind.toJson(List.of("a", "b", "c")));
    }

    @Test
    void toJson_map_serializesAsObject() {
        String json = Databind.toJson(Map.of("key", "value"));
        assertTrue(json.contains("\"key\""));
        assertTrue(json.contains("\"value\""));
    }

    @Test
    void toJson_nestedPojo_serializesRecursively() {
        Order order = new Order();
        order.setId(1);
        order.setCustomer(new User("Bob", 25));
        order.setItems(List.of("item1", "item2"));
        String json = Databind.toJson(order);
        assertTrue(json.contains("\"customer\""));
        assertTrue(json.contains("\"Bob\""));
        assertTrue(json.contains("\"items\""));
    }

    @Test
    void toJsonValue_null_returnsJsonNull() {
        assertSame(Json.NULL, Databind.toJsonValue(null));
    }

    @Test
    void toJsonValue_pojo_returnsJsonObject() {
        JsonValue jv = Databind.toJsonValue(new User("Alice", 30));
        assertTrue(jv.isObject());
        assertEquals("Alice", jv.asObject().getString("name", null));
    }

    @Test
    void toJsonValue_record_returnsJsonObject() {
        assertTrue(Databind.toJsonValue(new Point(3.0, 4.0)).isObject());
    }

    // ── Deserialization Tests (by Class) ────────────────────────────

    @Test
    void fromJson_pojo_deserializesFields() {
        User user = Databind.fromJson("{\"name\":\"Alice\",\"age\":30}", User.class);
        assertEquals("Alice", user.getName());
        assertEquals(30, user.getAge());
    }

    @Test
    void fromJson_record_deserializesComponents() {
        Point p = Databind.fromJson("{\"x\":1.5,\"y\":2.5}", Point.class);
        assertEquals(1.5, p.x());
        assertEquals(2.5, p.y());
    }

    @Test
    void fromJson_enum_deserializesFromName() {
        assertEquals(Color.BLUE, Databind.fromJson("\"BLUE\"", Color.class));
    }

    @Test
    void fromJson_nestedPojo_deserializesRecursively() {
        Order order = Databind.fromJson(
                "{\"id\":1,\"customer\":{\"name\":\"Bob\",\"age\":25},\"items\":[\"a\",\"b\"]}", Order.class);
        assertEquals(1, order.getId());
        assertEquals("Bob", order.getCustomer().getName());
        assertEquals(List.of("a", "b"), order.getItems());
    }

    @Test
    void fromJson_unknownProperties_ignored() {
        User user = Databind.fromJson("{\"name\":\"Alice\",\"age\":30,\"unknown\":\"x\"}", User.class);
        assertEquals("Alice", user.getName());
    }

    @Test
    void fromJson_invalidJson_throwsJuxRuntimeException() {
        assertThrows(JuxRuntimeException.class, () -> Databind.fromJson("{invalid", User.class));
    }

    @Test
    void fromJson_nullJson_throwsNPE() {
        assertThrows(NullPointerException.class, () -> Databind.fromJson(null, User.class));
    }

    @Test
    void fromJson_nullType_throwsNPE() {
        assertThrows(NullPointerException.class, () -> Databind.fromJson("{}", (Class<?>) null));
    }

    // ── Deserialization (by Type — generics) ────────────────────────

    @Test
    void fromJson_genericType_deserializesCorrectly() {
        String json = "{\"data\":{\"name\":\"Eve\",\"age\":22},\"status\":\"ok\"}";
        var jacksonRef = new com.fasterxml.jackson.core.type.TypeReference<Res<User>>() {};
        Res<User> res = Databind.fromJson(json, jacksonRef.getType());
        assertEquals("ok", res.getStatus());
        assertInstanceOf(User.class, res.getData());
        assertEquals("Eve", res.getData().getName());
    }

    @Test
    void fromJson_listOfPojos_deserializesCorrectly() {
        var jacksonRef = new com.fasterxml.jackson.core.type.TypeReference<List<User>>() {};
        List<User> users = Databind.fromJson(
                "[{\"name\":\"A\",\"age\":1},{\"name\":\"B\",\"age\":2}]", jacksonRef.getType());
        assertEquals(2, users.size());
        assertEquals("A", users.get(0).getName());
    }

    // ── JsonValue bridge ────────────────────────────────────────────

    @Test
    void fromJsonValue_pojo_deserializesFromJuxJsonValue() {
        JsonValue jv = Json.object().add("name", "Test").add("age", 42);
        User user = Databind.fromJsonValue(jv, User.class);
        assertEquals("Test", user.getName());
        assertEquals(42, user.getAge());
    }

    @Test
    void fromJsonValue_nullValue_throwsNPE() {
        assertThrows(NullPointerException.class, () -> Databind.fromJsonValue(null, User.class));
    }

    // ── Round-trip ──────────────────────────────────────────────────

    @Test
    void roundTrip_pojo_preservesData() {
        User original = new User("Round", 99);
        User restored = Databind.fromJson(Databind.toJson(original), User.class);
        assertEquals(original.getName(), restored.getName());
        assertEquals(original.getAge(), restored.getAge());
    }

    @Test
    void roundTrip_record_preservesData() {
        Point original = new Point(7.7, 8.8);
        Point restored = Databind.fromJson(Databind.toJson(original), Point.class);
        assertEquals(original.x(), restored.x());
        assertEquals(original.y(), restored.y());
    }

    @Test
    void roundTrip_nestedPojo_preservesData() {
        Order original = new Order();
        original.setId(42);
        original.setCustomer(new User("Carol", 35));
        original.setItems(List.of("x", "y", "z"));
        Order restored = Databind.fromJson(Databind.toJson(original), Order.class);
        assertEquals(42, restored.getId());
        assertEquals("Carol", restored.getCustomer().getName());
        assertEquals(List.of("x", "y", "z"), restored.getItems());
    }

    @Test
    void roundTrip_enum_preservesValue() {
        assertEquals(Color.RED, Databind.fromJson(Databind.toJson(Color.RED), Color.class));
    }

    // ── Null-field handling ─────────────────────────────────────────

    @Test
    void toJson_nullField_omittedFromOutput() {
        User user = new User();
        user.setAge(10);
        String json = Databind.toJson(user);
        assertFalse(json.contains("\"name\""));
        assertTrue(json.contains("\"age\""));
    }
}
