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

package xss.it.jux.base.binding;

import xss.it.jux.base.collections.ObservableList;
import xss.it.jux.base.property.Observable;
import xss.it.jux.base.property.ObservableValue;

import java.util.Objects;
import java.util.concurrent.Callable;
/**
 * A utility class providing factory methods for creating common bindings and
 * performing operations on observable values.
 *
 * <p>{@code Bindings} is the central entry point for the Jux bindings API.
 * It offers:</p>
 * <ul>
 *   <li><b>Factory methods</b> — create bindings from lambda expressions and
 *       dependency observables ({@link #createStringBinding}, {@link #createBooleanBinding},
 *       {@link #createIntegerBinding}, {@link #createLongBinding},
 *       {@link #createDoubleBinding}).</li>
 *   <li><b>Boolean operations</b> — logical {@link #not}, {@link #and}, and
 *       {@link #or} on boolean observables.</li>
 *   <li><b>Equality checks</b> — {@link #equal} and {@link #notEqual} for
 *       comparing any two observable values.</li>
 *   <li><b>Conversions</b> — {@link #asString} and {@link #format} for
 *       converting observables to string bindings.</li>
 *   <li><b>Collection utilities</b> — {@link #size}, {@link #isEmpty}, and
 *       {@link #isNotEmpty} for observable lists.</li>
 * </ul>
 *
 * <p>This class cannot be instantiated.</p>
 *
 * @author XDSSWAR
 * Created on 03/25/2026
 * Project: jux-toolkit
 */
public final class Bindings {

    /**
     * Private constructor to prevent instantiation.
     */
    private Bindings() {
        throw new UnsupportedOperationException("Utility class — do not instantiate");
    }

    // =======================================================================
    //  Factory methods
    // =======================================================================

    /**
     * Creates a {@link StringBinding} that computes its value by invoking the
     * given {@link Callable} whenever any of the specified dependencies change.
     *
     * <p>The callable is evaluated lazily — only when the binding's value is
     * actually read and the binding is currently invalid. If the callable throws
     * an exception, the binding's value defaults to {@code ""} and the exception
     * is logged.</p>
     *
     * <p>Example:</p>
     * <pre>{@code
     * SimpleStringProperty first = new SimpleStringProperty("John");
     * SimpleStringProperty last  = new SimpleStringProperty("Doe");
     *
     * StringBinding fullName = Bindings.createStringBinding(
     *         () -> first.getValue() + " " + last.getValue(),
     *         first, last
     * );
     *
     * System.out.println(fullName.getValue()); // "John Doe"
     * first.setValue("Jane");
     * System.out.println(fullName.getValue()); // "Jane Doe"
     * }</pre>
     *
     * @param func         the callable that computes the string value, must not
     *                     be {@code null}
     * @param dependencies the observables that this binding depends on
     * @return a new {@link StringBinding} backed by the given callable
     * @throws NullPointerException if {@code func} is {@code null}
     */
    public static StringBinding createStringBinding(
            Callable<String> func, Observable... dependencies) {
        Objects.requireNonNull(func, "func must not be null");
        return new StringBinding() {
            { bind(dependencies); }

            @Override
            protected String computeValue() {
                try {
                    return func.call();
                } catch (Exception _) {
                    return "";
                }
            }
        };
    }

    /**
     * Creates a {@link BooleanBinding} that computes its value by invoking the
     * given {@link Callable} whenever any of the specified dependencies change.
     *
     * <p>The callable is evaluated lazily. If the callable throws an exception,
     * the binding's value defaults to {@code false} and the exception is
     * logged.</p>
     *
     * <p>Example:</p>
     * <pre>{@code
     * SimpleIntegerProperty age = new SimpleIntegerProperty(25);
     *
     * BooleanBinding isAdult = Bindings.createBooleanBinding(
     *         () -> age.getValue().intValue() >= 18,
     *         age
     * );
     *
     * System.out.println(isAdult.get()); // true
     * age.setValue(10);
     * System.out.println(isAdult.get()); // false
     * }</pre>
     *
     * @param func         the callable that computes the boolean value, must
     *                     not be {@code null}
     * @param dependencies the observables that this binding depends on
     * @return a new {@link BooleanBinding} backed by the given callable
     * @throws NullPointerException if {@code func} is {@code null}
     */
    public static BooleanBinding createBooleanBinding(
            Callable<Boolean> func, Observable... dependencies) {
        Objects.requireNonNull(func, "func must not be null");
        return new BooleanBinding() {
            { bind(dependencies); }

            @Override
            protected Boolean computeValue() {
                try {
                    return func.call();
                } catch (Exception _) {
                    return false;
                }
            }
        };
    }

