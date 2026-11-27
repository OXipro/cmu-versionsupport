package com.oxipro.cmu.versionsupport;

import sun.misc.Unsafe;

import java.lang.reflect.Constructor;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.lang.reflect.Modifier;
import java.util.EnumSet;
import java.util.List;

final class PacketEntries {

    private static final Unsafe UNSAFE = unsafe();

    private PacketEntries() {
    }

    static <T> T fill(T packet, List<?> entries) {
        T built = construct(packet, entries);
        if (built != null) {
            return built;
        }
        write(packet, entries);
        return packet;
    }

    @SuppressWarnings("unchecked")
    private static <T> T construct(T packet, List<?> entries) {
        try {
            EnumSet<?> actions = actions(packet);
            if (actions == null) {
                return null;
            }
            Constructor<?>[] constructors = packet.getClass().getDeclaredConstructors();
            for (int i = 0; i < constructors.length; i++) {
                Class<?>[] params = constructors[i].getParameterTypes();
                if (params.length == 2 && EnumSet.class.isAssignableFrom(params[0]) && params[1] == List.class) {
                    constructors[i].setAccessible(true);
                    return (T) constructors[i].newInstance(actions, entries);
                }
            }
        } catch (ReflectiveOperationException ignored) {
        }
        return null;
    }

    private static EnumSet<?> actions(Object packet) throws ReflectiveOperationException {
        Method[] methods = packet.getClass().getDeclaredMethods();
        for (int i = 0; i < methods.length; i++) {
            if (Modifier.isStatic(methods[i].getModifiers()) || methods[i].getParameterCount() != 0) {
                continue;
            }
            if (EnumSet.class.isAssignableFrom(methods[i].getReturnType())) {
                methods[i].setAccessible(true);
                return (EnumSet<?>) methods[i].invoke(packet);
            }
        }
        return null;
    }

    private static void write(Object packet, Object value) {
        Field field = listField(packet.getClass());
        if (field == null) {
            throw new IllegalStateException("missing player info entries");
        }
        UNSAFE.putObject(packet, UNSAFE.objectFieldOffset(field), value);
    }

    private static Field listField(Class<?> type) {
        Field found = null;
        Field[] fields = type.getDeclaredFields();
        for (int i = 0; i < fields.length; i++) {
            if (!List.class.isAssignableFrom(fields[i].getType())) {
                continue;
            }
            if (found != null) {
                return null;
            }
            found = fields[i];
        }
        return found;
    }

    private static Unsafe unsafe() {
        try {
            Field field = Unsafe.class.getDeclaredField("theUnsafe");
            field.setAccessible(true);
            return (Unsafe) field.get(null);
        } catch (ReflectiveOperationException ex) {
            throw new ExceptionInInitializerError(ex);
        }
    }
}
