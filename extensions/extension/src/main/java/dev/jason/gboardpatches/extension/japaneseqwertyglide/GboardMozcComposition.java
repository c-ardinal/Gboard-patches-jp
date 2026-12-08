package dev.jason.gboardpatches.extension.japaneseqwertyglide;

import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Sends glide readings to Gboard's Mozc session as SEND_COMMAND / UPDATE_COMPOSITION, the path the
 * handwriting keyboard uses. Mozc replaces the composition with the first event and lists the
 * conversions of every event in its candidate bar, so the readings ranked 2..N stay selectable.
 *
 * <p>Obfuscated names are those of Gboard 18.5.4 (SimpleJapaneseIme: b = session executor,
 * d = renderer with the composing text, h = callback; Input = miq, SessionCommand = mji,
 * CompositionEvent = mjh).</p>
 */
final class GboardMozcComposition {
    static final int SEND_COMMAND = 5;
    static final int UPDATE_COMPOSITION = 26;

    private GboardMozcComposition() {
    }

    /**
     * Returns false without sending when the IME is unknown or the current composition is not plain
     * kana (UPDATE_COMPOSITION would replace it); the caller then falls back to PLAIN_TEXT.
     */
    static boolean send(Object ime, List<GboardRomajiReading> readings) throws ReflectiveOperationException {
        if (ime == null || readings == null || readings.isEmpty()) {
            return false;
        }
        Object composing = invoke(field(ime, "d"), "a");
        String prefix = composing instanceof String ? (String) composing : "";
        if (!prefix.isEmpty() && !isKana(prefix)) {
            return false;
        }
        Map<String, Double> events = compositionEvents(prefix, readings);
        if (events.isEmpty()) {
            return false;
        }
        ClassLoader loader = ime.getClass().getClassLoader();
        List<Object> eventMessages = new ArrayList<Object>();
        for (Map.Entry<String, Double> entry : events.entrySet()) {
            Object builder = newBuilder(Class.forName("mjh", false, loader));
            Object event = mutable(builder);
            setField(event, "c", entry.getKey());
            setField(event, "d", entry.getValue());
            orHasBits(event, 1 | 2);
            eventMessages.add(build(builder));
        }
        Object commandBuilder = newBuilder(Class.forName("mji", false, loader));
        Object command = mutable(commandBuilder);
        setField(command, "c", UPDATE_COMPOSITION);
        orHasBits(command, 1);
        addAll(command, "h", eventMessages, loader);
        Object builtCommand = build(commandBuilder);

        Object inputBuilder = newBuilder(Class.forName("miq", false, loader));
        Object input = mutable(inputBuilder);
        setField(input, "c", SEND_COMMAND);
        setField(input, "f", builtCommand);
        orHasBits(input, 1 | 8);
        Object builtInput = build(inputBuilder);

        Object executor = field(ime, "b");
        Method execute = findMethod(executor.getClass(), "e", 3, builtInput.getClass());
        execute.invoke(executor, builtInput, null, field(ime, "h"));
        return true;
    }

    /** prefix + reading to softmax probability, best first, duplicate readings merged. */
    static Map<String, Double> compositionEvents(String prefix, List<GboardRomajiReading> readings) {
        double max = Double.NEGATIVE_INFINITY;
        for (GboardRomajiReading reading : readings) {
            if (reading != null && reading.text != null && !reading.text.isEmpty()) {
                max = Math.max(max, reading.score);
            }
        }
        Map<String, Double> weights = new LinkedHashMap<String, Double>();
        double total = 0;
        for (GboardRomajiReading reading : readings) {
            if (reading == null || reading.text == null || reading.text.isEmpty()) {
                continue;
            }
            double weight = Double.isInfinite(max) || Double.isNaN(reading.score)
                    ? 1 : Math.exp(reading.score - max);
            String key = prefix + reading.text;
            Double previous = weights.get(key);
            weights.put(key, previous == null ? weight : previous + weight);
            total += weight;
        }
        if (total > 0) {
            for (Map.Entry<String, Double> entry : weights.entrySet()) {
                entry.setValue(entry.getValue() / total);
            }
        }
        return weights;
    }