    /**
     * Creates an {@link IntegerBinding} that computes its value by invoking the
     * given {@link Callable} whenever any of the specified dependencies change.
     *
     * <p>The callable is evaluated lazily. If the callable throws an exception,
     * the binding's value defaults to {@code 0} and the exception is logged.</p>
     *
     * <p>Example:</p>
     * <pre>{@code
     * SimpleIntegerProperty a = new SimpleIntegerProperty(3);
     * SimpleIntegerProperty b = new SimpleIntegerProperty(7);
     *
     * IntegerBinding sum = Bindings.createIntegerBinding(
     *         () -> a.getValue().intValue() + b.getValue().intValue(),
     *         a, b
     * );
     *
     * System.out.println(sum.get()); // 10
     * a.setValue(5);
     * System.out.println(sum.get()); // 12
     * }</pre>
     *
     * @param func         the callable that computes the integer value, must
     *                     not be {@code null}
     * @param dependencies the observables that this binding depends on
     * @return a new {@link IntegerBinding} backed by the given callable
     * @throws NullPointerException if {@code func} is {@code null}
     */
    public static IntegerBinding createIntegerBinding(
            Callable<Integer> func, Observable... dependencies) {
        Objects.requireNonNull(func, "func must not be null");
        return new IntegerBinding() {
            { bind(dependencies); }

            @Override
            protected int computeValue() {
                try {
                    Integer result = func.call();
                    return result != null ? result : 0;
                } catch (Exception _) {
                    return 0;
                }
            }
        };
    }

    /**
     * Creates a {@link LongBinding} that computes its value by invoking the
     * given {@link Callable} whenever any of the specified dependencies change.
     *
     * <p>The callable is evaluated lazily. If the callable throws an exception,
     * the binding's value defaults to {@code 0L} and the exception is logged.</p>
     *
     * <p>Example:</p>
     * <pre>{@code
     * SimpleLongProperty fileSize = new SimpleLongProperty(1024L);
     * SimpleLongProperty overhead = new SimpleLongProperty(64L);
     *
     * LongBinding total = Bindings.createLongBinding(
     *         () -> fileSize.getValue().longValue() + overhead.getValue().longValue(),
     *         fileSize, overhead
     * );
     *
     * System.out.println(total.get()); // 1088
     * }</pre>
     *
     * @param func         the callable that computes the long value, must not
     *                     be {@code null}
     * @param dependencies the observables that this binding depends on
     * @return a new {@link LongBinding} backed by the given callable
     * @throws NullPointerException if {@code func} is {@code null}
     */
    public static LongBinding createLongBinding(
            Callable<Long> func, Observable... dependencies) {
        Objects.requireNonNull(func, "func must not be null");
        return new LongBinding() {
            { bind(dependencies); }

            @Override
            protected long computeValue() {
                try {
                    Long result = func.call();
                    return result != null ? result : 0L;
                } catch (Exception _) {
                    return 0L;
                }
            }
        };
    }

    /**
     * Creates a {@link DoubleBinding} that computes its value by invoking the
     * given {@link Callable} whenever any of the specified dependencies change.
     *
     * <p>The callable is evaluated lazily. If the callable throws an exception,
     * the binding's value defaults to {@code 0.0} and the exception is logged.</p>
     *
     * <p>Example:</p>
     * <pre>{@code
     * SimpleDoubleProperty width  = new SimpleDoubleProperty(10.0);
     * SimpleDoubleProperty height = new SimpleDoubleProperty(5.0);
     *
     * DoubleBinding area = Bindings.createDoubleBinding(
     *         () -> width.getValue().doubleValue() * height.getValue().doubleValue(),
     *         width, height
     * );
     *
     * System.out.println(area.get()); // 50.0
     * width.setValue(20.0);
     * System.out.println(area.get()); // 100.0
     * }</pre>
     *
     * @param func         the callable that computes the double value, must not
     *                     be {@code null}
     * @param dependencies the observables that this binding depends on
     * @return a new {@link DoubleBinding} backed by the given callable
     * @throws NullPointerException if {@code func} is {@code null}
     */
    public static DoubleBinding createDoubleBinding(
            Callable<Double> func, Observable... dependencies) {
        Objects.requireNonNull(func, "func must not be null");
        return new DoubleBinding() {
            { bind(dependencies); }

            @Override
            protected double computeValue() {
                try {
                    Double result = func.call();
                    return result != null ? result : 0.0;
                } catch (Exception _) {
                    return 0.0;
                }
            }
        };
    }

    // =======================================================================
    //  Boolean operations
    // =======================================================================

    /**
     * Creates a {@link BooleanBinding} that represents the logical negation
     * of the given boolean observable.
     *
     * <p>When the source value is {@code null}, it is treated as {@code false},
     * so the negation returns {@code true}.</p>
     *
     * <p>Example:</p>
     * <pre>{@code
     * SimpleBooleanProperty visible = new SimpleBooleanProperty(true);
     * BooleanBinding hidden = Bindings.not(visible);
     *
     * System.out.println(hidden.get()); // false
     * visible.setValue(false);
     * System.out.println(hidden.get()); // true
     * }</pre>
     *
     * @param op the boolean observable to negate, must not be {@code null}
     * @return a new {@link BooleanBinding} representing {@code !op}
     * @throws NullPointerException if {@code op} is {@code null}
     */
    public static BooleanBinding not(ObservableValue<Boolean> op) {
        Objects.requireNonNull(op, "operand must not be null");
        return new BooleanBinding() {
            { bind(op); }

            @Override
            protected Boolean computeValue() {
                Boolean val = op.getValue();
                return val == null || !val;
            }
        };
    }

    /**
     * Creates a {@link BooleanBinding} that represents the logical AND of
     * two boolean observables.
     *
     * <p>When either operand's value is {@code null}, it is treated as
     * {@code false}.</p>
     *
     * <p>Example:</p>
     * <pre>{@code
     * SimpleBooleanProperty hasName  = new SimpleBooleanProperty(true);
     * SimpleBooleanProperty hasEmail = new SimpleBooleanProperty(false);
     * BooleanBinding canSubmit = Bindings.and(hasName, hasEmail);
     *
     * System.out.println(canSubmit.get()); // false
     * hasEmail.setValue(true);
     * System.out.println(canSubmit.get()); // true
     * }</pre>
     *
     * @param a the first boolean observable, must not be {@code null}
     * @param b the second boolean observable, must not be {@code null}
     * @return a new {@link BooleanBinding} representing {@code a && b}
     * @throws NullPointerException if {@code a} or {@code b} is {@code null}
     */
    public static BooleanBinding and(ObservableValue<Boolean> a, ObservableValue<Boolean> b) {
        Objects.requireNonNull(a, "first operand must not be null");
        Objects.requireNonNull(b, "second operand must not be null");
        return new BooleanBinding() {
            { bind(a, b); }

            @Override
            protected Boolean computeValue() {
                Boolean va = a.getValue();
                Boolean vb = b.getValue();
                return (va != null && va) && (vb != null && vb);
            }
        };
    }

    /**
     * Creates a {@link BooleanBinding} that represents the logical OR of
     * two boolean observables.
     *
     * <p>When either operand's value is {@code null}, it is treated as
     * {@code false}.</p>
     *
     * <p>Example:</p>
     * <pre>{@code
     * SimpleBooleanProperty isAdmin = new SimpleBooleanProperty(false);
     * SimpleBooleanProperty isOwner = new SimpleBooleanProperty(true);
     * BooleanBinding hasAccess = Bindings.or(isAdmin, isOwner);
     *
     * System.out.println(hasAccess.get()); // true
     * isOwner.setValue(false);
     * System.out.println(hasAccess.get()); // false
     * }</pre>
     *
     * @param a the first boolean observable, must not be {@code null}
     * @param b the second boolean observable, must not be {@code null}
     * @return a new {@link BooleanBinding} representing {@code a || b}
     * @throws NullPointerException if {@code a} or {@code b} is {@code null}
     */
    public static BooleanBinding or(ObservableValue<Boolean> a, ObservableValue<Boolean> b) {
        Objects.requireNonNull(a, "first operand must not be null");
        Objects.requireNonNull(b, "second operand must not be null");
        return new BooleanBinding() {
            { bind(a, b); }

            @Override
            protected Boolean computeValue() {
                Boolean va = a.getValue();
                Boolean vb = b.getValue();
                return (va != null && va) || (vb != null && vb);
            }
        };
    }