    static boolean isKana(String text) {
        for (int i = 0; i < text.length(); i++) {
            char value = text.charAt(i);
            if ((value < 'ぁ' || value > 'ゟ') && value != 'ー') {
                return false;
            }
        }
        return true;
    }

    private static Object newBuilder(Class<?> messageType) throws ReflectiveOperationException {
        Field defaults = messageType.getDeclaredField("a");
        defaults.setAccessible(true);
        return invoke(defaults.get(null), "l");
    }

    /** copyOnWrite, then the instance the builder writes into. */
    private static Object mutable(Object builder) throws ReflectiveOperationException {
        invoke(builder, "t");
        return field(builder, "b");
    }

    private static Object build(Object builder) throws ReflectiveOperationException {
        return invoke(builder, "o");
    }

    private static void orHasBits(Object message, int bits) throws ReflectiveOperationException {
        Field field = findField(message.getClass(), "b");
        field.setInt(message, field.getInt(message) | bits);
    }

    @SuppressWarnings("unchecked")
    private static void addAll(Object message, String name, List<Object> values, ClassLoader loader)
            throws ReflectiveOperationException {
        Object list = field(message, name);
        if (!Boolean.TRUE.equals(invoke(list, "c"))) {
            Method copy = findStaticMethod(Class.forName("aaln", false, loader), "E", list.getClass());
            list = copy.invoke(null, list);
            setField(message, name, list);
        }
        ((Collection<Object>) list).addAll(values);
    }

    private static void setField(Object target, String name, Object value) throws ReflectiveOperationException {
        findField(target.getClass(), name).set(target, value);
    }

    private static Object field(Object target, String name) throws ReflectiveOperationException {
        return findField(target.getClass(), name).get(target);
    }

    private static Field findField(Class<?> type, String name) throws NoSuchFieldException {
        for (Class<?> current = type; current != null; current = current.getSuperclass()) {
            try {
                Field field = current.getDeclaredField(name);
                field.setAccessible(true);
                return field;
            } catch (NoSuchFieldException ignored) {
                // Continue with the superclass.
            }
        }
        throw new NoSuchFieldException(type.getName() + "." + name);
    }

    private static Object invoke(Object target, String name) throws ReflectiveOperationException {
        for (Class<?> current = target.getClass(); current != null; current = current.getSuperclass()) {
            try {
                Method method = current.getDeclaredMethod(name);
                method.setAccessible(true);
                return method.invoke(target);
            } catch (NoSuchMethodException ignored) {
                // Continue with the superclass.
            }
        }
        throw new NoSuchMethodException(target.getClass().getName() + "." + name + "()");
    }

    private static Method findMethod(Class<?> type, String name, int arity, Class<?> firstArgument)
            throws NoSuchMethodException {
        for (Class<?> current = type; current != null; current = current.getSuperclass()) {
            for (Method method : current.getDeclaredMethods()) {
                Class<?>[] parameters = method.getParameterTypes();
                if (method.getName().equals(name) && parameters.length == arity
                        && parameters[0].isAssignableFrom(firstArgument)) {
                    method.setAccessible(true);
                    return method;
                }
            }
        }
        throw new NoSuchMethodException(type.getName() + "." + name + "/" + arity);
    }

    private static Method findStaticMethod(Class<?> type, String name, Class<?> argument)
            throws NoSuchMethodException {
        for (Method method : type.getDeclaredMethods()) {
            Class<?>[] parameters = method.getParameterTypes();
            if (method.getName().equals(name) && java.lang.reflect.Modifier.isStatic(method.getModifiers())
                    && parameters.length == 1 && parameters[0].isAssignableFrom(argument)) {
                method.setAccessible(true);
                return method;
            }
        }
        throw new NoSuchMethodException(type.getName() + "." + name);
    }
}