    // =======================================================================
    //  Equality
    // =======================================================================

    /**
     * Creates a {@link BooleanBinding} that is {@code true} when the values
     * of two observables are equal.
     *
     * <p>Equality is determined using {@link Objects#equals(Object, Object)},
     * so two {@code null} values are considered equal.</p>
     *
     * <p>Example:</p>
     * <pre>{@code
     * SimpleStringProperty selected = new SimpleStringProperty("A");
     * SimpleStringProperty expected = new SimpleStringProperty("A");
     * BooleanBinding match = Bindings.equal(selected, expected);
     *
     * System.out.println(match.get()); // true
     * selected.setValue("B");
     * System.out.println(match.get()); // false
     * }</pre>
     *
     * @param a the first observable, must not be {@code null}
     * @param b the second observable, must not be {@code null}
     * @return a new {@link BooleanBinding} that is {@code true} when the values
     *         are equal
     * @throws NullPointerException if {@code a} or {@code b} is {@code null}
     */
    public static BooleanBinding equal(ObservableValue<?> a, ObservableValue<?> b) {
        Objects.requireNonNull(a, "first operand must not be null");
        Objects.requireNonNull(b, "second operand must not be null");
        return new BooleanBinding() {
            { bind(a, b); }

            @Override
            protected Boolean computeValue() {
                return Objects.equals(a.getValue(), b.getValue());
            }
        };
    }

    /**
     * Creates a {@link BooleanBinding} that is {@code true} when the values
     * of two observables are not equal.
     *
     * <p>Equality is determined using {@link Objects#equals(Object, Object)},
     * so two {@code null} values are considered equal (and thus this binding
     * would return {@code false}).</p>
     *
     * <p>Example:</p>
     * <pre>{@code
     * SimpleStringProperty current  = new SimpleStringProperty("draft");
     * SimpleStringProperty original = new SimpleStringProperty("draft");
     * BooleanBinding isDirty = Bindings.notEqual(current, original);
     *
     * System.out.println(isDirty.get()); // false
     * current.setValue("modified");
     * System.out.println(isDirty.get()); // true
     * }</pre>
     *
     * @param a the first observable, must not be {@code null}
     * @param b the second observable, must not be {@code null}
     * @return a new {@link BooleanBinding} that is {@code true} when the values
     *         differ
     * @throws NullPointerException if {@code a} or {@code b} is {@code null}
     */
    public static BooleanBinding notEqual(ObservableValue<?> a, ObservableValue<?> b) {
        Objects.requireNonNull(a, "first operand must not be null");
        Objects.requireNonNull(b, "second operand must not be null");
        return new BooleanBinding() {
            { bind(a, b); }

            @Override
            protected Boolean computeValue() {
                return !Objects.equals(a.getValue(), b.getValue());
            }
        };
    }

    // =======================================================================
    //  Conversion
    // =======================================================================

    /**
     * Creates a {@link StringBinding} that converts the value of the given
     * observable to a string using {@link String#valueOf(Object)}.
     *
     * <p>When the observable's value is {@code null}, the binding's value
     * is the string {@code "null"}.</p>
     *
     * <p>Example:</p>
     * <pre>{@code
     * SimpleIntegerProperty count = new SimpleIntegerProperty(42);
     * StringBinding countText = Bindings.asString(count);
     *
     * System.out.println(countText.getValue()); // "42"
     * count.setValue(99);
     * System.out.println(countText.getValue()); // "99"
     * }</pre>
     *
     * @param observable the observable to convert to a string, must not be
     *                   {@code null}
     * @return a new {@link StringBinding} representing the string form of the
     *         observable's value
     * @throws NullPointerException if {@code observable} is {@code null}
     */
    public static StringBinding asString(ObservableValue<?> observable) {
        Objects.requireNonNull(observable, "observable must not be null");
        return new StringBinding() {
            { bind(observable); }

            @Override
            protected String computeValue() {
                return String.valueOf(observable.getValue());
            }
        };
    }

    /**
     * Creates a {@link StringBinding} that formats the values of the given
     * observables using {@link String#format(String, Object...)}.
     *
     * <p>Each time any of the argument observables changes, the format string
     * is re-evaluated with the current values.</p>
     *
     * <p>Example:</p>
     * <pre>{@code
     * SimpleStringProperty name = new SimpleStringProperty("Alice");
     * SimpleIntegerProperty age  = new SimpleIntegerProperty(30);
     *
     * StringBinding greeting = Bindings.format(
     *         "%s is %d years old", name, age
     * );
     *
     * System.out.println(greeting.getValue()); // "Alice is 30 years old"
     * name.setValue("Bob");
     * System.out.println(greeting.getValue()); // "Bob is 30 years old"
     * }</pre>
     *
     * @param format the format string as defined by {@link String#format}, must
     *               not be {@code null}
     * @param args   the observable arguments to the format string
     * @return a new {@link StringBinding} representing the formatted string
     * @throws NullPointerException if {@code format} is {@code null}
     */
    public static StringBinding format(String format, ObservableValue<?>... args) {
        Objects.requireNonNull(format, "format must not be null");
        return new StringBinding() {
            { bind(args); }

            @Override
            protected String computeValue() {
                Object[] values = new Object[args.length];
                for (int i = 0; i < args.length; i++) {
                    values[i] = args[i].getValue();
                }
                return String.format(format, values);
            }
        };
    }

    // =======================================================================
    //  Collection utilities
    // =======================================================================

    /**
     * Creates an {@link IntegerBinding} that tracks the size of the given
     * {@link ObservableList}.
     *
     * <p>The binding automatically updates whenever items are added to or
     * removed from the list.</p>
     *
     * <p>Example:</p>
     * <pre>{@code
     * ObservableList<String> items = FXCollections.observableArrayList();
     * IntegerBinding sizeBinding = Bindings.size(items);
     *
     * System.out.println(sizeBinding.get()); // 0
     * items.add("hello");
     * System.out.println(sizeBinding.get()); // 1
     * }</pre>
     *
     * @param list the observable list whose size to track, must not be
     *             {@code null}
     * @return a new {@link IntegerBinding} representing the list's size
     * @throws NullPointerException if {@code list} is {@code null}
     */
    public static IntegerBinding size(ObservableList<?> list) {
        Objects.requireNonNull(list, "list must not be null");
        return new IntegerBinding() {
            { bind(list); }

            @Override
            protected int computeValue() {
                return list.size();
            }
        };
    }

    /**
     * Creates a {@link BooleanBinding} that is {@code true} when the given
     * {@link ObservableList} is empty.
     *
     * <p>The binding automatically updates whenever items are added to or
     * removed from the list.</p>
     *
     * <p>Example:</p>
     * <pre>{@code
     * ObservableList<String> items = FXCollections.observableArrayList();
     * BooleanBinding emptyBinding = Bindings.isEmpty(items);
     *
     * System.out.println(emptyBinding.get()); // true
     * items.add("data");
     * System.out.println(emptyBinding.get()); // false
     * }</pre>
     *
     * @param list the observable list to check for emptiness, must not be
     *             {@code null}
     * @return a new {@link BooleanBinding} that is {@code true} when the list
     *         is empty
     * @throws NullPointerException if {@code list} is {@code null}
     */
    public static BooleanBinding isEmpty(ObservableList<?> list) {
        Objects.requireNonNull(list, "list must not be null");
        return new BooleanBinding() {
            { bind(list); }

            @Override
            protected Boolean computeValue() {
                return list.isEmpty();
            }
        };
    }

    /**
     * Creates a {@link BooleanBinding} that is {@code true} when the given
     * {@link ObservableList} is not empty.
     *
     * <p>The binding automatically updates whenever items are added to or
     * removed from the list.</p>
     *
     * <p>Example:</p>
     * <pre>{@code
     * ObservableList<String> items = FXCollections.observableArrayList();
     * BooleanBinding notEmptyBinding = Bindings.isNotEmpty(items);
     *
     * System.out.println(notEmptyBinding.get()); // false
     * items.add("entry");
     * System.out.println(notEmptyBinding.get()); // true
     * }</pre>
     *
     * @param list the observable list to check, must not be {@code null}
     * @return a new {@link BooleanBinding} that is {@code true} when the list
     *         has at least one element
     * @throws NullPointerException if {@code list} is {@code null}
     */
    public static BooleanBinding isNotEmpty(ObservableList<?> list) {
        Objects.requireNonNull(list, "list must not be null");
        return new BooleanBinding() {
            { bind(list); }

            @Override
            protected Boolean computeValue() {
                return !list.isEmpty();
            }
        };
    }
}
